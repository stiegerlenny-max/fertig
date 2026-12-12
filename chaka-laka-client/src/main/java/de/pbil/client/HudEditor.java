package de.pbil.client;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** HUD-Editor: jedes HUD-Element mit der Maus verschieben, Mausrad = Groesse. Das echte HUD bleibt live sichtbar. */
public class HudEditor extends Screen {
    private final Screen parent;
    private Module dragging;
    private int dx;
    private int dy;
    private boolean wasDown;

    public HudEditor(Screen parent) {
        super(Component.literal("HUD Editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> this.onClose())
            .bounds(this.width / 2 - 105, this.height - 26, 100, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Alles zuruecksetzen"), b -> {
            for (Module m : Modules.all()) {
                m.hudX = -1;
                m.hudY = -1;
                m.hudScale = 1f;
            }
            Config.save();
        }).bounds(this.width / 2 + 5, this.height - 26, 120, 20).build());
    }

    @Override
    public void onClose() {
        Config.save();
        this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private Module at(double mx, double my) {
        Module found = null;
        for (Module m : Modules.all()) {
            int[] r = m.hudRect;
            if (m.enabled && r != null && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                found = m;
            }
        }
        return found;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double hx, double vy) {
        Module m = at(mouseX, mouseY);
        if (m != null && m.hudRect != null) {
            if (m.hudX < 0) {
                m.hudX = m.hudRect[0];
                m.hudY = m.hudRect[1];
            }
            m.hudScale = (float) Math.max(0.5, Math.min(3.0, Math.round((m.hudScale + Math.signum(vy) * 0.1) * 10) / 10.0));
        }
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        String t = "HUD Editor: Element ziehen = verschieben, Mausrad = Groesse";
        g.drawString(this.font, t, (this.width - this.font.width(t)) / 2, 8, ClickGui.ACCENT, true);
        Module hover = at(mouseX, mouseY);
        for (Module m : Modules.all()) {
            int[] r = m.hudRect;
            if (!m.enabled || r == null) {
                continue;
            }
            int col = m.category.color;
            boolean hot = m == hover || m == dragging;
            g.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1, ClickGui.alpha(col, hot ? 0x50 : 0x22));
            g.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1], col);
            g.fill(r[0] - 1, r[1] + r[3], r[0] + r[2] + 1, r[1] + r[3] + 1, col);
            g.fill(r[0] - 1, r[1], r[0], r[1] + r[3], col);
            g.fill(r[0] + r[2], r[1], r[0] + r[2] + 1, r[1] + r[3], col);
            g.drawString(this.font, m.name + (m.hudScale != 1f ? "  x" + m.hudScale : ""), r[0], r[1] - 10, col, true);
        }
        long win = GLFW.glfwGetCurrentContext();
        boolean down = win != 0 && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown) {
            Module m = at(mouseX, mouseY);
            if (m != null) {
                dragging = m;
                dx = mouseX - m.hudRect[0];
                dy = mouseY - m.hudRect[1];
                if (m.hudX < 0) {
                    m.hudX = m.hudRect[0];
                    m.hudY = m.hudRect[1];
                }
            }
        } else if (down && dragging != null) {
            dragging.hudX = Math.max(0, Math.min(this.width - 20, mouseX - dx));
            dragging.hudY = Math.max(10, Math.min(this.height - 20, mouseY - dy));
        } else if (!down && dragging != null) {
            dragging = null;
            Config.save();
        }
        wasDown = down;
    }
}
