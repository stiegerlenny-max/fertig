package de.pbil.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Einfacher Zeilen-Stapel links im Bild, damit sich HUD-Module nicht ueberdecken. */
final class Hud {
    static final int START = 140;
    static int y = START;
    static int maxW;

    static void reset() {
        y = START;
    }

    static void line(GuiGraphics g, String text, int color) {
        maxW = Math.max(maxW, Minecraft.getInstance().font.width(text) + 4);
        g.drawString(Minecraft.getInstance().font, text, 4, y, Draw.cc(color), true);
        y += 10;
    }

    /** Reserviert einen Block der Hoehe h und gibt dessen obere Kante zurueck. */
    static int block(int h) {
        maxW = Math.max(maxW, 130);
        int r = y;
        y += h + 3;
        return r;
    }

    private Hud() {
    }
}
