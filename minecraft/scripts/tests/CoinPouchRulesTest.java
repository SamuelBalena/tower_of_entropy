import com.towerofentropy.inventory.CoinPouchRules;

public final class CoinPouchRulesTest {
    private static int checks;
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        // 1. Empty pouch upgrades through all tiers (0->1->2->3->4: 18->27->36->45->54)
        String[] empty = new String[CoinPouchRules.slotsForTier(0)];
        for (int i = 0; i < empty.length; i++) empty[i] = "";
        for (int t = 0; t < CoinPouchRules.MAX_TIER; t++) {
            empty = CoinPouchRules.upgradeContents(empty, t, "");
            check(empty != null && empty.length == CoinPouchRules.slotsForTier(t + 1),
                    "Empty pouch upgrade T" + t + "->T" + (t + 1) + " size=" + (empty == null ? -1 : empty.length));
        }

        // 2. Pouch with 1 item (orb stack) preserves exact slot & content
        String[] one = new String[CoinPouchRules.slotsForTier(0)];
        for (int i = 0; i < one.length; i++) one[i] = "";
        one[7] = "towerofentropy:orb_exalted_iii{count:20}";
        String[] oneUp = CoinPouchRules.upgradeContents(one, 0, "");
        check(oneUp != null && oneUp.length == 27, "1-item pouch upgraded to 27 slots");
        check("towerofentropy:orb_exalted_iii{count:20}".equals(oneUp[7]), "Slot 7 preserved intact");
        check("".equals(oneUp[0]) && "".equals(oneUp[18]), "Other slots remain empty");

        // 3. 100% full pouch with mixed orbs, stackables, and complex TowerGear+Locked+CustomName+Damage+Enchants
        String[] full = new String[CoinPouchRules.slotsForTier(0)];
        for (int i = 0; i < full.length; i++) {
            full[i] = (i % 3 == 0)
                    ? "minecraft:diamond_sword{Damage:42,CustomName:'Lamina',TowerGear:{Rank:3,Affixes:[{Stat:PHYSICAL,Tier:1,Locked:1}]}}"
                    : (i % 3 == 1)
                    ? "towerofentropy:orb_chaos_iii{count:20}"
                    : "minecraft:arrow{count:64}";
        }
        String[] cur = full;
        for (int t = 0; t < CoinPouchRules.MAX_TIER; t++) {
            String[] next = CoinPouchRules.upgradeContents(cur, t, "");
            check(next != null && next.length == CoinPouchRules.slotsForTier(t + 1),
                    "Full pouch upgrade T" + t + "->T" + (t + 1));
            for (int i = 0; i < full.length; i++) {
                check(full[i].equals(next[i]), "Slot " + i + " preserved verbatim at T" + (t + 1));
            }
            for (int i = CoinPouchRules.slotsForTier(t); i < next.length; i++) {
                check("".equals(next[i]), "New slot " + i + " initialized empty at T" + (t + 1));
            }
            cur = next;
        }

        // 4. Safe refusal at max tier and on invalid/shrinking capacity
        check(CoinPouchRules.upgradeContents(cur, CoinPouchRules.MAX_TIER, "") == null, "Refuses upgrade past MAX_TIER");
        check(!CoinPouchRules.canUpgrade(0, 1, 20, 18), "Refuses upgrade if nextCapacity < usedSlots");
        check(!CoinPouchRules.canUpgrade(1, 3, 5, 36), "Refuses skipping tiers");

        System.out.println("PASS: " + checks + " CoinPouchRules checks (empty, 1-item, 100%-full T0..T4, refusal)");
    }
}
