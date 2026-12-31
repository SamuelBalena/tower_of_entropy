package com.towerofentropy.rpg;

import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure, headless-testable Passive Skill Tree graph engine and stat aggregator.
 * Replaces the 8 legacy distributed attributes (Vigor..Recovery) with 1 point per RPG level (max 149 at Lv 150).
 */
public final class PassiveTreeRules {
    private PassiveTreeRules() {}

    public static final int MAX_LEVEL = 150;
    public static final int POINTS_PER_LEVEL = 1;
    private static final Pattern NUM_PATTERN = Pattern.compile("([+-]?\\d+(?:[.,]\\d+)?)\\s*(%)?");

    public record Node(
            String id,
            String name,
            String effectText,
            String region,
            String group,
            String focus,
            String type,
            int cost,
            double x,
            double y,
            List<String> connections
    ) {}

    public record TreeStats(
            int str,
            int dex,
            int intel,
            double hpPct,
            double armorPct,
            double evasionPct,
            double shieldPct,
            double damageInc,
            double damageMore,
            double critChance,
            double critDamage,
            double attackSpeed,
            double moveSpeed,
            double allResist,
            double blockChance,
            double capacityFlat,
            double recoveryPct
    ) {
        public static final TreeStats EMPTY = new TreeStats(0, 0, 0, 0, 0, 0, 0, 0, 1.0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    /** 1 point per RPG level: Lv 1 = 0, Lv 150 = 149. */
    public static int totalPointsForLevel(int level) {
        int clamped = Math.max(1, Math.min(MAX_LEVEL, level));
        return (clamped - 1) * POINTS_PER_LEVEL;
    }

    public static int availablePoints(int level, int allocatedCount) {
        return Math.max(0, totalPointsForLevel(level) - Math.max(0, allocatedCount));
    }

    /** Starting node ID for a class role (falls back cleanly to C01 if missing). */
    public static String startNodeId(String roleKey, Map<String, Node> graph) {
        String preferred = switch (roleKey == null ? "" : roleKey.toLowerCase(Locale.ROOT)) {
            case "warrior" -> "GUE_001";
            case "archer" -> "ARQ_001";
            case "mage" -> "MAG_001";
            default -> "C01";
        };
        if (graph.containsKey(preferred)) return preferred;
        return graph.containsKey("C01") ? "C01" : graph.keySet().stream().findFirst().orElse("");
    }

    /** Authoritative allocation check: must be start node or adjacent to an already-allocated node, with points. */
    public static boolean canAllocate(Map<String, Node> graph, Set<String> allocated,
                                      String startNodeId, String targetId, int freePoints) {
        Node node = graph.get(targetId);
        if (node == null || allocated.contains(targetId)) return false;
        if (freePoints < Math.max(1, node.cost())) return false;
        if (allocated.isEmpty()) {
            return targetId.equals(startNodeId) || targetId.equals("C01");
        }
        if (targetId.equals(startNodeId) || targetId.equals("C01")) return true;
        for (String neighbor : node.connections()) {
            if (allocated.contains(neighbor)) return true;
        }
        return false;
    }

    /** Authoritative refund check: removing targetId must not disconnect remaining allocated nodes from startNodeId. */
    public static boolean canRefund(Map<String, Node> graph, Set<String> allocated,
                                    String startNodeId, String targetId) {
        if (!allocated.contains(targetId)) return false;
        if (allocated.size() == 1) return true;
        Set<String> remaining = new HashSet<>(allocated);
        remaining.remove(targetId);

        String root = remaining.contains(startNodeId) ? startNodeId
                : (remaining.contains("C01") ? "C01" : remaining.iterator().next());
        Set<String> visited = new HashSet<>();
        Queue<String> queue = new ArrayDeque<>();
        visited.add(root);
        queue.add(root);
        while (!queue.isEmpty()) {
            Node cur = graph.get(queue.poll());
            if (cur == null) continue;
            for (String next : cur.connections()) {
                if (remaining.contains(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited.size() == remaining.size();
    }

    /** Aggregates all allocated passive nodes into Flat -> Increased -> More -> Crit buckets with safe caps. */
    public static TreeStats aggregate(Map<String, Node> graph, Set<String> allocated) {
        int str = 0, dex = 0, intel = 0;
        double hpPct = 0, armorPct = 0, evasionPct = 0, shieldPct = 0;
        double damageInc = 0, damageMore = 1.0, critChance = 0, critDamage = 0;
        double attackSpeed = 0, moveSpeed = 0, allResist = 0, blockChance = 0;
        double capacityFlat = 0, recoveryPct = 0;

        for (String id : allocated) {
            Node node = graph.get(id);
            if (node == null || node.effectText() == null) continue;
            String text = node.effectText().toLowerCase(Locale.ROOT);
            boolean isKeystone = "keystone".equalsIgnoreCase(node.type()) || "chave".equalsIgnoreCase(node.type());
            Matcher m = NUM_PATTERN.matcher(text);
            double val = 0;
            boolean pct = false;
            if (m.find()) {
                val = Double.parseDouble(m.group(1).replace(',', '.'));
                pct = "%".equals(m.group(2));
            }
            if (val <= 0) val = isKeystone ? 15.0 : 5.0;

            if (text.contains("forca") || text.contains("força") || text.contains("str")) {
                str += (int) Math.round(val);
            } else if (text.contains("destreza") || text.contains("dex")) {
                dex += (int) Math.round(val);
            } else if (text.contains("intelig") || text.contains("int")) {
                intel += (int) Math.round(val);
            } else if (text.contains("vida") || text.contains("hp")) {
                hpPct += pct ? val / 100.0 : val / 500.0;
            } else if (text.contains("armadura") || text.contains("armor")) {
                armorPct += pct ? val / 100.0 : val / 200.0;
            } else if (text.contains("evas") || text.contains("esquiva")) {
                evasionPct += pct ? val / 100.0 : val / 200.0;
            } else if (text.contains("escudo") || text.contains("shield")) {
                shieldPct += pct ? val / 100.0 : val / 200.0;
            } else if (text.contains("bloqueio") || text.contains("block")) {
                blockChance += pct ? val / 100.0 : val / 100.0;
            } else if (text.contains("resist")) {
                allResist += pct ? val / 100.0 : val / 100.0;
            } else if (text.contains("dano crit") || text.contains("dano crít") || text.contains("feroc")) {
                critDamage += pct ? val / 100.0 : val / 100.0;
            } else if (text.contains("crit") || text.contains("crít") || text.contains("precis")) {
                critChance += pct ? val / 100.0 : val / 100.0;
            } else if (text.contains("velocidade de ataque") || text.contains("conjur") || text.contains("cadenc")) {
                attackSpeed += pct ? val / 100.0 : val / 100.0;
            } else if (text.contains("movimento") || text.contains("agil")) {
                moveSpeed += pct ? val / 100.0 : val / 100.0;
            } else if (text.contains("mana") || text.contains("recurso") || text.contains("capac")) {
                capacityFlat += val;
            } else if (text.contains("recup") || text.contains("regen")) {
                recoveryPct += pct ? val / 100.0 : val / 100.0;
            } else if (text.contains("dano") || text.contains("poder") || text.contains("ataque")) {
                if (isKeystone) {
                    damageMore *= (1.0 + Math.min(0.25, val / 100.0));
                } else {
                    damageInc += pct ? val / 100.0 : val / 100.0;
                }
            }
        }

        return new TreeStats(
                str, dex, intel,
                Math.min(2.50, hpPct),
                Math.min(2.00, armorPct),
                Math.min(2.00, evasionPct),
                Math.min(2.00, shieldPct),
                Math.min(3.50, damageInc),
                Math.min(2.20, damageMore),
                Math.min(0.30, critChance),
                Math.min(1.50, critDamage),
                Math.min(0.30, attackSpeed),
                Math.min(0.20, moveSpeed),
                Math.min(ArpgScale.RESIST_CAP, allResist),
                Math.min(GearRules.MAX_BLOCK_CHANCE, blockChance),
                Math.min(120.0, capacityFlat),
                Math.min(1.50, recoveryPct)
        );
    }

    private static final String[][] SYNONYM_GROUPS = {
            { "veneno", "poison", "envenen", "toxic", "peconh" },
            { "vida", "hp", "health", "regen", "vital" },
            { "crit", "critic", "feroc", "precis" },
            { "for", "forca", "str", "fisic", "melee", "espada", "machado", "guerreiro" },
            { "des", "destreza", "dex", "arco", "projetil", "flecha", "arqueiro" },
            { "int", "intelig", "mag", "arcano", "mana", "element", "mago", "feiticeiro" },
            { "vel", "veloc", "ataque", "conjur", "movim", "evas", "agil" },
            { "def", "armadura", "armor", "escudo", "shield", "bloqueio", "block", "resist" },
            { "pequeno", "menor", "small" },
            { "notavel", "notable" },
            { "keystone", "chave" }
    };

    public static String normalizeSearch(String s) {
        if (s == null || s.isEmpty()) return "";
        String nfd = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(nfd.length());
        for (int i = 0; i < nfd.length(); i++) {
            char c = nfd.charAt(i);
            if (Character.getType(c) != Character.NON_SPACING_MARK) {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString().trim();
    }

    /** True for notable/keystone nodes that keep a visible clean name; false for small/normal stat nodes. */
    public static boolean isImportantNode(Node node) {
        if (node == null || node.type() == null) return false;
        String t = normalizeSearch(node.type());
        return t.contains("notav") || t.contains("notab") || t.contains("keystone") || t.contains("chave");
    }

    /** Returns clean display name for important nodes (stripping any _Subcluster suffix), or "" for small nodes. */
    public static String cleanDisplayName(Node node) {
        if (!isImportantNode(node) || node.name() == null) return "";
        String n = node.name();
        int u = n.indexOf('_');
        return (u >= 0 ? n.substring(0, u) : n).trim();
    }

    /** Accent-insensitive, case-insensitive smart search across ONLY real effects and clean important names (+ synonyms). */
    public static boolean matchesSearch(Node node, String rawQuery) {
        String q = normalizeSearch(rawQuery);
        if (q.isEmpty()) return false;
        String haystack = normalizeSearch(
                cleanDisplayName(node) + " " + (node.effectText() == null ? "" : node.effectText())
        );
        for (String token : q.split("\\s+")) {
            if (token.isEmpty()) continue;
            if (haystack.contains(token)) continue;
            boolean synMatch = false;
            for (String[] group : SYNONYM_GROUPS) {
                boolean tokenInGroup = false;
                for (String w : group) {
                    if (token.contains(w) || w.contains(token)) { tokenInGroup = true; break; }
                }
                if (tokenInGroup) {
                    for (String w : group) {
                        if (haystack.contains(w)) { synMatch = true; break; }
                    }
                }
                if (synMatch) break;
            }
            if (!synMatch) return false;
        }
        return true;
    }
}
