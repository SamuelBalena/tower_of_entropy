import com.towerofentropy.rpg.PassiveTreeRules;
import com.towerofentropy.rpg.PassiveTreeRules.Node;
import java.awt.image.BufferedImage;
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
import javax.imageio.ImageIO;

/** Headless unit test for the 3 exclusive per-class Passive Skill Trees (rules, planar geometry, zero fallback). */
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

        Path root = Path.of(args.length > 0 ? args[0] : ".");

        // 2. Verify legacy 300-node tree.json is REMOVED from runtime resources and NOT referenced in PassiveTreeData
        check(!Files.exists(root.resolve("src/main/resources/data/towerofentropy/passive_tree/tree.json")),
                "Legacy tree.json must NOT exist in runtime resources");
        String dataSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/PassiveTreeData.java"));
        check(!dataSrc.contains("tree.json"), "PassiveTreeData must NOT reference legacy tree.json");
        String screenSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/client/ui/BuildAttributesScreen.java"));
        check(screenSrc.contains("ClientRpg.rawState()"), "BuildAttributesScreen must read synced ClientRpg.rawState()");
        check(screenSrc.contains("GLFW_KEY_UP") && screenSrc.contains("GLFW_KEY_DOWN"), "Screen supports Ctrl+Up/Down zoom");
        check(screenSrc.contains("Buscar...") && screenSrc.contains("matchesSearch"), "Screen has smart search bar");
        check(screenSrc.contains("float uniformDrawSize ="), "All nodes use unified drawSize");
        check(!screenSrc.contains("Tipo:") && !screenSrc.contains("Custo:") && !screenSrc.contains("Disponíveis:"),
                "Tooltip must not show Tipo/Custo/Disponíveis");

        // 3. Adjacency allocation & connectivity-preserving refund
        Map<String, Node> g = new LinkedHashMap<>();
        g.put("GUE_001", new Node("GUE_001", "Start", "+5 Forca", "guerreiro", "", "", "menor", 1, 0, 0, List.of("GUE_002")));
        g.put("GUE_002", new Node("GUE_002", "Mid", "+10% Dano", "guerreiro", "", "", "menor", 1, 10, 0, List.of("GUE_001", "GUE_003")));
        g.put("GUE_003", new Node("GUE_003", "End", "+20% Resistencia", "guerreiro", "", "", "keystone", 1, 20, 0, List.of("GUE_002")));

        Set<String> alloc = new HashSet<>();
        check(PassiveTreeRules.canAllocate(g, alloc, "GUE_001", "GUE_001", 3), "Can allocate start node");
        check(!PassiveTreeRules.canAllocate(g, alloc, "GUE_001", "GUE_003", 3), "Cannot allocate disconnected node");
        alloc.add("GUE_001");
        alloc.add("GUE_002");
        alloc.add("GUE_003");
        check(!PassiveTreeRules.canRefund(g, alloc, "GUE_001", "GUE_002"), "Cannot refund bridge node");
        check(PassiveTreeRules.canRefund(g, alloc, "GUE_001", "GUE_003"), "Can refund leaf node");

        // 4. Smart search precision
        Node poisonNode = new Node("N1", "Lâmina Tóxica", "+12% Dano de Veneno", "arqueiro", "", "", "notavel", 1, 0, 0, List.of());
        Node pureDodge = new Node("N3", "Rastro do Peregrino_Caçador Venenoso", "+4 Esquiva", "arqueiro", "Caçador Venenoso", "", "menor", 1, 0, 0, List.of());
        check(PassiveTreeRules.matchesSearch(poisonNode, "veneno"), "Search matches veneno");
        check(PassiveTreeRules.matchesSearch(poisonNode, "POISON"), "Search matches synonym POISON");
        check(!PassiveTreeRules.matchesSearch(pureDodge, "veneno"), "Pure dodge node must NOT match veneno");

        // 5. PNG icon centering check (<= 1.0px of 7.5)
        for (String f : new String[]{ "icon_skull.png", "icon_book.png", "icon_bow.png", "icon_sword.png",
                "icon_shield.png", "icon_heart.png", "icon_boot.png", "icon_star.png" }) {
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
            check(Math.abs((minX + maxX) / 2.0 - 7.5) <= 1.0 && Math.abs((minY + maxY) / 2.0 - 7.5) <= 1.0, f + " centered");
        }

        // 6. Validate all 3 exclusive per-class trees: 60 unique nodes, zero '_', minDist >= 64.0
        for (String cls : new String[]{ "warrior", "archer", "mage" }) {
            String cj = Files.readString(root.resolve("src/main/resources/data/towerofentropy/passive_tree/tree_" + cls + ".json"));
            Matcher cid = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(cj);
            Set<String> cids = new HashSet<>();
            while (cid.find()) cids.add(cid.group(1));
            check(cids.size() == 60, "tree_" + cls + ".json must have 60 pure nodes (found " + cids.size() + ")");

            Matcher nomeM = Pattern.compile("\"nome\"\\s*:\\s*\"([^\"]+)\"").matcher(cj);
            while (nomeM.find()) check(!nomeM.group(1).contains("_"), cls + " nome has no '_'");

            Matcher posM = Pattern.compile("\"x\"\\s*:\\s*([\\d.-]+)\\s*,\\s*\"y\"\\s*:\\s*([\\d.-]+)").matcher(cj);
            List<double[]> coords = new ArrayList<>();
            while (posM.find()) coords.add(new double[]{ Double.parseDouble(posM.group(1)), Double.parseDouble(posM.group(2)) });
            check(coords.size() == 60, cls + " parsed 60 coords");
            double minDist = Double.MAX_VALUE;
            for (int i = 0; i < coords.size(); i++) {
                for (int j = i + 1; j < coords.size(); j++) {
                    double d = Math.hypot(coords.get(j)[0] - coords.get(i)[0], coords.get(j)[1] - coords.get(i)[1]);
                    if (d < minDist) minDist = d;
                }
            }
            check(minDist >= 64.0, cls + " minDist >= 64.0 (actual=" + String.format("%.2f", minDist) + ")");
        }

        System.out.println("PASS: " + checks + " PassiveTreeRules checks (3 pure 60-node class trees, zero fallback)");
    }
}
