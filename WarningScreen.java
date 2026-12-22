package com.allclear.client;

import com.allclear.Config;
import com.allclear.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

class WarningScreen extends Screen {
    private final Screen parent;

    WarningScreen(Screen parent) {
        super(Component.literal("ALL CLEAR - Content warning"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 110, y = height - 78;
        addRenderableWidget(Button.builder(Component.literal("I understand, enable horror"), b -> accept(false)).bounds(x, y, 220, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Continue with horror OFF"), b -> accept(true)).bounds(x, y + 23, 220, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Settings"), b -> minecraft.setScreen(new SettingsScreen(this))).bounds(x, y + 46, 220, 20).build());
    }

    private void accept(boolean disabled) {
        Config.WARNED.set(true);
        Config.DISABLED.set(disabled);
        Config.CLIENT_SPEC.save();
        if (minecraft.getConnection() != null) Net.toServer(Net.HELLO, disabled ? 0 : 1);
        minecraft.setScreen(parent);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFFF5050);
        String text = "This mod contains LOUD SOUNDS, SUDDEN JUMPSCARES, shaking and spinning views and visual distortions. "
                + "Lower your volume first. Do not play if you have photosensitive epilepsy, a heart condition or are easily distressed.\n\n"
                + "Fake errors, scans and crashes are pretend. They exist only inside Minecraft and never read or change your computer.\n\n"
                + "Press F8 at any moment to stop all horror effects (rebind it in Controls).";
        int y = 32;
        for (var line : font.split(Component.literal(text), Math.min(width - 30, 360))) {
            g.drawCenteredString(font, line, width / 2, y, 0xFFFFFFFF);
            y += 10;
        }
        super.render(g, mouseX, mouseY, partial);
    }
}
