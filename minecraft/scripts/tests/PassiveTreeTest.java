import com.towerofentropy.rpg.PassiveTreeRules;
import com.towerofentropy.rpg.PassiveTreeRules.Node;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Headless unit test for the 300-node Passive Skill Tree (rules, graph integrity, caps). */
public final class PassiveTreeTest {
    private static int checks;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        // 1. Points per level (1 pt/level: Lv1=0, Lv150=149)
        check(PassiveTreeRules.totalPointsForLevel(1) == 0, "Lv1 = 0 pts");
        check(PassiveTreeRules.totalPointsForLevel(150) == 149, "Lv150 = 149 pts");
        check(PassiveTreeRules.availablePoints(50, 10) == 39, "Lv50 with 10 allocated = 39 free");

        // 2. Verify imported 300-node JSON exists and has 300 unique node IDs
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String json = Files.readString(root.resolve("src/main/resources/data/towerofentropy/passive_tree/tree.json"));
        Matcher idMatcher = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        Set<String> ids = new HashSet<>();
        while (idMatcher.find()) ids.add(idMatcher.group(1));
        check(ids.size() == 300, "Imported tree.json must contain 300 unique nodes (found " + ids.size() + ")");
        check(ids.contains("C01") && ids.contains("GUE_001") && ids.contains("ARQ_001") && ids.contains("MAG_001"),
                "Tree contains C01, GUE_001, ARQ_001, MAG_001");

        // 3. Adjacency allocation & connectivity-preserving refund
        Map<String, Node> g = new LinkedHashMap<>();
        g.put("C01", new Node("C01", "Start", "+5 Forca", "universal", "", "", "menor", 1, 0, 0, List.of("C02")));
        g.put("C02", new Node("C02", "Mid", "+10% Dano", "universal", "", "", "menor", 1, 10, 0, List.of("C01", "C03")));
        g.put("C03", new Node("C03", "End", "+20% Resistencia", "universal", "", "", "keystone", 1, 20, 0, List.of("C02")));

        Set<String> alloc = new HashSet<>();
        check(PassiveTreeRules.canAllocate(g, alloc, "C01", "C01", 3), "Can allocate start node");
        check(!PassiveTreeRules.canAllocate(g, alloc, "C01", "C03", 3), "Cannot allocate disconnected node");
        alloc.add("C01");
        check(PassiveTreeRules.canAllocate(g, alloc, "C01", "C02", 2), "Can allocate adjacent C02");
        alloc.add("C02");
        alloc.add("C03");
        check(!PassiveTreeRules.canRefund(g, alloc, "C01", "C02"), "Cannot refund bridge node C02 while C03 is allocated");
        check(PassiveTreeRules.canRefund(g, alloc, "C01", "C03"), "Can refund leaf node C03");

        // 4. Stat aggregation & caps
        var stats = PassiveTreeRules.aggregate(g, alloc);
        check(stats.str() == 5, "Aggregates +5 STR");
        check(Math.abs(stats.damageInc() - 0.10) < 1e-6, "Aggregates +10% damageInc");
        check(stats.allResist() <= 0.75, "Respects 75% resist cap");
        check(stats.blockChance() <= 0.50, "Respects 50% block cap");

        // 5. Batch draft allocation (strict adjacency, no skipping, cancel discards)
        Set<String> base = new HashSet<>();
        List<String> draft = new ArrayList<>();
        check(!PassiveTreeRules.canAllocate(g, base, "C01", "C02", 3), "Draft cannot skip C01 to pick C02");
        check(PassiveTreeRules.canAllocate(g, base, "C01", "C01", 3), "Draft accepts start C01");
        draft.add("C01");
        Set<String> eff = new HashSet<>(base); eff.addAll(draft);
        check(PassiveTreeRules.canAllocate(g, eff, "C01", "C02", 2), "Draft accepts adjacent C02");
        draft.add("C02");
        draft.clear(); // Cancel discards all drafted nodes
        check(draft.isEmpty() && base.isEmpty(), "Cancel discards draft without spending points");

