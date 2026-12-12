package de.pbil.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Hauptmenue: freie Panels pro Kategorie. Kopfzeile ziehen = verschieben, "-"/"+" = einklappen,
 * Mausrad auf einem Panel = scrollen, oben links Menue-Groesse, oben Mitte Suche.
 */
public class ClickGui extends Screen {
    static final int ACCENT = 0xFFE0A526;
    private static final int PW = 112;
    private static final int ROW = 15;
    private static final int HEAD = 18;
    private static final int MAXROWS = 12;

    /** Farbpalette fuer jedes Modul: 0 = automatisch, -1 = Regenbogen. */
    static final int[] PALETTE = {0, 0xFFB04BFF, 0xFFFF6FD8, 0xFFFF3B3B, 0xFFFF9F43, 0xFFE0A526, 0xFFFFE04B, 0xFF3CE05A, 0xFF3BF0FF, 0xFF3B8BFF, 0xFFFFFFFF, -1};

    static double scale = 1.0;
    private static final Map<Category, int[]> POS = new EnumMap<>(Category.class);
    private static final Map<Category, Boolean> COLLAPSED = new EnumMap<>(Category.class);
    private static final Map<Category, Integer> SCROLL = new EnumMap<>(Category.class);
    private static String query = "";

    private EditBox search;
    private final long opened = System.currentTimeMillis();
    private Category dragging;
    private int dragDX;
    private int dragDY;
    private boolean wasDown;

    public ClickGui() {
        super(Component.literal("Chaka Laka Client"));
    }

    // ---------- Helfer (auch von anderen Screens benutzt) ----------
    static Button hit(int x, int y, int w, int h, Runnable action) {
        Button b = Button.builder(Component.empty(), btn -> action.run()).bounds(x, y, w, h).build();
        b.setAlpha(0f);
        return b;
    }

    static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    static int rainbow(double t) {
        return 0xFF000000 | (java.awt.Color.HSBtoRGB((float) (t - Math.floor(t)), 0.65f, 1f) & 0xFFFFFF);
    }

    // ---------- Speichern ----------
    static void saveLayout(Properties p) {
        p.setProperty("gui.scale", String.valueOf(scale));
        for (Map.Entry<Category, int[]> e : POS.entrySet()) {
            p.setProperty("gui.pos." + e.getKey().name(), e.getValue()[0] + "," + e.getValue()[1]);
        }
        for (Map.Entry<Category, Boolean> e : COLLAPSED.entrySet()) {
            p.setProperty("gui.collapsed." + e.getKey().name(), String.valueOf(e.getValue()));
        }
    }

    static void loadLayout(Properties p) {
        try {
            scale = Double.parseDouble(p.getProperty("gui.scale", "1.0"));
        } catch (NumberFormatException ignored) {
            scale = 1.0;
        }
        scale = Math.max(0.5, Math.min(1.6, scale));
        for (Category c : Category.values()) {
            String v = p.getProperty("gui.pos." + c.name());
            if (v != null && v.contains(",")) {
                try {
                    String[] t = v.split(",");
                    POS.put(c, new int[] {Integer.parseInt(t[0].trim()), Integer.parseInt(t[1].trim())});
                } catch (NumberFormatException ignored) {
                    // Standardposition
                }
            }
            COLLAPSED.put(c, Boolean.parseBoolean(p.getProperty("gui.collapsed." + c.name(), "false")));
        }
    }

    // ---------- Layout ----------
    private static List<Module> visible(Category c) {
        List<Module> out = new ArrayList<>();
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (Module m : Modules.in(c)) {
            if (q.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(m);
            }
        }
        return out;
    }

    private int[] pos(Category c) {
        int[] p = POS.get(c);
        if (p == null) {
            double vw = this.width / scale;
            int perRow = Math.max(1, (int) ((vw - 8) / (PW + 6)));
            int i = c.ordinal();
            p = new int[] {8 + (i % perRow) * (PW + 6), 28 + (i / perRow) * (HEAD + MAXROWS * ROW + 12)};
            POS.put(c, p);
        }
        return p;
    }

    private int rows(Category c) {
        return Math.min(visible(c).size(), MAXROWS);
    }

    private int scroll(Category c) {
        int total = visible(c).size();
        int max = Math.max(0, total - MAXROWS);
        int s = Math.max(0, Math.min(SCROLL.getOrDefault(c, 0), max));
        SCROLL.put(c, s);
        return s;
    }

    private boolean collapsed(Category c) {
        return COLLAPSED.getOrDefault(c, false);
    }

    private static int px(double v) {
        return (int) Math.round(v * scale);
    }

