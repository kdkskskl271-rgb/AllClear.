package com.allclear.client;

import com.allclear.Fx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Pretend BSOD, terminal, error windows, notepad, paint and scanner. All data is invented. */
class FakeScreen extends Screen {
    private final Fx kind;
    private final String text;
    private final List<int[]> strokes = new ArrayList<>();
    private int age;

    FakeScreen(Fx kind, String text) {
        super(Component.literal("ALL CLEAR simulation"));
        this.kind = kind;
        this.text = text;
    }

    @Override
    protected void init() {
        if (age == 0) ClientFx.play(kind == Fx.ERRORS || kind == Fx.BSOD ? "error" : "clicks", 1F);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void tick() {
        age++;
        if (kind == Fx.ERRORS && age % 8 == 0 && age < 90) ClientFx.play("error", 0.5F);
        if (kind == Fx.BSOD && age == 100) ClientFx.play("growl", 1F);
        if (age > (kind == Fx.BSOD ? 140 : kind == Fx.PAINT ? 300 : 220)) onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        switch (kind) {
            case BSOD -> bsod(g);
            case CMD -> terminal(g, text.equals("whoami")
                    ? "C:\\STATION9> whoami\n> operator\n> operator\n> not the operator\n \nC:\\STATION9> remove intruder\nACCESS DENIED BY: operator\n \nC:\\STATION9> it is typing now"
                    : "C:\\STATION9> trace signal\nTracing carrier 104.7 ...\n hop 1  relay tower ........ ok\n hop 2  tunnel B ........... ok\n hop 3  your basement ...... ?\n hop 4  behind the chair ... !!\n \nSOURCE IS NOT A TRANSMITTER");
            case SCAN -> terminal(g, "STATION 9 SYSTEM SCAN (simulated)\nCPU: VALVE-9 @ 0.047 MHz    RAM: 640 words\nGames: LIGHTHOUSE TYCOON, PAPER RALLY\nProcess siren.svc .......... running\nProcess operator.sys ....... running\nProcess operator.sys ....... running (2)\nProcess announcer.??? ...... HEIGHT 3.1 m\nThreats found: 1\nThreat location: in the room\nQuarantine failed: it has legs");
            case ERRORS -> errors(g);
            case NOTEPAD -> {
                window(g, "Notepad - untitled", 0xFFFFFFFF);
                lines(g, text.substring(0, Math.min(text.length(), age / 2)) + (age % 10 < 5 ? "_" : ""), 0xFF101010);
            }
            case PAINT -> paint(g);
            default -> {}
        }
        g.drawString(font, "In-game simulation. ESC closes, F8 stops all horror.", 4, height - 10, 0xFF808080, false);
    }

    private void bsod(GuiGraphics g) {
        g.fill(0, 0, width, height, 0xFF0B5CAD);
        int x = width / 8, y = height / 5;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(4, 4, 1);
        g.drawString(font, ":(", 0, 0, 0xFFFFFFFF, false);
        g.pose().popPose();
        g.drawString(font, "Your station ran into a problem and it came in.", x, y + 50, 0xFFFFFFFF, false);
        g.drawString(font, Math.min(100, age) + "% complete", x, y + 66, 0xFFFFFFFF, false);
        g.drawString(font, "Stop code: " + (age > 100 ? "DO_NOT_LOOK_BEHIND_YOU" : "ALL_CLEAR_NOT_CONFIRMED"), x, y + 90, 0xFFFFFFFF, false);
    }

    private int[] bounds() {
        int w = Math.min(320, width - 20), h = Math.min(200, height - 30);
        return new int[]{(width - w) / 2, (height - h) / 2, w, h};
    }

    private void window(GuiGraphics g, String title, int body) {
        int[] b = bounds();
        g.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1] + b[3] + 1, 0xFF808080);
        g.fill(b[0], b[1], b[0] + b[2], b[1] + 14, 0xFF1A3A70);
        g.fill(b[0], b[1] + 14, b[0] + b[2], b[1] + b[3], body);
        g.drawString(font, title, b[0] + 4, b[1] + 3, 0xFFFFFFFF, false);
        g.drawString(font, "X", b[0] + b[2] - 9, b[1] + 3, 0xFFFFFFFF, false);
    }

    private void lines(GuiGraphics g, String s, int color) {
        int[] b = bounds();
        int y = b[1] + 20;
        for (var line : font.split(Component.literal(s), b[2] - 12)) {
            g.drawString(font, line, b[0] + 6, y, color, false);
            y += 11;
        }
    }

    private void terminal(GuiGraphics g, String script) {
        window(g, "Terminal - STATION 9", 0xFF000000);
        lines(g, script.substring(0, Math.min(script.length(), age * 3)), 0xFF40FF60);
    }

    private void errors(GuiGraphics g) {
        int count = Math.min(14, 1 + age / 5);
        for (int i = 0; i < count; i++) {
            int x = 10 + (i * 37) % Math.max(1, width - 210), y = 10 + (i * 23) % Math.max(1, height - 80);
            g.fill(x, y, x + 200, y + 54, 0xFFD4D0C8);
            g.fill(x, y, x + 200, y + 13, 0xFF8A1020);
            g.drawString(font, "Station error 0x" + Integer.toHexString(0x9C0 + i), x + 4, y + 3, 0xFFFFFFFF, false);
            g.drawString(font, font.plainSubstrByWidth(text, 190), x + 5, y + 20, 0xFF000000, false);
            g.fill(x + 80, y + 36, x + 120, y + 49, 0xFFAAAAAA);
            g.drawString(font, "OK", x + 94, y + 39, 0xFF000000, false);
        }
    }

    private void paint(GuiGraphics g) {
        window(g, "Paint - portrait.png (drag to draw)", 0xFFF4F0E8);
        int[] b = bounds();
        int cx = b[0] + b[2] / 2, cy = b[1] + b[3] / 2 + 6, r = b[3] / 3;
        // A tall face that draws itself, then opens its eyes.
        for (int i = 0; i < Math.min(age * 2, 200); i++) {
            double a = i / 200.0 * Math.PI * 2;
            dot(g, cx + (int) (Math.cos(a) * r * 0.6), cy + (int) (Math.sin(a) * r), 0xFF101010);
        }
        if (age > 110) {
            g.fill(cx - r / 3, cy - r / 2, cx - r / 6, cy - r / 4, 0xFF000000);
            g.fill(cx + r / 8, cy - r * 3 / 4, cx + r / 3, cy - r / 2, 0xFF000000);
            g.fill(cx + r / 6, cy - r / 8, cx + r / 4, cy, 0xFF000000);
        }
        for (int i = 0; i < Math.min(age - 140, r); i++) g.fill(cx - r / 4 + (i % 5), cy + r / 4 + i / 2, cx + r / 4 - (i % 7), cy + r / 4 + i / 2 + 1, 0xFF500008);
        if (age > 220) g.drawCenteredString(font, "it is finished. turn around.", cx, b[1] + b[3] - 14, 0xFFB00010);
        for (int[] s : strokes) dot(g, s[0], s[1], 0xFFB00010);
    }

    private static void dot(GuiGraphics g, int x, int y, int color) { g.fill(x - 1, y - 1, x + 1, y + 1, color); }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        int[] b = bounds();
        if (kind == Fx.PAINT && x > b[0] && x < b[0] + b[2] && y > b[1] + 14 && y < b[1] + b[3] && strokes.size() < 1500) {
            strokes.add(new int[]{(int) x, (int) y});
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int[] b = bounds();
        if (kind != Fx.BSOD && x > b[0] + b[2] - 14 && x < b[0] + b[2] && y > b[1] && y < b[1] + 14) onClose();
        return true;
    }
}
