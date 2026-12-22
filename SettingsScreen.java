package com.allclear.client;

import com.allclear.Config;
import com.allclear.Fx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;

class SettingsScreen extends Screen {
    private final Screen parent;

    SettingsScreen(Screen parent) {
        super(Component.literal("ALL CLEAR settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int i = 0;
        toggle(i++, "Sound effects", Config.SOUND_ON);
        for (Fx fx : Fx.values()) toggle(i++, fx.label, Config.TOGGLES.get(fx));
        int left = width / 2 - 155, right = width / 2 + 5;
        int y = 24 + 7 * 21;
        addRenderableWidget(new Volume(left, y, "Effect volume", Config.MASTER_VOLUME));
        addRenderableWidget(new Volume(right, y, "Jumpscare volume", Config.SCARE_VOLUME));
        addRenderableWidget(Button.builder(power(), b -> {
            if (Config.DISABLED.get()) ClientFx.enable();
            else ClientFx.shutdown();
            b.setMessage(power());
        }).bounds(left, y + 21, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Rebind emergency key"),
                b -> minecraft.setScreen(new KeyBindsScreen(this, minecraft.options))).bounds(right, y + 21, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width / 2 - 75, y + 42, 150, 20).build());
    }

    private static Component power() {
        return Component.literal(Config.DISABLED.get() ? "Horror: OFF (click to enable)" : "Horror: ON (click to stop)");
    }

    private void toggle(int i, String label, ForgeConfigSpec.BooleanValue value) {
        int x = i % 2 == 0 ? width / 2 - 155 : width / 2 + 5;
        addRenderableWidget(Button.builder(text(label, value.get()), b -> {
            value.set(!value.get());
            if (!value.get()) ClientFx.clear();
            b.setMessage(text(label, value.get()));
        }).bounds(x, 24 + (i / 2) * 21, 150, 20).build());
    }

    private static Component text(String label, boolean on) {
        return Component.literal(label + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void onClose() {
        Config.CLIENT_SPEC.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 9, 0xFFFFFFFF);
        super.render(g, mouseX, mouseY, partial);
    }

    private static class Volume extends AbstractSliderButton {
        private final String label;
        private final ForgeConfigSpec.DoubleValue config;

        Volume(int x, int y, String label, ForgeConfigSpec.DoubleValue config) {
            super(x, y, 150, 20, Component.empty(), config.get());
            this.label = label;
            this.config = config;
            updateMessage();
        }

        @Override
        protected void updateMessage() { setMessage(Component.literal(label + ": " + Math.round(value * 100) + "%")); }

        @Override
        protected void applyValue() { config.set(value); }
    }
}