    private Button vhit(double x, double y, double w, double h, Runnable a) {
        return hit(px(x), px(y), Math.max(1, px(w)), Math.max(1, px(h)), a);
    }

    @Override
    protected void init() {
        if (search == null) {
            search = new EditBox(this.font, 0, 0, 150, 14, Component.literal("Suchen"));
            search.setMaxLength(24);
            search.setHint(Component.literal("Suchen..."));
            search.setResponder(t -> {
                query = t;
                SCROLL.clear();
                this.rebuildWidgets();
            });
            search.setValue(query);
        }
        search.setX((this.width - 150) / 2);
        search.setY(6);
        this.addRenderableWidget(search);
        this.setFocused(search);
        search.setFocused(true);

        this.addRenderableWidget(hit(6, 6, 14, 14, () -> setScale(scale - 0.1)));
        this.addRenderableWidget(hit(50, 6, 14, 14, () -> setScale(scale + 0.1)));
        this.addRenderableWidget(hit(114, 6, 36, 14, () -> this.minecraft.setScreen(new HudEditor(this))));
        this.addRenderableWidget(hit(70, 6, 40, 14, () -> {
            POS.clear();
            scale = 1.0;
            Config.save();
            this.rebuildWidgets();
        }));

        for (Category c : Category.values()) {
            int[] p = pos(c);
            this.addRenderableWidget(vhit(p[0] + PW - 16, p[1], 16, HEAD, () -> {
                COLLAPSED.put(c, !collapsed(c));
                Config.save();
                this.rebuildWidgets();
            }));
            if (collapsed(c)) {
                continue;
            }
            List<Module> list = visible(c);
            int sc = scroll(c);
            for (int r = 0; r < rows(c); r++) {
                final Module m = list.get(sc + r);
                double y = p[1] + HEAD + r * ROW;
                this.addRenderableWidget(vhit(p[0], y, PW - 14, ROW, m::toggle));
                this.addRenderableWidget(vhit(p[0] + PW - 14, y, 14, ROW, () -> this.minecraft.setScreen(new SettingsScreen(this, m))));
            }
        }
    }