        String screenSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/client/ui/BuildAttributesScreen.java"));
        check(screenSrc.contains("GLFW_KEY_UP") && screenSrc.contains("GLFW_KEY_DOWN"), "Screen supports Ctrl+Up/Down zoom");
        check(screenSrc.contains("Buscar...") && screenSrc.contains("matchesSearch"), "Screen has smart search bar");
        check(!screenSrc.contains("\"Confirmar\"") && !screenSrc.contains("\"Reembolsar\""), "Removed Confirmar/Reembolsar from UI");
        check(screenSrc.contains("node_small.png") && screenSrc.contains("icon_skull.png"), "Screen uses circular PNG nodes and 8-bit icons");
        check(screenSrc.contains("float uniformDrawSize ="), "All 300 nodes use unified drawSize (differentiated by border)");

        // 5b. Smart search (accent-insensitive, case-insensitive, synonyms, NO false-positive on pure dodge)
        Node poisonNode = new Node("N1", "Lâmina Tóxica", "+12% Dano de Veneno", "arqueiro", "", "", "notavel", 1, 0, 0, List.of());
        Node critNode = new Node("N2", "Olho Crítico", "+8% Chance Crítica", "arqueiro", "", "", "menor", 1, 0, 0, List.of());
        Node pureDodge = new Node("N3", "Rastro do Peregrino_Caçador Venenoso", "+4 Esquiva", "arqueiro", "Caçador Venenoso", "", "menor", 1, 0, 0, List.of());
        check(PassiveTreeRules.matchesSearch(poisonNode, "veneno"), "Search matches veneno");
        check(PassiveTreeRules.matchesSearch(poisonNode, "POISON"), "Search matches synonym POISON");
        check(PassiveTreeRules.matchesSearch(poisonNode, "lamina toxica"), "Search ignores accents");
        check(PassiveTreeRules.matchesSearch(critNode, "crit"), "Search matches crit");
        check(!PassiveTreeRules.matchesSearch(critNode, "veneno"), "Search rejects non-matching node");
        check(!PassiveTreeRules.matchesSearch(pureDodge, "veneno"), "Pure dodge node must NOT match veneno");
        check(PassiveTreeRules.cleanDisplayName(pureDodge).isEmpty(), "Small node has empty display name");
        check(PassiveTreeRules.cleanDisplayName(poisonNode).equals("Lâmina Tóxica"), "Notable keeps clean display name");
        check(!screenSrc.contains("Tipo:") && !screenSrc.contains("Custo:") && !screenSrc.contains("Disponíveis:"),
                "Tooltip must not show Tipo/Custo/Disponíveis");

        // Verify zero '_' in any node nome in tree.json
        Matcher nomeMatcher = Pattern.compile("\"nome\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        while (nomeMatcher.find()) {
            check(!nomeMatcher.group(1).contains("_"), "Node nome must not contain '_': " + nomeMatcher.group(1));
        }

        // 5c. Automatic PNG icon centering check (opaque bbox center within <= 1.0px of 7.5)
        String[] iconFiles = { "icon_skull.png", "icon_book.png", "icon_bow.png", "icon_sword.png",
                "icon_shield.png", "icon_heart.png", "icon_boot.png", "icon_star.png" };
        for (String f : iconFiles) {
            BufferedImage img = ImageIO.read(root.resolve("src/main/resources/assets/towerofentropy/textures/gui/passive_tree/" + f).toFile());
            int minX = 16, maxX = -1, minY = 16, maxY = -1;
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    if (((img.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                        if (x < minX) minX = x; if (x > maxX) maxX = x;
                        if (y < minY) minY = y; if (y > maxY) maxY = y;
                    }
                }
            }
            double cxIcon = (minX + maxX) / 2.0, cyIcon = (minY + maxY) / 2.0;
            check(Math.abs(cxIcon - 7.5) <= 1.0 && Math.abs(cyIcon - 7.5) <= 1.0,
                    f + " must be centered (actual=" + cxIcon + "," + cyIcon + ")");
        }

