package de.pbil.client;

import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Zweite grosse Ladung Module: PvP-HUDs, Utility, Visuals. */
final class MoreModules {
    static void register(List<Module> l) {
        // Visuals
        l.add(new ChinaHat());
        l.add(new DamageIndicator());
        l.add(new LogoutSpots());
        l.add(new ExtraModules.Trails("Player Trails", "Spur hinter Spielern", Set.of("player"), 0xFFFF6FD8));
        // PvP
        l.add(new TotemPops());
        l.add(new Line("Crystal Counter", Category.COMBAT, "Crystals im Inventar + in der Naehe",
            () -> "Crystals: " + Util.count(Items.END_CRYSTAL) + " (Inventar)  " + nearby("end_crystal") + " (Welt)"));
        l.add(new Line("Arrow Counter", Category.COMBAT, "Pfeile im Inventar",
            () -> "Pfeile: " + (Util.count(Items.ARROW) + Util.count(Items.SPECTRAL_ARROW) + Util.count(Items.TIPPED_ARROW))));
        l.add(new Line("Attack Range Display", Category.COMBAT, "Abstand zum Ziel im Fadenkreuz", () -> {
            if (mc().hitResult instanceof EntityHitResult r) {
                return String.format(Locale.ROOT, "Ziel: %.2f Bloecke", mc().player.distanceTo(r.getEntity()));
            }
            return "Ziel: -";
        }));
        l.add(new Cps());
        l.add(new CombatTimer());
        l.add(new CombatStats());
        l.add(new CooldownHud());
        l.add(new HitSound());
        l.add(new PotionHud());
        l.add(new DurabilityAlert());
        l.add(new InventoryViewer());
        // Utility
        l.add(new AutoRefill());
        l.add(new InventoryCleaner());
        l.add(new CoordLogger());
        l.add(new Line("Server Info HUD", Category.CLIENT, "Server-Adresse, Spielerzahl, Ping", () -> {
            var s = mc().getCurrentServer();
            int n = mc().getConnection() == null ? 0 : mc().getConnection().getOnlinePlayers().size();
            return (s == null ? "Einzelspieler" : s.ip) + "  Spieler " + n + "  Ping " + ExtraModules.ping(mc().player) + "ms";
        }));
        l.add(new FriendNotify());
        l.add(new Minimap());
        l.add(new KillEffects());
    }

    static net.minecraft.client.Minecraft mc() {
        return net.minecraft.client.Minecraft.getInstance();
    }

    static int nearby(String type) {
        int n = 0;
        for (Entity e : mc().level.entitiesForRendering()) {
            if (ExtraModules.type(e).equals(type)) {
                n++;
            }
        }
        return n;
    }

    /** HUD-Zeile mit frei waehlbarer Kategorie. */
    static final class Line extends Module {
        private final java.util.function.Supplier<String> text;

        Line(String name, Category c, String desc, java.util.function.Supplier<String> text) {
            super(name, c, desc);
            this.text = text;
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Hud.line(g, text.get(), category.color);
        }
    }

    // ---------- Visuals ----------
    static final class ChinaHat extends Module {
        private final Setting radius = num("Radius", 0.55, 0.3, 1.0, 0.05);

