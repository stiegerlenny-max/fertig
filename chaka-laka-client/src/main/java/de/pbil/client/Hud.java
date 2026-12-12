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
        var font = Minecraft.getInstance().font;
        int w = font.width(text);
        maxW = Math.max(maxW, w + 4);
        // Cleaner Look: dunkle Leiste mit farbigem Streifen links
        g.fill(2, y - 1, 8 + w, y + 10, 0x99101319);
        g.fill(2, y - 1, 4, y + 10, Draw.cc(color));
        g.drawString(font, text, 7, y, 0xFFE8EBF2, false);
        y += 12;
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
