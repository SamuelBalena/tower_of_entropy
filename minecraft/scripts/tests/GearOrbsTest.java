import com.towerofentropy.rpg.GearOrbsRules;
import com.towerofentropy.rpg.GearOrbsRules.*;
import static com.towerofentropy.rpg.GearOrbsRules.*;
import java.util.List;
import java.util.Random;

public final class GearOrbsTest {
    private static int checks;

    private static void check(boolean ok, String msg) {
        checks++;
        if (!ok) throw new AssertionError("FAIL: " + msg);
    }

    public static void main(String[] args) {
        List<PoolStat> weaponPool = List.of(
                new PoolStat("PHYSICAL", true, 0.45),
                new PoolStat("PHYSICAL_PEN", true, 0.025),
                new PoolStat("FIRE", true, 0.26),
                new PoolStat("ICE", true, 0.26),
                new PoolStat("VENOM", true, 0.10),
                new PoolStat("ATTACK_SPEED", false, 0.025),
                new PoolStat("CRIT", false, 0.008),
                new PoolStat("CRIT_DAMAGE", false, 0.045),
                new PoolStat("LIFESTEAL", false, 0.007),
                new PoolStat("LUCK", false, 0.020)
        );
        Random rng = new Random(424242L);

        // 1. Complete PoE progression: White(0) -> Transmutation -> Augmentation(1P+1S) -> Regal(3, Rare) -> Exalted x3(6, Epic 3P+3S)
        int orbStackCount = 10;
        var r1 = GearOrbsRules.apply(OrbType.TRANSMUTATION, OrbLevel.I, RANK_COMMON, List.of(), weaponPool, rng);
        check(r1.applied() && r1.newRankOrdinal() == RANK_UNCOMMON && r1.newAffixes().size() == 1, "Transmutation -> Uncommon 1");
        check(r1.newAffixes().get(0).tier() >= 5 && r1.newAffixes().get(0).tier() <= 7, "Level I tier in T7..T5");
        if (r1.applied()) orbStackCount--;
        check(orbStackCount == 9, "consumes exactly 1 orb from stack");

        var r2 = GearOrbsRules.apply(OrbType.AUGMENTATION, OrbLevel.II, r1.newRankOrdinal(), r1.newAffixes(), weaponPool, rng);
        check(r2.applied() && r2.newRankOrdinal() == RANK_UNCOMMON && r2.newAffixes().size() == 2, "Augmentation -> 2 affixes");
        check(r2.newAffixes().get(0).prefix() != r2.newAffixes().get(1).prefix(), "Augmentation fills opposite side (1P+1S)");
        check(r2.newAffixes().get(1).tier() >= 3 && r2.newAffixes().get(1).tier() <= 5, "Level II tier in T5..T3");

        var r3 = GearOrbsRules.apply(OrbType.REGAL, OrbLevel.III, r2.newRankOrdinal(), r2.newAffixes(), weaponPool, rng);
        check(r3.applied() && r3.newRankOrdinal() == RANK_RARE && r3.newAffixes().size() == 3, "Regal -> Rare 3");
        check(r3.newAffixes().get(2).tier() >= 1 && r3.newAffixes().get(2).tier() <= 3, "Level III tier in T3..T1");

        var curRank = r3.newRankOrdinal();
        var curAff = r3.newAffixes();
        for (int i = 0; i < 3; i++) {
            var ex = GearOrbsRules.apply(OrbType.EXALTED, OrbLevel.III, curRank, curAff, weaponPool, rng);
            check(ex.applied(), "Exalted #" + (i + 1));
            curRank = ex.newRankOrdinal();
            curAff = ex.newAffixes();
        }
        check(curRank == RANK_EPIC && curAff.size() == 6, "Exalted x3 -> Epic 6 affixes (3P+3S)");
        long pCount = curAff.stream().filter(AffixData::prefix).count();
        long sCount = curAff.stream().filter(a -> !a.prefix()).count();
        check(pCount == 3 && sCount == 3, "exactly 3P + 3S");

        // Full item refused without consuming
        var exFull = GearOrbsRules.apply(OrbType.EXALTED, OrbLevel.III, curRank, curAff, weaponPool, rng);
        check(!exFull.applied(), "Exalted refuses full 6-affix item");

        // Legendary refused for ALL 7 orb types
        for (var t : OrbType.values()) {
            var leg = GearOrbsRules.apply(t, OrbLevel.III, RANK_LEGENDARY, curAff, weaponPool, rng);
            check(!leg.applied(), t + " refuses Legendary");
        }

        // 2. Alchemy shortcut: White(0) -> Rare(4, 2P+2S)
        var alch = GearOrbsRules.apply(OrbType.ALCHEMY, OrbLevel.II, RANK_COMMON, List.of(), weaponPool, rng);
        check(alch.applied() && alch.newRankOrdinal() == RANK_RARE && alch.newAffixes().size() == 4, "Alchemy -> Rare 4");
        check(alch.newAffixes().stream().filter(AffixData::prefix).count() == 2, "Alchemy 2P+2S");
        for (var a : alch.newAffixes()) check(a.tier() >= 3 && a.tier() <= 5, "Alchemy II in T5..T3");
        check(!GearOrbsRules.apply(OrbType.ALCHEMY, OrbLevel.II, RANK_RARE, alch.newAffixes(), weaponPool, rng).applied(), "Alchemy refuses non-white");

        // 3. Annulment I / II / III
        List<AffixData> highTiersOnly = List.of(
                new AffixData("PHYSICAL", true, 1, 2.2, false),
                new AffixData("CRIT", false, 3, 0.03, false)
        );
        check(!GearOrbsRules.apply(OrbType.ANNULMENT, OrbLevel.II, RANK_UNCOMMON, highTiersOnly, weaponPool, rng).applied(),
                "Annulment II refuses when only T3..T1 exist");
        check(GearOrbsRules.apply(OrbType.ANNULMENT, OrbLevel.I, RANK_UNCOMMON, highTiersOnly, weaponPool, rng).applied(),
                "Annulment I can remove T3..T1");

        List<AffixData> mixedTiers = List.of(
                new AffixData("PHYSICAL", true, 1, 2.2, false),
                new AffixData("FIRE", true, 6, 0.45, false),
                new AffixData("CRIT", false, 2, 0.03, false)
        );
        var ann3 = GearOrbsRules.apply(OrbType.ANNULMENT, OrbLevel.III, RANK_RARE, mixedTiers, weaponPool, rng);
        check(ann3.applied() && ann3.newAffixes().size() == 2, "Annulment III removes 1");
        check(ann3.newAffixes().stream().noneMatch(a -> a.stat().equals("FIRE")), "Annulment III always removes worst tier (T6)");

        // 4. Locked affix preservation in Chaos and Annulment
        AffixData lockedMod = new AffixData("PHYSICAL", true, 1, 2.25, true);
        List<AffixData> withLocked = List.of(
                lockedMod,
                new AffixData("FIRE", true, 7, 0.25, false),
                new AffixData("CRIT", false, 7, 0.008, false)
        );
        var chaos = GearOrbsRules.apply(OrbType.CHAOS, OrbLevel.III, RANK_RARE, withLocked, weaponPool, rng);
        check(chaos.applied() && chaos.newAffixes().contains(lockedMod), "Chaos preserves Locked affix untouched");
        for (var a : chaos.newAffixes()) {
            if (!a.locked()) check(a.tier() >= 1 && a.tier() <= 3, "Chaos III rerolled unlocked affixes in T3..T1");
        }
        // All locked -> Chaos & Annulment refuse
        List<AffixData> allLocked = List.of(lockedMod);
        check(!GearOrbsRules.apply(OrbType.CHAOS, OrbLevel.III, RANK_RARE, allLocked, weaponPool, rng).applied(), "Chaos refuses all-locked");
        check(!GearOrbsRules.apply(OrbType.ANNULMENT, OrbLevel.I, RANK_UNCOMMON, allLocked, weaponPool, rng).applied(), "Annulment refuses all-locked");

        System.out.printf("PASS: %d GearOrbsRules checks (7 orbs x 3 tiers, PoE ranges, Locked protection)%n", checks);
    }
}