        ChinaHat() {
            super("China Hat", Category.RENDER, "Kegelhut ueber Spielern (auch ueber dir in F5)");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            List<Entity> list = Util.entities(x -> x instanceof Player && x.isAlive());
            list.add(mc().player);
            for (Entity e : list) {
                AABB bb = Util.smoothBox(e, pt);
                double x = (bb.minX + bb.maxX) / 2, z = (bb.minZ + bb.maxZ) / 2, y = bb.maxY + 0.05;
                double r = radius.get();
                int seg = 24;
                double[] prev = null;
                for (int i = 0; i <= seg; i++) {
                    double a = Math.PI * 2 * i / seg;
                    double[] cur = {x + Math.cos(a) * r, y, z + Math.sin(a) * r};
                    if (prev != null) {
                        double[] s = pr.segment(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2]);
                        if (s != null) {
                            Draw.line(g, s[0], s[1], s[2], s[3], 0xFFE0A526);
                        }
                    }
                    if (i % 3 == 0) {
                        double[] s = pr.segment(cur[0], cur[1], cur[2], x, y + 0.4, z);
                        if (s != null) {
                            Draw.line(g, s[0], s[1], s[2], s[3], 0xFFFF6FD8);
                        }
                    }
                    prev = cur;
                }
            }
        }
    }

    static final class DamageIndicator extends Module {
        private final Map<Integer, Float> hp = new HashMap<>();
        private final List<Object[]> floats = new ArrayList<>();

        DamageIndicator() {
            super("Damage Indicator", Category.RENDER, "Schadenszahlen schweben ueber getroffenen Zielen");
        }

        @Override
        public void onTick() {
            Set<Integer> alive = new HashSet<>();
            for (Entity e : Util.entities(x -> x instanceof LivingEntity && x.isAlive())) {
                LivingEntity le = (LivingEntity) e;
                alive.add(e.getId());
                Float old = hp.put(e.getId(), le.getHealth());
                if (old != null && Math.abs(old - le.getHealth()) >= 0.5f) {
                    float d = le.getHealth() - old;
                    floats.add(new Object[] {(d < 0 ? "" : "+") + String.format(Locale.ROOT, "%.1f", d), e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(),
                        System.currentTimeMillis(), d < 0});
                }
            }
            hp.keySet().removeIf(k -> !alive.contains(k));
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            long now = System.currentTimeMillis();
            floats.removeIf(o -> now - (Long) o[4] > 1500);
            if (pr == null) {
                return;
            }
            for (Object[] o : floats) {
                double age = (now - (Long) o[4]) / 1500.0;
                double[] p = pr.project((Double) o[1], (Double) o[2] + age * 1.2, (Double) o[3]);
                if (p != null) {
                    Draw.centered(g, (String) o[0], p[0], p[1], (Boolean) o[5] ? 0xFFFF3B3B : 0xFF3CE05A);
                }
            }
        }

        @Override
        public void onDisable() {
            hp.clear();
            floats.clear();
        }
    }

    static final class LogoutSpots extends Module {
        private final Map<String, Vec3> seen = new HashMap<>();
        private final List<Object[]> spots = new ArrayList<>();

        LogoutSpots() {
            super("Logout Spots", Category.RENDER, "Merkt, wo Spieler den Server verlassen haben");
        }

        @Override
        public void onTick() {
            Set<String> now = new HashSet<>();
            for (Entity e : Util.entities(x -> x instanceof Player && x.isAlive())) {
                String n = e.getName().getString();
                now.add(n);
                seen.put(n, e.position());
            }
            var c = mc().getConnection();
            for (var it = seen.entrySet().iterator(); it.hasNext();) {
                var en = it.next();
                if (!now.contains(en.getKey()) && c != null && c.getPlayerInfo(en.getKey()) == null) {
                    spots.add(new Object[] {en.getKey(), en.getValue(), System.currentTimeMillis()});
                    Util.say(en.getKey() + " hat sich ausgeloggt bei " + (int) en.getValue().x + " " + (int) en.getValue().y + " " + (int) en.getValue().z);
                    it.remove();
                }
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            long now = System.currentTimeMillis();
            spots.removeIf(o -> now - (Long) o[2] > 600_000);
            if (pr == null) {
                return;
            }
            for (Object[] o : spots) {
                Vec3 v = (Vec3) o[1];
                Draw.rect(g, pr, new AABB(v.x - 0.3, v.y, v.z - 0.3, v.x + 0.3, v.y + 1.8, v.z + 0.3), 0xFF8E95A3, true);
                double[] p = pr.project(v.x, v.y + 2.2, v.z);
                if (p != null) {
                    Draw.centered(g, o[0] + " (Logout)  " + (int) Math.sqrt(mc().player.distanceToSqr(v.x, v.y, v.z)) + "m", p[0], p[1], 0xFF8E95A3);
                }
            }
        }

        @Override
        public void onDisable() {
            seen.clear();
        }
    }

    // ---------- PvP ----------
    static int totemsHeld(Player p) {
        int n = 0;
        if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            n += p.getOffhandItem().getCount();
        }
        if (p.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) {
            n += p.getMainHandItem().getCount();
        }
        return n;
    }

    static final class TotemPops extends Module {
        private final Map<String, Integer> held = new HashMap<>();
        private final Map<String, Integer> pops = new HashMap<>();

        TotemPops() {
            super("Totem Pop Counter", Category.COMBAT, "Zaehlt (geschaetzt) Totem-Pops und gehaltene Totems anderer Spieler");
            action("Zaehler zuruecksetzen", pops::clear);
        }

        @Override
        public void onTick() {
            for (Entity e : Util.entities(x -> x instanceof Player && x.isAlive())) {
                String n = e.getName().getString();
                int now = totemsHeld((Player) e);
                Integer old = held.put(n, now);
                if (old != null && now < old && ((Player) e).hurtTime > 0) {
                    pops.merge(n, 1, Integer::sum);
                    Util.say(n + " hat einen Totem verloren (" + pops.get(n) + ")");
                }
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            int shown = 0;
            for (var en : pops.entrySet()) {
                if (shown++ > 5) {
                    break;
                }
                Hud.line(g, "Pops " + en.getKey() + ": " + en.getValue(), category.color);
            }
            int total = 0;
            for (int v : held.values()) {
                total += v;
            }
            if (!held.isEmpty()) {
                Hud.line(g, "Totems in Haenden: " + total, category.color);
            }
        }

        @Override
        public void onDisable() {
            held.clear();
        }
    }

    /** Zaehlt Klicks pro Sekunde. */
    static final class Cps extends Module {
        private final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
        private boolean lw, rw;

        Cps() {
            super("CPS Counter", Category.COMBAT, "Klicks pro Sekunde (links / rechts)");
        }

        @Override
        public void onTick() {
            long now = System.currentTimeMillis();
            boolean l = mc().options.keyAttack.isDown(), r = mc().options.keyUse.isDown();
            if (l && !lw) {
                left.add(now);
            }
            if (r && !rw) {
                right.add(now);
            }
            lw = l;
            rw = r;
            while (!left.isEmpty() && now - left.peekFirst() > 1000) {
                left.pollFirst();
            }
            while (!right.isEmpty() && now - right.peekFirst() > 1000) {
                right.pollFirst();
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Hud.line(g, "CPS: " + left.size() + " | " + right.size(), category.color);
        }
    }

    static final class CombatTimer extends Module {
        private long last;
        private boolean wasDown;

        CombatTimer() {
            super("Combat Timer", Category.COMBAT, "Sekunden seit dem letzten Treffer / Schaden");
        }

        @Override
        public void onTick() {
            boolean d = mc().options.keyAttack.isDown();
            if (d && !wasDown && mc().hitResult instanceof EntityHitResult) {
                last = System.currentTimeMillis();
            }
            wasDown = d;
            if (mc().player.hurtTime > 0) {
                last = System.currentTimeMillis();
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            if (last == 0) {
                return;
            }
            long s = (System.currentTimeMillis() - last) / 1000;
            Hud.line(g, s < 30 ? "IM KAMPF  " + s + "s" : "Kampf vorbei (" + s + "s)", s < 30 ? 0xFFFF3B3B : 0xFF8E95A3);
        }
    }

    static final class CombatStats extends Module {
        private int swings;
        private int hits;
        private boolean wasDown;

        CombatStats() {
            super("Combat Statistics", Category.COMBAT, "Schlaege, Treffer und Trefferquote");
            action("Zuruecksetzen", () -> {
                swings = 0;
                hits = 0;
            });
        }

        @Override
        public void onTick() {
            boolean d = mc().options.keyAttack.isDown();
            if (d && !wasDown) {
                swings++;
                if (mc().hitResult instanceof EntityHitResult) {
                    hits++;
                }
            }
            wasDown = d;
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Hud.line(g, "Treffer " + hits + "/" + swings + "  (" + (swings == 0 ? 0 : hits * 100 / swings) + "%)", category.color);
        }
    }

    static final class CooldownHud extends Module {
        CooldownHud() {
            super("Cooldown HUD", Category.COMBAT, "Waffen-Cooldown als Balken am Fadenkreuz");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            float s = Math.min(1f, mc().player.getAttackStrengthScale(0f));
            int cx = mc().getWindow().getGuiScaledWidth() / 2, cy = mc().getWindow().getGuiScaledHeight() / 2 + 14;
            g.fill(cx - 20, cy, cx + 20, cy + 3, 0x90000000);
            g.fill(cx - 20, cy, cx - 20 + (int) (40 * s), cy + 3, s >= 1f ? 0xFF3CE05A : 0xFFFFC832);
        }
    }

    static final class HitSound extends Module {
        private final Setting sound = num("Sound", 1, 1, 3, 1).labels("Treffer", "Orb", "Amboss");
        private final Setting pitch = num("Tonhoehe", 1.0, 0.5, 2.0, 0.1);
        private boolean wasDown;

        HitSound() {
            super("Hit Sound", Category.COMBAT, "Eigener Sound, wenn du ein Ziel triffst");
        }

        @Override
        public void onTick() {
            boolean d = mc().options.keyAttack.isDown();
            if (d && !wasDown && mc().hitResult instanceof EntityHitResult) {
                var snd = switch (sound.asInt()) {
                    case 2 -> net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP;
                    case 3 -> net.minecraft.sounds.SoundEvents.ANVIL_LAND;
                    default -> net.minecraft.sounds.SoundEvents.ARROW_HIT_PLAYER;
                };
                mc().player.playSound(snd, 0.8f, (float) pitch.get());
            }
            wasDown = d;
        }
    }

    static final class PotionHud extends Module {
        PotionHud() {
            super("Potion Effects HUD", Category.COMBAT, "Aktive Traenke mit Restzeit");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            for (var e : mc().player.getActiveEffects()) {
                int s = e.getDuration() / 20;
                Hud.line(g, e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + "  " + s / 60 + ":" + String.format("%02d", s % 60), category.color);
            }
        }
    }

    static final class DurabilityAlert extends Module {
        private final Setting percent = num("Warnen unter (%)", 25, 5, 80, 5);
        private long lastWarn;

        DurabilityAlert() {
            super("Armor Durability Warning", Category.COMBAT, "Warnt, wenn deine Ruestung fast kaputt ist");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (EquipmentSlot s : slots) {
                ItemStack st = mc().player.getItemBySlot(s);
                if (st.isEmpty() || !st.isDamageableItem()) {
                    continue;
                }
                int left = st.getMaxDamage() - st.getDamageValue();
                int pc = left * 100 / Math.max(1, st.getMaxDamage());
                if (pc < percent.asInt()) {
                    Hud.line(g, "! " + st.getHoverName().getString() + " nur noch " + pc + "%", 0xFFFF3B3B);
                    if (System.currentTimeMillis() - lastWarn > 15000) {
                        lastWarn = System.currentTimeMillis();
                        ExtraModules.Notifications.push("Ruestung fast kaputt: " + st.getHoverName().getString(), 0xFFFF3B3B);
                    }
                }
            }
        }
    }

    static final class InventoryViewer extends Module {
        InventoryViewer() {
            super("Inventory Viewer", Category.CLIENT, "Dein Inventar (3 Reihen) als HUD");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            int y0 = Hud.block(3 * 18 + 2);
            g.fill(3, y0 - 1, 3 + 9 * 18 + 1, y0 + 3 * 18 + 1, 0x90000000);
            for (int i = 0; i < 27; i++) {
                ItemStack st = mc().player.getInventory().getItem(9 + i);
                if (st.isEmpty()) {
                    continue;
                }
                int x = 4 + (i % 9) * 18, y = y0 + (i / 9) * 18;
                g.renderItem(st, x, y);
                g.renderItemDecorations(mc().font, st, x, y);
            }
        }
    }

    // ---------- Utility ----------
    static final class AutoRefill extends Module {
        private final Setting below = num("Auffuellen unter", 16, 2, 48, 2);
        private int wait;

        AutoRefill() {
            super("Auto Refill", Category.MISC, "Fuellt Stacks in der Hotbar aus dem Inventar auf");
        }

        @Override
        public void onTick() {
            if (mc().screen != null || wait-- > 0) {
                return;
            }
            var inv = mc().player.getInventory();
            for (int i = 0; i < 9; i++) {
                ItemStack hb = inv.getItem(i);
                if (hb.isEmpty() || !hb.isStackable() || hb.getCount() > below.asInt() || hb.getCount() >= hb.getMaxStackSize()) {
                    continue;
                }
                for (int j = 9; j < 36; j++) {
                    ItemStack st = inv.getItem(j);
                    if (!st.isEmpty() && ItemStack.isSameItemSameComponents(hb, st)) {
                        mc().gameMode.handleInventoryMouseClick(0, j, 0, ClickType.QUICK_MOVE, mc().player);
                        wait = 8;
                        return;
                    }
                }
            }
        }
    }

    static final class InventoryCleaner extends Module {
        private static final Set<String> JUNK = Set.of("dirt", "cobblestone", "gravel", "andesite", "diorite", "granite", "rotten_flesh",
            "poisonous_potato", "spider_eye", "cobbled_deepslate", "netherrack", "tuff", "dripstone_block", "bone", "string");
        private int wait;

        InventoryCleaner() {
            super("Inventory Cleaner", Category.MISC, "Wirft Muell (Erde, Cobble, Faulfleisch ...) aus dem Inventar. VORSICHT: wirft wirklich weg!");
        }

        @Override
        public void onTick() {
            if (mc().screen != null || wait-- > 0) {
                return;
            }
            var inv = mc().player.getInventory();
            for (int j = 9; j < 36; j++) {
                ItemStack st = inv.getItem(j);
                if (!st.isEmpty() && JUNK.contains(BuiltInRegistries.ITEM.getKey(st.getItem()).getPath())) {
                    mc().gameMode.handleInventoryMouseClick(0, j, 1, ClickType.THROW, mc().player);
                    wait = 4;
                    return;
                }
            }
        }
    }

    static final class CoordLogger extends Module {
        CoordLogger() {
            super("Coordinate Logger", Category.MISC, "Speichert Positionen in config/pbil_coords.txt");
            action("Aktuelle Position speichern", () -> {
                String line = java.time.LocalDateTime.now().withNano(0) + "  X " + (int) mc().player.getX() + " Y " + (int) mc().player.getY()
                    + " Z " + (int) mc().player.getZ() + "  " + mc().level.dimension();
                try {
                    Files.writeString(ExtraModules.cfg("pbil_coords.txt"), line + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
                    Util.say("Gespeichert: " + line);
                } catch (java.io.IOException e) {
                    Util.say("Speichern fehlgeschlagen");
                }
            });
        }
    }

    static final class FriendNotify extends Module {
        private final Map<String, Boolean> state = new HashMap<>();
        private int tick;

        FriendNotify() {
            super("Friend Notifications", Category.MISC, "Meldet, wenn ein Freund joint oder den Server verlaesst");
        }

        @Override
        public void onTick() {
            if (tick++ % 40 != 0 || mc().getConnection() == null) {
                return;
            }
            ExtraModules.Friends.load();
            for (String n : ExtraModules.Friends.FRIENDS) {
                boolean on = mc().getConnection().getPlayerInfo(n) != null;
                Boolean old = state.put(n, on);
                if (old != null && old != on) {
                    ExtraModules.Notifications.push("Freund " + n + (on ? " ist online" : " ist offline"), on ? 0xFF3CE05A : 0xFF8E95A3);
                    Util.say("Freund " + n + (on ? " ist online" : " ist offline"));
                }
            }
        }
    }

    /** Minimap: Blick von oben auf die geladene Umgebung (Kartenfarben), Spieler als Punkte. */
    static final class Minimap extends Module {
        private static final int CELL = 3;
        private final Setting radius = num("Radius", 24, 12, 48, 4);
        private int[][] cols;
        private int tick;

        Minimap() {
            super("Minimap", Category.CLIENT, "Karte von oben mit Spielern (im HUD-Editor verschiebbar)");
        }

        private void rebuild() {
            int r = radius.asInt(), n = 2 * r + 1;
            int[][] out = new int[n][n];
            var pl = mc().player.blockPosition();
            var m = new net.minecraft.core.BlockPos.MutableBlockPos();
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    int x = pl.getX() + dx, z = pl.getZ() + dz;
                    m.set(x, 0, z);
                    if (!mc().level.hasChunkAt(m)) {
                        out[dz + r][dx + r] = 0xFF101319;
                        continue;
                    }
                    int y = mc().level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                    m.set(x, y, z);
                    var st = mc().level.getBlockState(m);
                    int rgb = st.getMapColor(mc().level, m).col;
                    if (rgb == 0) {
                        rgb = 0x202632;
                    }
                    double f = Math.max(0.6, Math.min(1.25, 0.9 + (y - pl.getY()) * 0.012));
                    int rr = Math.min(255, (int) (((rgb >> 16) & 255) * f)), gg = Math.min(255, (int) (((rgb >> 8) & 255) * f)), bb = Math.min(255, (int) ((rgb & 255) * f));
                    out[dz + r][dx + r] = 0xFF000000 | (rr << 16) | (gg << 8) | bb;
                }
            }
            cols = out;
        }

        @Override
        public void onTick() {
            if (tick++ % 10 == 0 || cols == null || cols.length != 2 * radius.asInt() + 1) {
                rebuild();
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            if (cols == null) {
                return;
            }
            int r = radius.asInt(), n = 2 * r + 1, size = n * CELL;
            int y0 = Hud.block(size + 2);
            int x0 = 4;
            Hud.maxW = Math.max(Hud.maxW, size + 4);
            g.fill(x0 - 2, y0 - 2, x0 + size + 2, y0 + size + 2, 0xFF0C0F14);
            for (int z = 0; z < n; z++) {
                int run = 0;
                for (int x = 1; x <= n; x++) {
                    if (x == n || cols[z][x] != cols[z][run]) {
                        g.fill(x0 + run * CELL, y0 + z * CELL, x0 + x * CELL, y0 + z * CELL + CELL, cols[z][run]);
                        run = x;
                    }
                }
            }
            var me = mc().player;
            for (Entity e : Util.entities(x -> x instanceof Player && x.isAlive())) {
                double dx = e.getX() - me.getX(), dz = e.getZ() - me.getZ();
                if (Math.abs(dx) <= r && Math.abs(dz) <= r) {
                    int px = x0 + (int) ((dx + r) * CELL), py = y0 + (int) ((dz + r) * CELL);
                    g.fill(px - 1, py - 1, px + 3, py + 3, ExtraModules.Friends.color(e.getName().getString(), 0xFFFF3B3B));
                }
            }
            int cx = x0 + size / 2, cy = y0 + size / 2;
            g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);
            double yaw = Math.toRadians(me.getYRot());
            g.fill(cx - (int) (Math.sin(yaw) * 7) - 1, cy + (int) (Math.cos(yaw) * 7) - 1, cx - (int) (Math.sin(yaw) * 7) + 1, cy + (int) (Math.cos(yaw) * 7) + 1, 0xFFE0A526);
            g.drawString(mc().font, "N", x0 + size / 2 - 2, y0 - 1, 0xFFFFFFFF, true);
        }
    }

    /** Kosmetischer Effekt, wenn ein Spieler in deiner Naehe stirbt. */
    static final class KillEffects extends Module {
        private final Setting effect = num("Effekt", 1, 1, 3, 1).labels("Totem", "Flammen", "Herzen");
        private final Set<Integer> done = new HashSet<>();

        KillEffects() {
            super("Kill Effects", Category.VISUALS, "Partikel-Effekt, wenn ein Spieler stirbt (nur bei dir sichtbar)");
        }

        @Override
        public void onTick() {
            for (Entity e : Util.entities(x -> x instanceof Player)) {
                LivingEntity le = (LivingEntity) e;
                if ((le.getHealth() <= 0 || le.deathTime > 0) && done.add(e.getId())) {
                    var type = switch (effect.asInt()) {
                        case 2 -> net.minecraft.core.particles.ParticleTypes.FLAME;
                        case 3 -> net.minecraft.core.particles.ParticleTypes.HEART;
                        default -> net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING;
                    };
                    for (int i = 0; i < 40; i++) {
                        double vx = (mc().level.random.nextDouble() - 0.5) * 0.6, vy = mc().level.random.nextDouble() * 0.5, vz = (mc().level.random.nextDouble() - 0.5) * 0.6;
                        mc().level.addParticle(type, e.getX(), e.getY() + 1, e.getZ(), vx, vy, vz);
                    }
                }
            }
            if (done.size() > 200) {
                done.clear();
            }
        }
    }

    private MoreModules() {
    }
}
