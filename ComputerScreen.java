package com.allclear.client;

import com.allclear.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The station computer: a fictional desktop whose contents decay as chapters pass. */
class ComputerScreen extends Screen {
    private static final String[] APPS = {"MY COMPUTER", "MESSAGES", "BROWSER", "MEDIA PLAYER", "SYSTEM LOG", "TASK MANAGER"};
    private static int app;
    private int age, left, top, w, h, shownChapter;
    private boolean shownFinale;

    ComputerScreen() { super(Component.literal("STATION 9")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        w = Math.min(400, width - 8);
        h = Math.min(230, height - 8);
        left = (width - w) / 2;
        top = (height - h) / 2;
        shownChapter = ClientFx.chapter;
        shownFinale = ClientFx.finale && ClientFx.active();
        for (int i = 0; i < APPS.length; i++) {
            int n = i;
            button(APPS[i], left + 4, top + 20 + i * 21, 92, () -> { app = n; rebuildWidgets(); });
        }
        button("Settings", left + 4, top + h - 24, 92, () -> minecraft.setScreen(new SettingsScreen(this)));
        if (shownFinale) {
            button("TRANSMIT: ALL CLEAR", left + 106, top + h - 24, 135, () -> end(true));
            button("LEAVE SIREN ON", left + 245, top + h - 24, w - 251, () -> end(false));
        } else if (app == 3) {
            String[] tracks = {"rec_test", "rec_operator", "rec_mimic", "rec_count"};
            int[] unlocked = {1, 4, 8, 9};
            for (int i = 0; i < tracks.length; i++) {
                if (ClientFx.chapter < unlocked[i]) continue;
                String track = tracks[i];
                button("Tape " + (i + 1), left + 106 + i * 52, top + h - 24, 50, () -> ClientFx.play(track, 1F));
            }
        }
    }

    private void button(String label, int x, int y, int width, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, width, 19).build());
    }

    private void end(boolean allClear) {
        ClientFx.finale = false;
        onClose();
        Net.toServer(Net.ENDING, allClear ? 1 : 0);
    }

    @Override
    public void tick() {
        age++;
        if (shownChapter != ClientFx.chapter || shownFinale != (ClientFx.finale && ClientFx.active())) rebuildWidgets();
    }

    /** A clock that is deliberately wrong. It never reads the real time. */
    private String clock() {
        int c = ClientFx.chapter;
        int minutes = 3 * 60 + 2 + c * 4 + age / 100;
        if (c >= 5 && age % 160 < 30) minutes -= 47;
        String s = String.format("%02d:%02d", minutes / 60 % 24, minutes % 60);
        return c >= 9 && age % 200 < 25 ? "??:??" : s;
    }

    private String content() {
        int c = ClientFx.chapter;
        StringBuilder s = new StringBuilder();
        switch (app) {
            case 0 -> {
                s.append("Drive S: (STATION)\n [DIR] broadcasts\n [DIR] maintenance\n [DIR] operator_files\n");
                if (c >= 3) s.append(" [DIR] DO_NOT_CLEAR   (created by: nobody)\n");
                if (c >= 7) s.append("       portrait.png   (changes when closed)\n");
                if (c >= 9) s.append(" [DIR] operator_files (2)\n");
                if (c >= 11) s.append(" [DIR] YOU\n");
            }
            case 1 -> {
                s.append("DISPATCH: Night shift. Siren stays on until County says otherwise.\n");
                if (c >= 2) s.append("UNKNOWN: did you hear the all clear?\n");
                if (c >= 4) s.append("OPERATOR BEFORE YOU: It cannot leave the dark until someone confirms it.\n");
                if (c >= 8) s.append("DISPATCH: There is no County. We stopped calling weeks ago. Who is talking to you?\n");
                if (c >= 10) s.append("YOU: all clear (draft, not sent)\n");
                if (c >= 12) s.append("OPERATOR BEFORE YOU: Do not say it. Leave the siren on.\n");
            }
            case 2 -> {
                s.append("http://county.local/alerts\nSTATUS: SHELTER IN PLACE\n \n");
                if (c >= 3) s.append("Forum: 'Tall man outside, voice sounds like my mum' (41 replies, all identical)\n");
                if (c >= 6) s.append("News: Residents open doors after all clear. Station denies sending it.\n");
                if (c >= 9) s.append("Search history: how to tell if my voice is mine\n");
                if (c >= 11) s.append("STATUS: ALL CLEAR??? (unverified)\n");
            }
            case 3 -> s.append(c < 4 ? "CAM 4 - STUDIO CORRIDOR" : "CAM 4 - TUNNEL B (you have never been here)");
            case 4 -> {
                String[] log = {"boot ok, operator signed in", "incoming signal, no source", "folder created by <nobody>",
                        "old tape inserted by <nobody>", "scan: 2 operators on 1 chair", "camera 4 moved on its own",
                        "portrait.png rendered", "microphone phrase learned: ALL", "voice profile copied: operator",
                        "kernel: something is standing up", "siren power failing", "awaiting confirmation: ALL CLEAR?"};
                for (int i = Math.max(0, c - 8); i < Math.min(c, log.length); i++) {
                    s.append('[').append(i + 1).append("] ").append(log[i]).append('\n');
                }
            }
            default -> {
                s.append("NAME              CPU   MEM\nsiren.svc          ").append(c >= 11 ? "1" : "12")
                        .append("%   8K\noperator.sys       9%   64K\nradio.drv          4%   16K\n");
                if (c >= 5) s.append("operator.sys       9%   64K\n");
                if (c >= 7) s.append("announcer.???     ").append(Math.min(99, c * 9)).append("%   ALL\n");
                if (c >= 10) s.append("End task: access denied by announcer\n");
            }
        }
        return s.toString();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        int c = ClientFx.chapter;
        renderBackground(g);
        int red = Math.min(70, c * 6);
        g.fill(left, top, left + w, top + h, 0xFF000000 | (20 + red) << 16 | 40 << 8 | (60 - red / 2));
        g.fill(left, top, left + w, top + 16, 0xFF101820);
        g.drawString(font, "STATION 9  -  chapter " + c + "/12", left + 4, top + 4, 0xFFC0FFC0, false);
        g.drawString(font, clock(), left + w - 34, top + 4, 0xFFFFFFFF, false);
        g.fill(left + 100, top + 20, left + w - 4, top + h - 28, 0xFF0A0E10);
        int y = top + 26;
        for (var line : font.split(Component.literal(content()), w - 116)) {
            if (y > top + h - 40) break;
            g.drawString(font, line, left + 106, y, 0xFFB8E0C0, false);
            y += 11;
        }
        if (app == 3) camera(g, left + 106, top + 40, w - 116, h - 74, c);
        if (ClientFx.active() && c >= 8 && age % 90 < 6) {
            int gy = top + 20 + ClientFx.RNG.nextInt(Math.max(1, h - 50));
            g.fill(left, gy, left + w, gy + 3, 0x88B01030);
        }
        super.render(g, mouseX, mouseY, partial);
    }

    private void camera(GuiGraphics g, int x, int y, int cw, int ch, int c) {
        g.fill(x, y, x + cw, y + ch, 0xFF182018);
        for (int i = 1; i < 5; i++) {
            int ix = cw * i / 11, iy = ch * i / 11;
            int shade = 0xFF000000 | (24 - i * 5) * 0x010101;
            g.fill(x + ix, y + iy, x + cw - ix, y + ch - iy, shade);
        }
        for (int i = 0; i < 70; i++) {
            int px = x + ClientFx.RNG.nextInt(cw - 2), py = y + ClientFx.RNG.nextInt(ch - 1);
            g.fill(px, py, px + 2, py + 1, 0x40C0D0C0);
        }
        // The creature comes closer on a repeating cycle from chapter 6.
        if (ClientFx.active() && c >= 6 && age % 200 > 80) {
            int size = Math.min(ch, 14 + (age % 200 - 80) / 2);
            g.blit(ClientFx.FACE, x + (cw - size) / 2, y + (ch - size) / 2, size, size, 0, 0, 256, 256, 256, 256);
        }
        g.drawString(font, "REC " + clock(), x + 3, y + ch - 10, 0xFFFF4040, false);
    }
}