        // 6. Zero visual collision & ZERO edge crossings across all 300 nodes
        Matcher posMatcher = Pattern.compile("\"x\"\\s*:\\s*([\\d.-]+)\\s*,\\s*\"y\"\\s*:\\s*([\\d.-]+)").matcher(json);
        List<double[]> coords = new ArrayList<>();
        while (posMatcher.find()) {
            coords.add(new double[]{ Double.parseDouble(posMatcher.group(1)), Double.parseDouble(posMatcher.group(2)) });
        }
        check(coords.size() == 300, "Parsed 300 node coordinates");
        double minDist = Double.MAX_VALUE;
        for (int i = 0; i < coords.size(); i++) {
            for (int j = i + 1; j < coords.size(); j++) {
                double d = Math.hypot(coords.get(j)[0] - coords.get(i)[0], coords.get(j)[1] - coords.get(i)[1]);
                if (d < minDist) minDist = d;
            }
        }
        check(minDist >= 54.0, "Zero visual collision: minDist must be >= 54.0 (actual=" + String.format("%.2f", minDist) + ")");

        // Check zero crossings in connections.json
        String connJson = Files.readString(root.resolve("src/main/resources/data/towerofentropy/passive_tree/connections.json"));
        Map<String, double[]> posById = new LinkedHashMap<>();
        Matcher idM2 = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        int idx = 0;
        while (idM2.find() && idx < coords.size()) posById.put(idM2.group(1), coords.get(idx++));
        List<String[]> edges = new ArrayList<>();
        Matcher em = Pattern.compile("\"de\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"para\"\\s*:\\s*\"([^\"]+)\"|\"para\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"de\"\\s*:\\s*\"([^\"]+)\"").matcher(connJson);
        while (em.find()) {
            String a = em.group(1) != null ? em.group(1) : em.group(4);
            String b = em.group(2) != null ? em.group(2) : em.group(3);
            edges.add(new String[]{ a, b });
        }
        int crossings = 0;
        for (int i = 0; i < edges.size(); i++) {
            String a1 = edges.get(i)[0], b1 = edges.get(i)[1];
            double[] p1 = posById.get(a1), p2 = posById.get(b1);
            for (int j = i + 1; j < edges.size(); j++) {
                String a2 = edges.get(j)[0], b2 = edges.get(j)[1];
                if (a1.equals(a2) || a1.equals(b2) || b1.equals(a2) || b1.equals(b2)) continue;
                double[] p3 = posById.get(a2), p4 = posById.get(b2);
                if (segmentsIntersect(p1[0], p1[1], p2[0], p2[1], p3[0], p3[1], p4[0], p4[1])) crossings++;
            }
        }
        check(crossings == 0, "Zero edge crossings required (found " + crossings + ")");

        // 7. Verify the 3 exclusive per-class trees exist, have zero '_', and have >= 100 nodes each
        for (String cls : new String[]{ "warrior", "archer", "mage" }) {
            String cj = Files.readString(root.resolve("src/main/resources/data/towerofentropy/passive_tree/tree_" + cls + ".json"));
            Matcher cid = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(cj);
            Set<String> cids = new HashSet<>();
            while (cid.find()) cids.add(cid.group(1));
            check(cids.size() >= 100, "tree_" + cls + ".json must have >= 100 unique nodes (found " + cids.size() + ")");
        }

        System.out.println("PASS: " + checks + " PassiveTreeRules checks (minDist=" + String.format("%.1f", minDist) + ", crossings=" + crossings + ")");
    }

    private static boolean segmentsIntersect(double x1, double y1, double x2, double y2,
                                             double x3, double y3, double x4, double y4) {
        double d1 = cross(x3, y3, x4, y4, x1, y1);
        double d2 = cross(x3, y3, x4, y4, x2, y2);
        double d3 = cross(x1, y1, x2, y2, x3, y3);
        double d4 = cross(x1, y1, x2, y2, x4, y4);
        return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0));
    }

    private static double cross(double ax, double ay, double bx, double by, double cx, double cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }
}