    private void setScale(double s) {
        scale = Math.max(0.5, Math.min(1.6, Math.round(s * 10) / 10.0));
        Config.save();
        this.rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        double mx = mouseX / scale, my = mouseY / scale;
        for (Category c : Category.values()) {
            int[] p = pos(c);
            if (!collapsed(c) && mx >= p[0] && mx < p[0] + PW && my >= p[1] && my < p[1] + HEAD + rows(c) * ROW) {
                int old = scroll(c);
                SCROLL.put(c, old - (int) Math.signum(verticalAmount) * 2);
                if (scroll(c) != old) {
                    this.rebuildWidgets();
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public void removed() {
        search = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private String fit(String t, int maxW) {
        while (t.length() > 1 && this.font.width(t) > maxW) {
            t = t.substring(0, t.length() - 1);
        }
        return t;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        long time = System.currentTimeMillis();
        double fade = Math.min(1.0, (time - opened) / 250.0);
        g.fill(0, 0, this.width, this.height, ((int) (0x50 * fade)) << 24);
        Category[] cats = Category.values();
        for (int i = 0; i < 40; i++) {
            double tt = time / 1000.0;
            int px = (int) (((i * 97.3) % this.width + Math.sin(tt * 0.4 + i) * 18 + this.width) % this.width);
            int py = (int) (((i * 53.7 + tt * (6 + (i % 5) * 3)) % this.height));
            int sz = 1 + i % 2;
            g.fill(px, py, px + sz, py + sz, alpha(cats[i % cats.length].color, (int) (0x70 * fade)));
        }
        for (int x = 0; x < this.width; x += 4) {
            g.fill(x, 0, x + 4, 2, rainbow(x / (double) this.width + time / 6000.0));
        }
        // Groessen-Leiste
        g.fill(6, 6, 20, 20, 0xD0161A24);
        g.drawString(this.font, "-", 11, 10, 0xFFE6E9F0, false);
        String pct = Math.round(scale * 100) + "%";
        g.drawString(this.font, pct, 22 + (28 - this.font.width(pct)) / 2, 10, ACCENT, false);
        g.fill(50, 6, 64, 20, 0xD0161A24);
        g.drawString(this.font, "+", 55, 10, 0xFFE6E9F0, false);
        g.fill(114, 6, 150, 20, 0xD0161A24);
        g.drawString(this.font, "HUD", 122, 10, ACCENT, false);
        g.fill(70, 6, 110, 20, 0xD0161A24);
        g.drawString(this.font, "Reset", 74, 10, 0xFFB8BEC9, false);
        String hint = "Kopfzeile ziehen = verschieben   -/+ = Menue-Groesse   Mausrad = scrollen   Tippen = suchen";
        g.drawString(this.font, hint, (this.width - this.font.width(hint)) / 2, this.height - 10, 0xFF8E95A3, false);

        double mx = mouseX / scale, my = mouseY / scale;
        String tip = null;
        g.pose().pushMatrix();
        g.pose().scale((float) scale, (float) scale);
        for (Category c : Category.values()) {
            int[] p = pos(c);
            int col = c.color;
            List<Module> list = visible(c);
            int rows = rows(c), sc = scroll(c);
            boolean col0 = collapsed(c);
            int h = HEAD + (col0 ? 0 : rows * ROW);
            g.fill(p[0], p[1], p[0] + PW, p[1] + h, 0xCC0C0F14);
            g.fill(p[0], p[1], p[0] + PW, p[1] + HEAD, 0xF0141821);
            g.fill(p[0], p[1], p[0] + PW, p[1] + 2, col);
            g.drawString(this.font, c.label, p[0] + 6, p[1] + 6, col, true);
            int on = 0;
            for (Module m : list) {
                if (m.enabled) {
                    on++;
                }
            }
            String cnt = on + "/" + list.size();
            g.drawString(this.font, cnt, p[0] + PW - 20 - this.font.width(cnt), p[1] + 6, on > 0 ? 0xFFFFFFFF : 0xFF6C7380, false);
            g.drawString(this.font, col0 ? "+" : "-", p[0] + PW - 11, p[1] + 6, 0xFFB8BEC9, false);
            if (col0) {
                continue;
            }
            for (int r = 0; r < rows; r++) {
                Module m = list.get(sc + r);
                int y = p[1] + HEAD + r * ROW;
                boolean hover = mx >= p[0] && mx < p[0] + PW && my >= y && my < y + ROW;
                if (m.enabled) {
                    g.fill(p[0], y, p[0] + PW, y + ROW, alpha(col, hover ? 0x60 : 0x40));
                    g.fill(p[0], y, p[0] + 2, y + ROW, col);
                } else if (hover) {
                    g.fill(p[0], y, p[0] + PW, y + ROW, 0x30FFFFFF);
                }
                g.drawString(this.font, fit(m.name, PW - 34), p[0] + 6, y + 4, m.enabled ? 0xFFFFFFFF : 0xFF9AA1AE, false);
                if (m.bind >= 0) {
                    String k = Keys.name(m.bind);
                    g.drawString(this.font, k, p[0] + PW - 15 - this.font.width(k), y + 4, alpha(col, 0xFF), false);
                }
                g.drawString(this.font, ">", p[0] + PW - 10, y + 4, m.enabled ? col : 0xFF6C7380, false);
                if (hover) {
                    tip = m.desc;
                }
            }
            if (list.size() > rows && rows > 0) {
                int bh = rows * ROW;
                int th = Math.max(8, bh * rows / list.size());
                int ty = p[1] + HEAD + (bh - th) * sc / Math.max(1, list.size() - rows);
                g.fill(p[0] + PW - 2, ty, p[0] + PW, ty + th, alpha(col, 0xB0));
            }
        }
        g.pose().popMatrix();

        if (tip != null) {
            int w = this.font.width(tip);
            int tx = Math.max(2, Math.min(mouseX + 8, this.width - w - 6));
            g.fill(tx - 3, mouseY + 8, tx + w + 3, mouseY + 20, 0xF0000000);
            g.drawString(this.font, tip, tx, mouseY + 10, 0xFFFFFFFF, false);
        }

        // Verschieben per Maus: Linke Taste direkt abfragen (kein Event noetig)
        long win = GLFW.glfwGetCurrentContext();
        boolean down = win != 0 && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rebuild = false;
        if (down && !wasDown) {
            for (Category c : Category.values()) {
                int[] p = pos(c);
                if (mx >= p[0] && mx < p[0] + PW - 18 && my >= p[1] && my < p[1] + HEAD) {
                    dragging = c;
                    dragDX = (int) (mx - p[0]);
                    dragDY = (int) (my - p[1]);
                }
            }
        } else if (down && dragging != null) {
            int[] p = pos(dragging);
            p[0] = (int) Math.max(0, Math.min(this.width / scale - PW, mx - dragDX));
            p[1] = (int) Math.max(0, Math.min(this.height / scale - HEAD, my - dragDY));
            rebuild = true;
        } else if (!down && dragging != null) {
            dragging = null;
            Config.save();
        }
        wasDown = down;
        if (rebuild) {
            this.rebuildWidgets();
        }
    }
}
