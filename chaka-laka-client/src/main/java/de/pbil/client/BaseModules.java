package de.pbil.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.chunk.LevelChunk;

/** Base-Suche: zaehlt Block-Entities (Kisten, Spawner, Ofen ...) pro geladenem Chunk. */
final class BaseModules {
    static void register(List<Module> list) {
        list.add(new ChunkScanner());
        list.add(new SusChunkFinder());
        list.add(new ChunkDiagnose());
    }

    abstract static class ChunkList extends Module {
        private final Setting chunks = num("Chunk-Radius", 8, 2, 32, 1);
        final Setting min;
        private final Setting world = bool("Saeule in der Welt", true);
        private List<String> lines = new ArrayList<>();
        private List<int[]> cols = new ArrayList<>();
        private int ticks;
        private String status = "";

        ChunkList(String name, String desc, double defaultMin) {
            super(name, Category.BASE, desc);
            this.min = num("Mindestens", defaultMin, 1, 200, 1);
        }

        abstract int count(LevelChunk chunk);

        /** Wird vor jedem Suchlauf aufgerufen. */
        void beginScan() {
        }

        @Override
        public void onTick() {
            if (ticks++ % 20 != 0) {
                return;
            }
            record Hit(int cx, int cz, int n) {
            }
            List<Hit> hits = new ArrayList<>();
            beginScan();
            int cx0 = mc.player.getBlockX() >> 4;
            int cz0 = mc.player.getBlockZ() >> 4;
            // Nur Chunks, die der Server wirklich geschickt hat, koennen gescannt werden:
            // der Radius wird deshalb auf die aktuelle Sichtweite begrenzt.
            int r = Math.min(chunks.asInt(), Math.max(2, mc.options.getEffectiveRenderDistance()));
            int loaded = 0;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    LevelChunk ch = mc.level.getChunkSource().getChunkNow(cx0 + dx, cz0 + dz);
                    if (ch == null) {
                        continue;
                    }
                    loaded++;
                    int n = count(ch);
                    if (n >= min.get()) {
                        hits.add(new Hit(cx0 + dx, cz0 + dz, n));
                    }
                }
            }
            status = loaded + " Chunks geladen (Radius " + r + "), " + hits.size() + " Treffer";
            hits.sort(Comparator.comparingInt((Hit h) -> -h.n()));
            List<String> out = new ArrayList<>();
            for (int i = 0; i < Math.min(8, hits.size()); i++) {
                Hit h = hits.get(i);
                out.add(String.format(java.util.Locale.ROOT, "Chunk %d %d  (X %d Z %d)  %d Bloecke", h.cx(), h.cz(), h.cx() * 16 + 8, h.cz() * 16 + 8, h.n()));
            }
            lines = out;
            cols = new ArrayList<>();
            for (int i = 0; i < Math.min(8, hits.size()); i++) {
                cols.add(new int[] {hits.get(i).cx(), hits.get(i).cz(), hits.get(i).n()});
            }
        }

        @Override
        public void onDisable() {
            lines = new ArrayList<>();
            cols = new ArrayList<>();
            status = "";
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            if (lines.isEmpty()) {
                if (!status.isEmpty()) {
                    g.drawString(mc.font, name + ": " + status, 4, mc.getWindow().getGuiScaledHeight() / 2 + 60, ClickGui.ACCENT, true);
                }
                return;
            }
            Proj pr = world.on() ? Draw.proj(pt) : null;
            if (pr != null) {
                int minY = mc.level.dimensionType().minY();
                int maxY = minY + mc.level.dimensionType().height();
                for (int[] c : cols) {
                    int col = c[2] >= min.get() * 3 ? 0xFFFF3B3B : c[2] >= min.get() * 2 ? 0xFFFF9F43 : 0xFFFFE04B;
                    Draw.column(g, pr, c[0] * 16, c[1] * 16, c[0] * 16 + 16, c[1] * 16 + 16, minY, maxY, col);
                    double[] p = pr.project(c[0] * 16 + 8, mc.player.getEyeY(), c[1] * 16 + 8);
                    if (p != null) {
                        Draw.centered(g, c[2] + " Bloecke", p[0], p[1], col);
                    }
                }
            }
            int y = mc.getWindow().getGuiScaledHeight() / 2 + 60;
            g.drawString(mc.font, name + "  (" + status + ")", 4, y, ClickGui.ACCENT, true);
            for (String s : lines) {
                y += 10;
                g.drawString(mc.font, s, 4, y, 0xFFFFFFFF, true);
            }
        }
    }

    /** Einmal-Bericht im Chat: was der Server an Chunk-Daten wirklich schickt (hilft zu verstehen, warum ein Finder nichts sieht). */
    static final class ChunkDiagnose extends Module {
        ChunkDiagnose() {
            super("Chunk Diagnose", Category.BASE, "Einmal einschalten: schreibt in den Chat, welche Chunk-Daten der Server schickt (Block-Entities, Kisten, Basis-Bloecke)");
        }

        @Override
        public void onEnable() {
            enabled = false;
            if (mc.player == null || mc.level == null) {
                return;
            }
            int r = Math.max(2, mc.options.getEffectiveRenderDistance());
            int cx0 = mc.player.getBlockX() >> 4;
            int cz0 = mc.player.getBlockZ() >> 4;
            int chunks = 0;
            int withBe = 0;
            int be = 0;
            int storageBe = 0;
            int baseBlocks = 0;
            int chunksWithBase = 0;
            java.util.Map<String, Integer> types = new java.util.TreeMap<>();
            SusChunkFinder susCounter = new SusChunkFinder();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    LevelChunk ch = mc.level.getChunkSource().getChunkNow(cx0 + dx, cz0 + dz);
                    if (ch == null) {
                        continue;
                    }
                    chunks++;
                    int n = ch.getBlockEntities().size();
                    be += n;
                    if (n > 0) {
                        withBe++;
                    }
                    for (var e : ch.getBlockEntities().values()) {
                        types.merge(e.getBlockState().getBlock().getName().getString(), 1, Integer::sum);
                        if (RenderModules.isStorage(e.getBlockState())) {
                            storageBe++;
                        }
                    }
                    susCounter.beginScan();
                    int b = susCounter.count(ch);
                    baseBlocks += b;
                    if (b > 0) {
                        chunksWithBase++;
                    }
                }
            }
            Util.say("Diagnose (Sichtweite " + r + "): " + chunks + " Chunks geladen, " + withBe + " davon mit Block-Entities");
            Util.say("Block-Entities gesamt " + be + ", davon Lager " + storageBe + "; Basis-Bloecke " + baseBlocks + " in " + chunksWithBase + " Chunks");
            StringBuilder sb = new StringBuilder();
            int shown = 0;
            for (var e : types.entrySet()) {
                if (shown++ < 8) {
                    sb.append(e.getKey()).append(' ').append(e.getValue()).append(", ");
                }
            }
            Util.say("Typen: " + (sb.length() == 0 ? "keine" : sb.substring(0, sb.length() - 2)));
        }
    }

    static final class ChunkScanner extends ChunkList {
        ChunkScanner() {
            super("Chunk Scanner", "Chunks mit vielen Block-Entities: Liste + Saeule bis Bedrock", 4);
        }

        @Override
        int count(LevelChunk chunk) {
            return chunk.getBlockEntities().size();
        }
    }

    static final class SusChunkFinder extends ChunkList {
        SusChunkFinder() {
            super("Sus Chunk Finder", "Chunks mit Basis-Bloecken (Kisten, Fasser, Ofen ...) und gebauten Oberflaechen (Holz, Ziegel, Glas ...): Saeule bis Bedrock + Liste", 2);
        }

        /** Vom Spieler gebaute Bloecke, die in der Natur nicht vorkommen. */
        static boolean baseBlock(net.minecraft.world.level.block.state.BlockState st) {
            return RenderModules.isStorage(st)
                || st.getBlock() instanceof net.minecraft.world.level.block.BedBlock
                || st.is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE)
                || st.is(net.minecraft.world.level.block.Blocks.ANVIL)
                || st.is(net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE)
                || st.is(net.minecraft.world.level.block.Blocks.BEACON)
                || st.is(net.minecraft.world.level.block.Blocks.SPAWNER);
        }

        private final java.util.Map<Long, int[]> cache = new java.util.HashMap<>();
        private int budget;
        private int now;

        @Override
        void beginScan() {
            budget = 24; // pro Lauf nur wenige Chunks neu zaehlen, damit es nicht ruckelt
            now++;
            if (cache.size() > 6000) {
                cache.clear();
            }
        }

        @Override
        public void onDisable() {
            super.onDisable();
            cache.clear();
        }

        /** Vom Menschen gebaute Oberflaechen-Bloecke (Holz, Ziegel, Glas, Beton ...) - sichtbar, auch wenn der Server Untergrund verbirgt. */
        static boolean manMade(net.minecraft.world.level.block.state.BlockState st) {
            if (st.isAir()) {
                return false;
            }
            String p = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
            return p.contains("planks") || p.contains("brick") || p.contains("glass") || p.contains("concrete") || p.contains("terracotta")
                || p.contains("wool") || p.contains("polished") || p.contains("_fence") || p.contains("_door") || p.contains("_stairs")
                || p.contains("_slab") || p.contains("torch") || p.contains("lantern") || p.contains("obsidian") || p.contains("copper");
        }

        @Override
        int count(LevelChunk chunk) {
            Long key = chunk.getPos().toLong();
            int[] c = cache.get(key);
            if (c != null && (now - c[1] < 30 || budget <= 0)) {
                return c[0];
            }
            if (budget <= 0) {
                return 0;
            }
            budget--;
            // 1) Block-Entities (falls der Server sie mitschickt)
            int n = 0;
            for (var be : chunk.getBlockEntities().values()) {
                if (baseBlock(be.getBlockState())) {
                    n++;
                }
            }
            // 2) Echte Bloecke der Chunk-Abschnitte: Lager/Basis-Bloecke und gebaute Oberflaechen-Bloecke
            int blocks = 0;
            int built = 0;
            for (var sec : chunk.getSections()) {
                if (sec == null || sec.hasOnlyAir()) {
                    continue;
                }
                boolean hasBase = sec.maybeHas(SusChunkFinder::baseBlock);
                boolean hasBuilt = sec.maybeHas(SusChunkFinder::manMade);
                if (!hasBase && !hasBuilt) {
                    continue;
                }
                for (int x = 0; x < 16; x++) {
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            var st = sec.getBlockState(x, y, z);
                            if (hasBase && baseBlock(st)) {
                                blocks++;
                            } else if (hasBuilt && manMade(st)) {
                                built++;
                            }
                        }
                    }
                }
            }
            // gebaute Bloecke zaehlen schwaecher (Doerfer/Festungen haben auch welche)
            int score = Math.max(n, blocks) + built / 24;
            cache.put(key, new int[] {score, now});
            return score;
        }
    }

    private BaseModules() {
    }
}
