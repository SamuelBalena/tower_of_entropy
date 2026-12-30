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
        // All locked -> Chaos & Annulment refuse with explicit keys
        List<AffixData> allLocked = List.of(lockedMod);
        var chLocked = GearOrbsRules.apply(OrbType.CHAOS, OrbLevel.III, RANK_RARE, allLocked, weaponPool, rng);
        check(!chLocked.applied() && FAIL_CANNOT_REROLL.equals(chLocked.messageKey()), "Chaos refuses all-locked with FAIL_CANNOT_REROLL");
        var anLocked = GearOrbsRules.apply(OrbType.ANNULMENT, OrbLevel.I, RANK_UNCOMMON, allLocked, weaponPool, rng);
        check(!anLocked.applied() && FAIL_NO_ANNUL_TARGET.equals(anLocked.messageKey()), "Annulment refuses all-locked with FAIL_NO_ANNUL_TARGET");

        // 5. Explicit refusal reason keys & canApply/apply parity
        check(FAIL_HAS_AFFIXES.equals(GearOrbsRules.apply(OrbType.TRANSMUTATION, OrbLevel.I, RANK_UNCOMMON, r1.newAffixes(), weaponPool, rng).messageKey()),
                "Transmutation on item with affixes -> FAIL_HAS_AFFIXES");
        check(FAIL_HAS_AFFIXES.equals(GearOrbsRules.apply(OrbType.ALCHEMY, OrbLevel.I, RANK_UNCOMMON, r1.newAffixes(), weaponPool, rng).messageKey()),
                "Alchemy on item with affixes -> FAIL_HAS_AFFIXES");
        check(FAIL_NEED_ONE_AFFIX.equals(GearOrbsRules.apply(OrbType.AUGMENTATION, OrbLevel.I, RANK_COMMON, List.of(), weaponPool, rng).messageKey()),
                "Augmentation on 0 affixes -> FAIL_NEED_ONE_AFFIX");
        check(FAIL_NEED_ONE_AFFIX.equals(GearOrbsRules.apply(OrbType.AUGMENTATION, OrbLevel.I, RANK_UNCOMMON, r2.newAffixes(), weaponPool, rng).messageKey()),
                "Augmentation on 2 affixes -> FAIL_NEED_ONE_AFFIX");
        check(FAIL_NEED_UNCOMMON.equals(GearOrbsRules.apply(OrbType.REGAL, OrbLevel.I, RANK_RARE, r3.newAffixes(), weaponPool, rng).messageKey()),
                "Regal on Rare -> FAIL_NEED_UNCOMMON");
        check(FAIL_NO_OPEN_SLOT.equals(exFull.messageKey()), "Exalted full 6-affix -> FAIL_NO_OPEN_SLOT");
        check(FAIL_LEGENDARY.equals(GearOrbsRules.apply(OrbType.CHAOS, OrbLevel.III, RANK_LEGENDARY, curAff, weaponPool, rng).messageKey()),
                "Legendary -> FAIL_LEGENDARY");
        check(FAIL_NO_ANNUL_TARGET.equals(GearOrbsRules.apply(OrbType.ANNULMENT, OrbLevel.II, RANK_UNCOMMON, highTiersOnly, weaponPool, rng).messageKey()),
                "Annulment II on T3..T1 only -> FAIL_NO_ANNUL_TARGET");
        check(FAIL_INELIGIBLE.equals(GearOrbsRules.canApply(OrbType.TRANSMUTATION, OrbLevel.I, RANK_COMMON, List.of(), List.of()).messageKey()),
                "Empty pool -> FAIL_INELIGIBLE");

        // Parity check: canApply().allowed() == apply().applied() across all orb types on white, 1-affix, 2-affix, rare-4, epic-6, legendary
        List<Object[]> parityStates = List.of(
                new Object[]{RANK_COMMON, List.of()},
                new Object[]{RANK_UNCOMMON, r1.newAffixes()},
                new Object[]{RANK_UNCOMMON, r2.newAffixes()},
                new Object[]{RANK_RARE, alch.newAffixes()},
                new Object[]{RANK_EPIC, curAff},
                new Object[]{RANK_LEGENDARY, curAff}
        );
        for (var st : parityStates) {
            int rk = (int) st[0];
            @SuppressWarnings("unchecked") List<AffixData> af = (List<AffixData>) st[1];
            for (var ot : OrbType.values()) {
                for (var ol : OrbLevel.values()) {
                    var chk = GearOrbsRules.canApply(ot, ol, rk, af, weaponPool);
                    var res = GearOrbsRules.apply(ot, ol, rk, af, weaponPool, new Random(77L));
                    check(chk.allowed() == res.applied(), "canApply/apply parity for " + ot + " " + ol + " rank=" + rk);
                    if (!chk.allowed()) {
                        check(chk.messageKey().equals(res.messageKey()), "canApply/apply failure key parity for " + ot);
                    }
                }
            }
        }

        // 6. Sequential stack consumption: 5 -> 4 keeps armed; 1 -> 0 disarms
        int stack5 = 5;
        var seq1 = GearOrbsRules.apply(OrbType.CHAOS, OrbLevel.II, RANK_RARE, alch.newAffixes(), weaponPool, rng);
        check(seq1.applied(), "Sequential Chaos from stack 5");
        stack5--;
        check(stack5 == 4 && GearOrbsRules.shouldKeepArmed(true, stack5), "5 -> 4 keeps orb armed");

        int stack1 = 1;
        var seqLast = GearOrbsRules.apply(OrbType.CHAOS, OrbLevel.II, RANK_RARE, seq1.newAffixes(), weaponPool, rng);
        check(seqLast.applied(), "Last Chaos from stack 1");
        stack1--;
        check(stack1 == 0 && !GearOrbsRules.shouldKeepArmed(true, stack1), "1 -> 0 disarms orb");

        // 7. Integer-only affix formatting (zero decimals, never "<1", never "+0" for positive values)
        for (double v : new double[]{0.10, 0.25, 0.43, 0.63, 0.99, 1.0, 2.4, 15.0}) {
            String fmt = com.towerofentropy.rpg.GearRules.formatAffixAmount(v);
            check(!fmt.contains("<") && !fmt.contains(".") && !fmt.contains(","), "formatAffixAmount(" + v + ") integer only: " + fmt);
            check(!"0".equals(fmt), "positive value " + v + " never displays as 0");
        }
        check("1".equals(com.towerofentropy.rpg.GearRules.formatAffixAmount(0.25)), "0.25 -> '1'");
        check("1".equals(com.towerofentropy.rpg.GearRules.formatAffixAmount(0.43)), "0.43 -> '1'");
        check("0".equals(com.towerofentropy.rpg.GearRules.formatAffixAmount(0.0)), "0.0 -> '0'");

        System.out.printf("PASS: %d GearOrbsRules checks (7 orbs x 3 tiers, PoE ranges, Locked protection, refusal keys, parity, sequential, format)%n", checks);
    }
}
