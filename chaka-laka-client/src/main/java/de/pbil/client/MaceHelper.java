package de.pbil.client;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;

/** Mace-Hilfen: Slot-Wechsel per Taste (Axt = Slot 3, Mace = Slot 2) und Anzeige von Fallhoehe/Schaden. Kein Auto-Angriff. */
final class MaceHelper {
    static final int MACE_SLOT = 1; // Hotbar-Slot 2
    static final int AXE_SLOT = 2;  // Hotbar-Slot 3

    static void register(List<Module> list) {
        list.add(new SlotSwap());
        list.add(new MaceHud());
    }

    /** Eine Taste (im Menue binden): wechselt zwischen Mace (Slot 2) und Axt (Slot 3). Angreifen machst du selbst. */
    static final class SlotSwap extends Module {
        SlotSwap() {
            super("Axt/Mace Wechsel", Category.COMBAT, "Taste binden: wechselt zwischen Mace (Slot 2) und Axt (Slot 3). Der Schlag bleibt bei dir");
        }

        @Override
        public void onEnable() {
            if (mc.player != null) {
                var inv = mc.player.getInventory();
                inv.setSelectedSlot(inv.getSelectedSlot() == AXE_SLOT ? MACE_SLOT : AXE_SLOT);
            }
            // Einmal-Aktion: sofort wieder aus, damit die Taste beim naechsten Druck erneut wechselt.
            enabled = false;
        }
    }

    /** Zeigt Fallhoehe, den Mace-Bonusschaden dazu und den Waffen-Cooldown. */
    static final class MaceHud extends Module {
        MaceHud() {
            super("Mace HUD", Category.COMBAT, "Fallhoehe, ungefaehrer Mace-Bonusschaden und Cooldown im HUD");
        }

        /** Mace-Bonusschaden: 4 pro Block bis 3, 2 pro Block bis 8, danach 1 pro Block. */
        static double bonus(double fall) {
            return Math.min(fall, 3) * 4 + Math.max(0, Math.min(fall - 3, 5)) * 2 + Math.max(0, fall - 8);
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            double fall = mc.player.fallDistance;
            float cd = Math.min(1f, mc.player.getAttackStrengthScale(0f));
            int slot = mc.player.getInventory().getSelectedSlot() + 1;
            String held = slot == MACE_SLOT + 1 ? "Mace" : slot == AXE_SLOT + 1 ? "Axt" : "Slot " + slot;
            Hud.line(g, String.format(Locale.ROOT, "%s  Fall %.1f Bl.  Bonus +%.1f  Cooldown %d%%", held, fall, bonus(fall), Math.round(cd * 100)),
                cd >= 1f ? 0xFF3CE05A : 0xFFFFC832);
        }
    }

    private MaceHelper() {
    }
}
