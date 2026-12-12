package de.pbil.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Liste aller Module + Tick/Render-Verteilung. Ein Modul, das einen Fehler wirft, wird abgeschaltet statt das Spiel zu beenden. */
public final class Modules {
    private static final List<Module> ALL = new ArrayList<>();
    private static final java.util.Set<String> REPORTED = new java.util.HashSet<>();

    public static void init() {
        CombatModules.register(ALL);
        MovementModules.register(ALL);
        PlayerModules.register(ALL);
        RenderModules.register(ALL);
        HudModules.register(ALL);
        CombatExtra.register(ALL);
        MovementExtra.register(ALL);
        MiscModules.register(ALL);
        DonutModules.register(ALL);
        MinerModules.register(ALL);
        BaseModules.register(ALL);
        RenderExtra.register(ALL);
        VisualModules.register(ALL);
        ClientExtra.register(ALL);
        MacroModules.register(ALL);
        CameraModules.register(ALL);
        ExtraModules.register(ALL);
        MoreModules.register(ALL);
        MaceHelper.register(ALL);
        Config.load();
    }

    public static List<Module> all() {
        return ALL;
    }

    public static Module find(String name) {
        for (Module m : ALL) {
            if (m.name.equals(name)) {
                return m;
            }
        }
        return null;
    }

    public static void preTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        for (Module m : ALL) {
            if (m.enabled) {
                try {
                    m.onPreTick();
                } catch (Throwable t) {
                    fail(m, t);
                }
            }
        }
    }

    public static List<Module> in(Category c) {
        List<Module> l = new ArrayList<>();
        for (Module m : ALL) {
            if (m.category == c) {
                l.add(m);
            }
        }
        return l;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        for (Module m : ALL) {
            if (m.bind >= 0) {
                boolean d = Keys.down(m.bind);
                if (d && !m.bindHeld && mc.screen == null) {
                    m.toggle();
                }
                m.bindHeld = d;
            }
        }
        for (Module m : ALL) {
            if (m.enabled) {
                try {
                    m.onTick();
                } catch (Throwable t) {
                    fail(m, t);
                }
            }
        }
    }

    public static void render(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        Hud.reset();
        Draw.current = null;
        for (Module m : ALL) {
            if (m.enabled) {
                try {
                    Draw.current = m;
                    int y0 = Hud.y;
                    Hud.maxW = 0;
                    boolean custom = m.hudX >= 0;
                    if (custom) {
                        Hud.y = Hud.START;
                        g.pose().pushMatrix();
                        g.pose().translate(m.hudX, m.hudY);
                        g.pose().scale(m.hudScale, m.hudScale);
                        g.pose().translate(-4f, -(float) Hud.START);
                    }
                    try {
                        m.onRender(g, partial);
                    } finally {
                        if (custom) {
                            g.pose().popMatrix();
                        }
                    }
                    int y1 = Hud.y;
                    if (custom) {
                        m.hudRect = y1 > Hud.START
                            ? new int[] {m.hudX, m.hudY, (int) (Math.max(Hud.maxW, 40) * m.hudScale), (int) ((y1 - Hud.START) * m.hudScale)} : null;
                        Hud.y = y0;
                    } else {
                        m.hudRect = y1 > y0 ? new int[] {4, y0, Math.max(Hud.maxW, 40), y1 - y0} : null;
                    }
                } catch (Throwable t) {
                    // Zeichenfehler schalten das Modul NICHT mehr ab (sonst verschwindet das ESP "auf einmal"), sie werden nur einmal gemeldet
                    if (REPORTED.add(m.name)) {
                        ChakaLakaClient.LOGGER.error("Zeichenfehler in Modul " + m.name, t);
                        Util.say("Zeichenfehler in " + m.name + ": " + t + " (steht im Log)");
                    }
                }
            }
        }
    }

    private static void fail(Module m, Throwable t) {
        ChakaLakaClient.LOGGER.error("Modul " + m.name + " wurde wegen eines Fehlers abgeschaltet", t);
        m.enabled = false;
        try {
            m.onDisable();
        } catch (Throwable ignored) {
            // nichts weiter tun
        }
    }

    private Modules() {
    }
}
