package com.allclear.client;

import com.allclear.AllClear;
import com.allclear.Config;
import com.allclear.Fx;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    private static final String CATEGORY = "key.categories.allclear";
    static final KeyMapping EMERGENCY = key("key.allclear.emergency", GLFW.GLFW_KEY_F8);
    static final KeyMapping COMPUTER = key("key.allclear.computer", GLFW.GLFW_KEY_J);
    static final KeyMapping SETTINGS = key("key.allclear.settings", GLFW.GLFW_KEY_O);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping(name, KeyConflictContext.UNIVERSAL, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    @Mod.EventBusSubscriber(modid = AllClear.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(EMERGENCY);
            e.register(COMPUTER);
            e.register(SETTINGS);
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
            e.registerLayerDefinition(AnnouncerModel.LAYER, AnnouncerModel::create);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(AllClear.ANNOUNCER.get(), AnnouncerRenderer::new);
        }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent e) {
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
        }
    }

    @Mod.EventBusSubscriber(modid = AllClear.ID, value = Dist.CLIENT)
    public static final class GameBus {
        @SubscribeEvent
        public static void firstLaunch(ScreenEvent.Opening e) {
            if (e.getNewScreen() instanceof TitleScreen title && !Config.WARNED.get()) e.setNewScreen(new WarningScreen(title));
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            while (EMERGENCY.consumeClick()) ClientFx.shutdown();
            while (SETTINGS.consumeClick()) mc.setScreen(new SettingsScreen(null));
            while (COMPUTER.consumeClick()) if (Config.WARNED.get()) mc.setScreen(new ComputerScreen());
            ClientFx.tick();
        }

        /** The emergency key also works while any screen is open. */
        @SubscribeEvent
        public static void keyInScreen(ScreenEvent.KeyPressed.Pre e) {
            if (EMERGENCY.isActiveAndMatches(InputConstants.getKey(e.getKeyCode(), e.getScanCode()))) {
                ClientFx.shutdown();
                e.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
            ClientFx.clear();
            ClientFx.helloSent = false;
            ClientFx.chapter = 1;
            ClientFx.finale = ClientFx.done = false;
        }

        @SubscribeEvent
        public static void camera(ViewportEvent.ComputeCameraAngles e) {
            if (!ClientFx.active()) return;
            float partial = (float) e.getPartialTick();
            if (ClientFx.shake > 0 && ClientFx.on(Fx.SHAKE)) {
                float time = ClientFx.shake - partial;
                e.setYaw(e.getYaw() + (float) Math.sin(time * 2.3) * 1.6F);
                e.setPitch(e.getPitch() + (float) Math.cos(time * 3.1) * 1.3F);
                e.setRoll(e.getRoll() + (float) Math.sin(time * 1.7) * 2F);
            }
            if (ClientFx.on(Fx.SPIN)) {
                // Moves only the camera; the player's real aim is untouched.
                float a = ClientFx.spinAmount(partial);
                e.setYaw(e.getYaw() + a * 110F);
                e.setRoll(e.getRoll() + a * 25F);
            }
        }

        @SubscribeEvent
        public static void fog(ViewportEvent.RenderFog e) {
            if (!ClientFx.on(Fx.DISTORT) || ClientFx.chapter < 4 || ClientFx.done) return;
            float far = Math.min(e.getFarPlaneDistance(), 110F - ClientFx.chapter * 6F);
            e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), far * 0.3F));
            e.setFarPlaneDistance(far);
            e.setCanceled(true);
        }

        @SubscribeEvent
        public static void hud(RenderGuiEvent.Post e) {
            if (Minecraft.getInstance().screen != null) return;
            ClientFx.overlay(e.getGuiGraphics(), e.getWindow().getGuiScaledWidth(), e.getWindow().getGuiScaledHeight());
        }

        @SubscribeEvent
        public static void overScreen(ScreenEvent.Render.Post e) {
            ClientFx.overlay(e.getGuiGraphics(), e.getScreen().width, e.getScreen().height);
        }
    }

    private ClientEvents() {}
}
