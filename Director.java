package com.allclear;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server side story progression. Does nothing until a client reports that effects are enabled. */
@Mod.EventBusSubscriber(modid = AllClear.ID)
public final class Director {
    private static final Set<UUID> ACTIVE = new HashSet<>();
    private static final Map<UUID, StalkerEntity> CREATURES = new HashMap<>();
    private static final String KEY = "allclear";

    private static CompoundTag data(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
        CompoundTag d = persisted.getCompound(KEY);
        persisted.put(KEY, d);
        return d;
    }

    static void setActive(ServerPlayer p, boolean on) {
        if (on) {
            ACTIVE.add(p.getUUID());
            sendState(p);
        } else {
            ACTIVE.remove(p.getUUID());
            removeCreature(p.getUUID());
            p.removeEffect(MobEffects.DARKNESS);
        }
    }

    private static void sendState(ServerPlayer p) {
        CompoundTag d = data(p);
        String flag = d.getBoolean("done") ? "done" : d.getBoolean("finale") ? "finale" : "";
        Net.toClient(p, Net.STATE, d.getInt("chapter") + 1, flag);
    }

    private static void setChapter(ServerPlayer p, int index) {
        CompoundTag d = data(p);
        d.putInt("chapter", index);
        d.putInt("ticks", 0);
        d.putBoolean("finale", false);
        d.putBoolean("done", false);
        removeCreature(p.getUUID());
        sendState(p);
    }

    static void ending(ServerPlayer p, boolean saidAllClear) {
        CompoundTag d = data(p);
        if (!ACTIVE.contains(p.getUUID()) || !d.getBoolean("finale")) return;
        d.putBoolean("finale", false);
        d.putBoolean("done", true);
        removeCreature(p.getUUID());
        if (saidAllClear) {
            Net.toClient(p, Net.EFFECT, Fx.JUMPSCARE.ordinal(), "");
            p.sendSystemMessage(Component.literal("ENDING 1/2: ALL CLEAR. Everyone came outside."));
        } else {
            p.removeEffect(MobEffects.DARKNESS);
            if (Config.CHANGE_WORLD.get()) {
                p.serverLevel().setDayTime(p.serverLevel().getDayTime() / 24000L * 24000L + 24000L);
                p.serverLevel().setWeatherParameters(12000, 0, false, false);
            }
            p.sendSystemMessage(Component.literal("ENDING 2/2: You left the siren running. Morning came."));
        }
        sendState(p);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (!ACTIVE.contains(p.getUUID()) || p.isSpectator() || !p.isAlive()) return;
        CompoundTag d = data(p);
        if (d.getBoolean("done")) return;
        int index = Math.min(d.getInt("chapter"), Story.CHAPTERS.size() - 1);
        Story.Chapter chapter = Story.CHAPTERS.get(index);
        int ticks = d.getInt("ticks") + 1;
        d.putInt("ticks", ticks);
        int second = Math.max(1, (int) Math.round(20 * Config.PACE.get()));
        if (ticks == 1) {
            sendState(p);
            p.displayClientMessage(Component.literal("Chapter " + (index + 1) + ": " + chapter.title()), true);
        }
        for (Story.Step step : chapter.steps()) {
            if (ticks == step.second() * second) run(p, index, step);
        }
        if (ticks >= chapter.length() * second && index < Story.CHAPTERS.size() - 1) setChapter(p, index + 1);
    }

    private static void run(ServerPlayer p, int index, Story.Step step) {
        ServerLevel level = p.serverLevel();
        switch (step.act()) {
            case FX -> Net.toClient(p, Net.EFFECT, step.fx().ordinal(), step.text());
            case SAY -> Net.toClient(p, Net.EFFECT, Fx.CHAT.ordinal(), step.text());
            case SOUND -> Net.toClient(p, Net.EFFECT, -1, step.text());
            case WATCH -> spawn(p, index, StalkerEntity.WATCH);
            case STALK -> spawn(p, index, StalkerEntity.STALK);
            case HUNT -> spawn(p, index, StalkerEntity.HUNT);
            case NIGHT -> { if (Config.CHANGE_WORLD.get()) level.setDayTime(level.getDayTime() / 24000L * 24000L + 18000L); }
            case STORM -> { if (Config.CHANGE_WORLD.get()) level.setWeatherParameters(0, 6000, true, true); }
            case DARK -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 25, 0, false, false));
            case FINALE -> { data(p).putBoolean("finale", true); sendState(p); }
        }
    }

    private static void spawn(ServerPlayer p, int chapter, int mode) {
        removeCreature(p.getUUID());
        ServerLevel level = p.serverLevel();
        StalkerEntity mob = AllClear.ANNOUNCER.get().create(level);
        if (mob == null) return;
        double look = Math.toRadians(p.getYRot() + 90);
        for (int attempt = 0; attempt < 40; attempt++) {
            // Watchers appear in view; stalkers and hunters start behind the player.
            double base = mode == StalkerEntity.WATCH ? look : look + Math.PI;
            double angle = base + (p.getRandom().nextDouble() - 0.5) * (attempt < 20 ? 1.4 : 6.28);
            double dist = mode == StalkerEntity.WATCH ? 18 + p.getRandom().nextInt(8) : attempt < 20 ? 14 : 7;
            Vec3 spot = findFloor(level, mob, p.getX() + Math.cos(angle) * dist, p.getY(), p.getZ() + Math.sin(angle) * dist);
            if (spot == null) continue;
            mob.moveTo(spot.x, spot.y, spot.z, p.getYRot() + 180, 0);
            mob.setup(p.getUUID(), mode, chapter + 1);
            level.addFreshEntity(mob);
            CREATURES.put(p.getUUID(), mob);
            Net.toClient(p, Net.EFFECT, -1, mode == StalkerEntity.HUNT ? "growl" : "clicks");
            return;
        }
        Net.toClient(p, Net.EFFECT, -1, "breath");
    }

    static Vec3 findFloor(ServerLevel level, StalkerEntity mob, double x, double y, double z) {
        for (int dy = 6; dy >= -8; dy--) {
            BlockPos pos = BlockPos.containing(x, y + dy, z);
            if (!level.hasChunkAt(pos)) return null;
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            Vec3 v = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            if (level.noCollision(mob.getType().getDimensions().makeBoundingBox(v)) && level.getFluidState(pos).isEmpty()) return v;
        }
        return null;
    }

    private static void removeCreature(UUID id) {
        StalkerEntity old = CREATURES.remove(id);
        if (old != null) old.discard();
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        ACTIVE.remove(e.getEntity().getUUID());
        removeCreature(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("allclear").requires((CommandSourceStack s) -> s.hasPermission(2))
                .then(Commands.literal("chapter").then(Commands.argument("number", IntegerArgumentType.integer(1, 12))
                        .executes(c -> {
                            setChapter(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "number") - 1);
                            return 1;
                        })))
                .then(Commands.literal("reset").executes(c -> {
                    setChapter(c.getSource().getPlayerOrException(), 0);
                    return 1;
                })));
    }

    private Director() {}
}
