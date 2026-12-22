package com.allclear.client;

import com.allclear.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** All horror state on the client. Everything here is drawn or played inside Minecraft only. */
public final class ClientFx {
    static final ResourceLocation FACE = new ResourceLocation(AllClear.ID, "textures/gui/face.png");
    static final RandomSource RNG = RandomSource.create();
    static int chapter = 1;
    static boolean finale, done, helloSent;
    static int shake, spin, distort, jumpscare, caption;
    private static final int SPIN_LENGTH = 50;
    private static String captionText = "";
    private static int ambient = 1600, ticks;
    private static final ArrayDeque<Fx> pendingFx = new ArrayDeque<>();
    private static final ArrayDeque<String> pendingText = new ArrayDeque<>();
    private static final List<SoundInstance> playing = new ArrayList<>();

    static boolean active() { return Config.WARNED.get() && !Config.DISABLED.get(); }

    static boolean on(Fx fx) { return active() && Config.TOGGLES.get(fx).get(); }

    public static void receive(Net.Msg m) {
        if (m.type() == Net.STATE) {
            chapter = m.a();
            finale = m.text().equals("finale");
            done = m.text().equals("done");
            return;
        }
        if (m.type() != Net.EFFECT || !active()) return;
        if (m.a() == -1) {
            boolean loud = m.text().equals("alarm") || m.text().equals("siren");
            if (!loud || on(Fx.AUDIO)) play(m.text(), 1F);
            return;
        }
        if (m.a() < 0 || m.a() >= Fx.values().length) return;
        Fx fx = Fx.values()[m.a()];
        // Station instructions are always shown, even with strange chat switched off.
        boolean instruction = fx == Fx.CHAT && m.text().startsWith("[STATION");
        if (!instruction && !on(fx)) return;
        switch (fx) {
            case CHAT -> say(m.text());
            case SHAKE -> { shake = 60; play("boom", 1F); }
            case SPIN -> { spin = SPIN_LENGTH; play("glitch", 0.7F); }
            case DISTORT -> { distort = 30; play("glitch", 1F); }
            case JUMPSCARE -> {
                jumpscare = 24;
                if (on(Fx.SHAKE)) shake = 24;
                play("scream", Config.SCARE_VOLUME.get().floatValue(), false);
            }
            case AUDIO -> {
                play(m.text(), 1F);
                captionText = switch (m.text()) {
                    case "rec_test" -> "REC: This is a test of the emergency system. Stay indoors.";
                    case "rec_operator" -> "REC: I was the operator before you. Do not answer it.";
                    case "rec_mimic" -> "REC: All clear. You can come out now. I am you.";
                    default -> "REC: ...it is standing behind the recording...";
                };
                caption = 200;
            }
            default -> { pendingFx.add(fx); pendingText.add(m.text()); }
        }
    }

    private static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), false);
    }

    static void play(String name, float scale) {
        play(name, scale * Config.MASTER_VOLUME.get().floatValue(), true);
    }

    private static void play(String name, float volume, boolean flat) {
        RegistryObject<net.minecraft.sounds.SoundEvent> s = AllClear.SOUND.get(name);
        if (s == null || !active() || !Config.SOUND_ON.get() || volume <= 0.01F) return;
        track(SimpleSoundInstance.forUI(s.get(), 1F, Math.min(1F, volume)));
    }

    private static void playAt(String name, float volume, Entity at) {
        if (!active() || !Config.SOUND_ON.get() || volume <= 0.01F) return;
        track(new SimpleSoundInstance(AllClear.SOUND.get(name).get(), SoundSource.HOSTILE, volume, 1F, RNG,
                at.getX(), at.getEyeY(), at.getZ()));
    }

    private static void track(SoundInstance instance) {
        Minecraft.getInstance().getSoundManager().play(instance);
        playing.add(instance);
        if (playing.size() > 32) playing.remove(0);
    }

    static void clear() {
        shake = spin = distort = jumpscare = caption = 0;
        pendingFx.clear();
        pendingText.clear();
        playing.forEach(Minecraft.getInstance().getSoundManager()::stop);
        playing.clear();
    }

    /** Emergency key: stop everything now and stay stopped until re-enabled in settings. */
    static void shutdown() {
        Config.DISABLED.set(true);
        Config.CLIENT_SPEC.save();
        clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof FakeScreen || mc.screen instanceof ComputerScreen) mc.setScreen(null);
        if (mc.getConnection() != null) Net.toServer(Net.HELLO, 0);
        if (mc.player != null) mc.player.displayClientMessage(
                Component.literal("ALL CLEAR: horror effects OFF. Re-enable in ALL CLEAR settings (O)."), false);
    }

    static void enable() {
        Config.DISABLED.set(false);
        Config.CLIENT_SPEC.save();
        if (Minecraft.getInstance().getConnection() != null) Net.toServer(Net.HELLO, 1);
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        if (!helloSent && mc.screen == null) {
            helloSent = true;
            if (!Config.WARNED.get()) mc.setScreen(new WarningScreen(null));
            else Net.toServer(Net.HELLO, active() ? 1 : 0);
        }
        if (shake > 0) shake--;
        if (spin > 0) spin--;
        if (distort > 0) distort--;
        if (jumpscare > 0) jumpscare--;
        if (caption > 0) caption--;
        if (!active()) return;
        // Full screen fakes wait until the player closes whatever is open.
        if (mc.screen == null && jumpscare == 0 && !pendingFx.isEmpty()) {
            Fx fx = pendingFx.poll();
            String text = pendingText.poll();
            if (on(fx)) mc.setScreen(new FakeScreen(fx, text));
        }
        if (++ticks % 25 == 0) creatureAudio(mc);
        if (chapter >= 3 && !done && --ambient <= 0) {
            ambient = 1200 + RNG.nextInt(1800) - chapter * 60;
            if (RNG.nextBoolean()) play("clicks", 0.8F);
            else if (on(Fx.DISTORT)) { distort = 8; play("glitch", 0.5F); }
        }
    }

    private static void creatureAudio(Minecraft mc) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof StalkerEntity)) continue;
            float near = 1F - e.distanceTo(mc.player) / 32F;
            if (near <= 0) continue;
            float volume = near * Config.MASTER_VOLUME.get().floatValue();
            play("heartbeat", near);
            if (ticks % 100 == 0) playAt("breath", volume, e);
            return;
        }
    }

    static float spinAmount(float partial) {
        if (spin <= 0) return 0;
        return (float) Math.sin(Math.PI * (SPIN_LENGTH - spin + partial) / SPIN_LENGTH);
    }

    static void overlay(GuiGraphics g, int w, int h) {
        if (!active()) return;
        if (distort > 0) {
            for (int i = 0; i < 9; i++) {
                int y = RNG.nextInt(h);
                g.fill(0, y, w, y + 1 + RNG.nextInt(8), i % 2 == 0 ? 0x66000000 : 0x33901020);
            }
        }
        if (jumpscare > 0) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 500);
            g.fill(0, 0, w, h, 0xFF000000);
            int size = (int) (Math.max(w, h) * (1.0 + (24 - jumpscare) * 0.015));
            int jx = RNG.nextInt(9) - 4, jy = RNG.nextInt(9) - 4;
            g.blit(FACE, (w - size) / 2 + jx, (h - size) / 2 + jy, size, size, 0, 0, 256, 256, 256, 256);
            g.pose().popPose();
        }
        if (caption > 0) g.drawCenteredString(Minecraft.getInstance().font, captionText, w / 2, h - 70, 0xFFE0C0C0);
    }

    private ClientFx() {}
}
