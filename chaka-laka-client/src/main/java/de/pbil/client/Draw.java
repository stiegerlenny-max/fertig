package de.pbil.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Zeichen-Helfer fuer ESP, Tracer und Nametags (alles 2D mit fill, daher unabhaengig von der Render-Pipeline). */
final class Draw {
    /** Projektion fuer das aktuelle Bild (auch in der 3rd-Person-Ansicht F5/F6). */
    static Proj proj(float partial) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.level == null) {
            return null;
        }
        Entity cam = mc.getCameraEntity() != null ? mc.getCameraEntity() : p;
        var eye = cam.getEyePosition(partial);
        float yaw = cam.getViewYRot(partial), pitch = cam.getViewXRot(partial);
        var type = mc.options.getCameraType();
        if (!type.isFirstPerson()) {
            if (type.isMirrored()) {
                yaw += 180f;
                pitch = -pitch;
            }
            double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
            net.minecraft.world.phys.Vec3 dir = new net.minecraft.world.phys.Vec3(-Math.sin(yr) * Math.cos(pr), -Math.sin(pr), Math.cos(yr) * Math.cos(pr));
            net.minecraft.world.phys.Vec3 want = eye.subtract(dir.scale(4.0));
            var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(eye, want,
                net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, cam));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                double d = Math.max(0, hit.getLocation().distanceTo(eye) - 0.2);
                eye = eye.subtract(dir.scale(d));
            } else {
                eye = want;
            }
        }
        return new Proj(eye.x, eye.y, eye.z, yaw, pitch, mc.options.fov().get(),
            mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    /** Modul, das gerade zeichnet - seine gewaehlte Farbe ueberschreibt alle Zeichenfarben. */
    static Module current;

    static int cc(int color) {
        Module m = current;
        if (m == null || m.color == 0) {
            return color;
        }
        int rgb = m.color == -1 ? ClickGui.rainbow(System.currentTimeMillis() / 3000.0) : m.color;
        return (color & 0xFF000000) | (rgb & 0xFFFFFF);
    }

    static final int PURPLE = 0xFFB04BFF;

    /** Lila fuer alle ESPs (Einstellung im Modul "HUD Stil": ESP-Farbe 1 = lila, 2 = Originalfarben). */
    private static final int[] PALETTE = {0, PURPLE, 0, 0xFFFF3B3B, 0xFFFFE04B, 0xFF3CE05A, 0xFF3B8BFF, 0xFFFF6FD8, 0xFFFFFFFF, 0xFF3BF0FF, 0xFFFF9F43};

    static int tint(int color) {
        int m = HudModules.HudStyle.ESP.asInt();
        if (m == 2) {
            return color;
        }
        if (m == 11) {
            return ClickGui.rainbow(System.currentTimeMillis() / 3000.0);
        }
        return PALETTE[Math.max(1, Math.min(10, m))];
    }

    /** Zeichnet in echten Bildschirm-Pixeln (nicht in dicken GUI-Pixeln) -> scharfe, saubere Linien. */
    static void hires(GuiGraphics g, Runnable r) {
        double gs = Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().scale((float) (1.0 / gs), (float) (1.0 / gs));
        r.run();
        g.pose().popMatrix();
    }

    static void outline(GuiGraphics g, double x0, double y0, double x1, double y1, int colorIn) {
        final int color = cc(colorIn);
        double gs = Minecraft.getInstance().getWindow().getGuiScale();
        int a = (int) Math.floor(x0 * gs), b = (int) Math.floor(y0 * gs), c = (int) Math.ceil(x1 * gs), d = (int) Math.ceil(y1 * gs);
        if (c - a > 20000 || d - b > 20000) {
            return;
        }
        hires(g, () -> {
            g.fill(a, b, c, b + 2, color);
            g.fill(a, d - 2, c, d, color);
            g.fill(a, b, a + 2, d, color);
            g.fill(c - 2, b, c, d, color);
        });
    }

    /** Sauberes Viereck um die ganze Box (auch wenn sie teilweise hinter dir liegt), optional leicht gefuellt. */
    static void rect(GuiGraphics g, Proj pr, AABB bb, int color, boolean fill) {
        color = cc(color);
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        boolean any = false;
        double[][] c = new double[8][];
        for (int i = 0; i < 8; i++) {
            c[i] = new double[] {(i & 1) == 0 ? bb.minX : bb.maxX, (i & 2) == 0 ? bb.minY : bb.maxY, (i & 4) == 0 ? bb.minZ : bb.maxZ};
        }
        for (int[] e : EDGES) {
            double[] s = pr.segment(c[e[0]][0], c[e[0]][1], c[e[0]][2], c[e[1]][0], c[e[1]][1], c[e[1]][2]);
            if (s != null) {
                any = true;
                minX = Math.min(minX, Math.min(s[0], s[2]));
                maxX = Math.max(maxX, Math.max(s[0], s[2]));
                minY = Math.min(minY, Math.min(s[1], s[3]));
                maxY = Math.max(maxY, Math.max(s[1], s[3]));
            }
        }
        if (!any) {
            return;
        }
        if (fill) {
            int fc = (0x28 << 24) | (color & 0xFFFFFF);
            Minecraft mc = Minecraft.getInstance();
            int fx0 = (int) Math.max(0, minX), fy0 = (int) Math.max(0, minY);
            int fx1 = (int) Math.min(mc.getWindow().getGuiScaledWidth(), maxX), fy1 = (int) Math.min(mc.getWindow().getGuiScaledHeight(), maxY);
            if (fx1 > fx0 && fy1 > fy0) {
                g.fill(fx0, fy0, fx1, fy1, fc);
            }
        }
        outline(g, minX, minY, maxX, maxY, color);
    }

    /** Schneidet die Strecke am Bildschirmrand ab (Liang-Barsky), damit lange Linien nie "verschwinden". */
    private static double[] clip(double x0, double y0, double x1, double y1, double w, double h) {
        if (Double.isNaN(x0 + y0 + x1 + y1) || Double.isInfinite(x0 + y0 + x1 + y1)) {
            return null;
        }
        double dx = x1 - x0, dy = y1 - y0;
        double[] p = {-dx, dx, -dy, dy};
        double[] q = {x0 + 2, w + 2 - x0, y0 + 2, h + 2 - y0};
        double t0 = 0, t1 = 1;
        for (int i = 0; i < 4; i++) {
            if (p[i] == 0) {
                if (q[i] < 0) {
                    return null;
                }
            } else {
                double t = q[i] / p[i];
                if (p[i] < 0) {
                    if (t > t1) {
                        return null;
                    }
                    t0 = Math.max(t0, t);
                } else {
                    if (t < t0) {
                        return null;
                    }
                    t1 = Math.min(t1, t);
                }
            }
        }
        return new double[] {x0 + dx * t0, y0 + dy * t0, x0 + dx * t1, y0 + dy * t1};
    }

    static void line(GuiGraphics g, double x0, double y0, double x1, double y1, int colorIn) {
        final int color = cc(colorIn);
        Minecraft mc = Minecraft.getInstance();
        double gs = mc.getWindow().getGuiScale();
        double[] c = clip(x0 * gs, y0 * gs, x1 * gs, y1 * gs, mc.getWindow().getGuiScaledWidth() * gs, mc.getWindow().getGuiScaledHeight() * gs);
        if (c == null) {
            return;
        }
        double dx = c[2] - c[0], dy = c[3] - c[1];
        hires(g, () -> {
            // Pro Pixelzeile/-spalte nur EIN Rechteck (statt vieler Punkte): fast senkrechte Linien kosten fast nichts
            if (Math.abs(dx) >= Math.abs(dy)) {
                if (Math.abs(dy) < 0.5) {
                    int y = (int) Math.round(c[1]);
                    g.fill((int) Math.floor(Math.min(c[0], c[2])), y, (int) Math.ceil(Math.max(c[0], c[2])) + 2, y + 2, color);
                    return;
                }
                int ya = (int) Math.round(c[1]), yb = (int) Math.round(c[3]), st = yb >= ya ? 1 : -1;
                for (int y = ya, k = 0; k < 8000; y += st, k++) {
                    double tA = Math.max(0, Math.min(1, ((y - 0.5 * st) - c[1]) / dy));
                    double tB = Math.max(0, Math.min(1, ((y + 0.5 * st) - c[1]) / dy));
                    double xa = c[0] + dx * tA, xb = c[0] + dx * tB;
                    g.fill((int) Math.floor(Math.min(xa, xb)), y, (int) Math.ceil(Math.max(xa, xb)) + 2, y + 2, color);
                    if (y == yb) {
                        break;
                    }
                }
            } else {
                if (Math.abs(dx) < 0.5) {
                    int x = (int) Math.round(c[0]);
                    g.fill(x, (int) Math.floor(Math.min(c[1], c[3])), x + 2, (int) Math.ceil(Math.max(c[1], c[3])) + 2, color);
                    return;
                }
                int xa0 = (int) Math.round(c[0]), xb0 = (int) Math.round(c[2]), st = xb0 >= xa0 ? 1 : -1;
                for (int x = xa0, k = 0; k < 8000; x += st, k++) {
                    double tA = Math.max(0, Math.min(1, ((x - 0.5 * st) - c[0]) / dx));
                    double tB = Math.max(0, Math.min(1, ((x + 0.5 * st) - c[0]) / dx));
                    double ya2 = c[1] + dy * tA, yb2 = c[1] + dy * tB;
                    g.fill(x, (int) Math.floor(Math.min(ya2, yb2)), x + 2, (int) Math.ceil(Math.max(ya2, yb2)) + 2, color);
                    if (x == xb0) {
                        break;
                    }
                }
            }
        });
    }

    /** Gefuelltes Vieleck aus Weltpunkten (an der Kamera-Ebene abgeschnitten), halbtransparent. */
    static void fillPoly(GuiGraphics g, Proj pr, double[][] world, int color) {
        color = cc(color);
        java.util.List<double[]> in = new java.util.ArrayList<>(java.util.Arrays.asList(world));
        java.util.List<double[]> out = new java.util.ArrayList<>();
        final double near = 0.1;
        for (int i = 0; i < in.size(); i++) {
            double[] a = in.get(i), b = in.get((i + 1) % in.size());
            double da = pr.depth(a[0], a[1], a[2]) - near, db = pr.depth(b[0], b[1], b[2]) - near;
            if (da >= 0) {
                out.add(a);
            }
            if ((da >= 0) != (db >= 0)) {
                double t = da / (da - db);
                out.add(new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t});
            }
        }
        if (out.size() < 3) {
            return;
        }
        java.util.List<double[]> sc = new java.util.ArrayList<>();
        for (double[] w : out) {
            double[] q = pr.project(w[0], w[1], w[2]);
            if (q == null) {
                return;
            }
            sc.add(q);
        }
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (double[] q : sc) {
            minY = Math.min(minY, q[1]);
            maxY = Math.max(maxY, q[1]);
        }
        int y0 = (int) Math.max(0, Math.floor(minY)), y1 = (int) Math.min(sh - 1, Math.ceil(maxY));
        for (int y = y0; y <= y1; y++) {
            double yc = y + 0.5, xl = Double.MAX_VALUE, xr = -Double.MAX_VALUE;
            for (int i = 0; i < sc.size(); i++) {
                double[] a = sc.get(i), b = sc.get((i + 1) % sc.size());
                if ((a[1] <= yc && b[1] > yc) || (b[1] <= yc && a[1] > yc)) {
                    double x = a[0] + (yc - a[1]) / (b[1] - a[1]) * (b[0] - a[0]);
                    xl = Math.min(xl, x);
                    xr = Math.max(xr, x);
                }
            }
            if (xr > xl) {
                int xa = (int) Math.max(0, xl), xb = (int) Math.min(sw, xr);
                if (xb > xa) {
                    g.fill(xa, y, xb, y + 1, color);
                }
            }
        }
    }

    /** Riesiger Bereich: 4 halbtransparente Waende + Kanten, von minY bis maxY. */
    static void area(GuiGraphics g, Proj pr, double x0, double z0, double x1, double z1, double minY, double maxY, int color) {
        int fill = (0x30 << 24) | (color & 0xFFFFFF);
        double[][] c = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            fillPoly(g, pr, new double[][] {
                {c[i][0], minY, c[i][1]}, {c[j][0], minY, c[j][1]}, {c[j][0], maxY, c[j][1]}, {c[i][0], maxY, c[i][1]}}, fill);
        }
        column(g, pr, x0, z0, x1, z1, minY, maxY, color);
    }

    static void centered(GuiGraphics g, String text, double cx, double y, int color) {
        color = cc(color);
        Minecraft mc = Minecraft.getInstance();
        int w = mc.font.width(text);
        g.fill((int) cx - w / 2 - 2, (int) y - 1, (int) cx + w / 2 + 2, (int) y + 9, 0x90000000);
        g.drawString(mc.font, text, (int) cx - w / 2, (int) y, color, false);
    }

    private static final int[][] EDGES = {
        {0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    /** Echte 3D-Hitbox (12 Kanten), auch wenn die Kamera nah dran oder innerhalb der Box ist. */
    static void box3d(GuiGraphics g, Proj pr, AABB bb, int color) {
        double[][] c = new double[8][];
        for (int i = 0; i < 8; i++) {
            c[i] = new double[] {(i & 1) == 0 ? bb.minX : bb.maxX, (i & 2) == 0 ? bb.minY : bb.maxY, (i & 4) == 0 ? bb.minZ : bb.maxZ};
        }
        for (int[] e : EDGES) {
            double[] s = pr.segment(c[e[0]][0], c[e[0]][1], c[e[0]][2], c[e[1]][0], c[e[1]][1], c[e[1]][2]);
            if (s != null) {
                line(g, s[0], s[1], s[2], s[3], color);
            }
        }
    }

    /** Hohe Saeule (z.B. ganzer Chunk von ganz oben bis Bedrock): 4 Kanten + Ringe alle 16 Bloecke. */
    static void column(GuiGraphics g, Proj pr, double x0, double z0, double x1, double z1, double minY, double maxY, int color) {
        double[][] c = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
        for (int i = 0; i < 4; i++) {
            double[] s = pr.segment(c[i][0], minY, c[i][1], c[i][0], maxY, c[i][1]);
            if (s != null) {
                line(g, s[0], s[1], s[2], s[3], color);
            }
        }
        for (double y = minY; y <= maxY + 0.01; y += 32) {
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                double[] s = pr.segment(c[i][0], y, c[i][1], c[j][0], y, c[j][1]);
                if (s != null) {
                    line(g, s[0], s[1], s[2], s[3], color);
                }
            }
        }
    }

    /** Kasten-ESP um eine Welt-Box. Gibt das Bildschirmrechteck zurueck (oder null). */
    static double[] box(GuiGraphics g, Proj pr, AABB bb, int color) {
        rect(g, pr, bb, tint(color), true);
        return pr.box(bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ);
    }

    private Draw() {
    }
}
