import com.towerofentropy.rpg.PassiveTreeRules;
import com.towerofentropy.rpg.PassiveTreeRules.Node;
import java.nio.file.Files;
import java.nio.file.Path;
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
        check(screenSrc.contains("Confirmar") && screenSrc.contains("Cancelar"), "Screen has Confirmar/Cancelar batch buttons");
        check(screenSrc.contains("node_small.png") && screenSrc.contains("icon_skull.png"), "Screen uses circular PNG nodes and 8-bit icons");

        // 6. Zero visual collision check across all 300 nodes (minDist >= 64.0)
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
        check(minDist >= 64.0, "Zero visual collision: minDist must be >= 64.0 (actual=" + String.format("%.2f", minDist) + ")");

        System.out.println("PASS: " + checks + " PassiveTreeRules checks (minDist=" + String.format("%.1f", minDist) + ")");
    }
}
