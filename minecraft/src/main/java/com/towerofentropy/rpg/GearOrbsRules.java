package com.towerofentropy.rpg;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Pure, headless-testable rules for the 7 core PoE-style crafting orbs x 3 levels (I/II/III).
 * Respects PoE 7-tier scale (T7 weakest -> T1 strongest) and future Blacksmith Locked affixes.
 */
public final class GearOrbsRules {
    public static final int RANK_COMMON = 0;
    public static final int RANK_UNCOMMON = 1;
    public static final int RANK_RARE = 2;
    public static final int RANK_EPIC = 3;
    public static final int RANK_LEGENDARY = 4;

    public enum OrbType {
        TRANSMUTATION("Transmutação"),
        AUGMENTATION("Ampliação"),
        REGAL("Régia"),
        ALCHEMY("Alquimia"),
        EXALTED("Exaltada"),
        CHAOS("Caos"),
        ANNULMENT("Anulação");

        public final String ptName;

        OrbType(String ptName) { this.ptName = ptName; }

        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    public enum OrbLevel {
        I(1, "i", GearRules.ORB_I, "T7–T5"),
        II(2, "ii", GearRules.ORB_II, "T5–T3"),
        III(3, "iii", GearRules.ORB_III, "T3–T1");

        public final int number;
        public final String romanLower;
        public final GearRules.TierRange range;
        public final String rangeLabel;

        OrbLevel(int number, String romanLower, GearRules.TierRange range, String rangeLabel) {
            this.number = number;
            this.romanLower = romanLower;
            this.range = range;
            this.rangeLabel = rangeLabel;
        }
    }

    public static final String FAIL_INELIGIBLE = "toe.orb.fail.ineligible";
    public static final String FAIL_SLOT = "toe.orb.fail.slot";
    public static final String FAIL_LEGENDARY = "toe.orb.fail.legendary";
    public static final String FAIL_HAS_AFFIXES = "toe.orb.fail.has_affixes";
    public static final String FAIL_NEED_ONE_AFFIX = "toe.orb.fail.need_one_affix";
    public static final String FAIL_NEED_UNCOMMON = "toe.orb.fail.need_uncommon";
    public static final String FAIL_NO_OPEN_SLOT = "toe.orb.fail.no_open_slot";
    public static final String FAIL_CANNOT_REROLL = "toe.orb.fail.cannot_reroll";
    public static final String FAIL_NO_ANNUL_TARGET = "toe.orb.fail.no_annul_target";
    public static final String FAIL_CREATIVE_TAB = "toe.orb.fail.creative_tab";

    public static final String OK_TRANSMUTATION = "toe.orb.ok.transmutation";
    public static final String OK_AUGMENTATION = "toe.orb.ok.augmentation";
    public static final String OK_REGAL = "toe.orb.ok.regal";
    public static final String OK_ALCHEMY = "toe.orb.ok.alchemy";
    public static final String OK_EXALTED = "toe.orb.ok.exalted";
    public static final String OK_EXALTED_EPIC = "toe.orb.ok.exalted_epic";
    public static final String OK_CHAOS = "toe.orb.ok.chaos";
    public static final String OK_ANNULMENT = "toe.orb.ok.annulment";

    public record AffixData(String stat, boolean prefix, int tier, double value, boolean locked) {}
    public record PoolStat(String stat, boolean prefix, double unit) {}
    public record CheckResult(boolean allowed, String messageKey) {}
    public record OrbResult(boolean applied, int newRankOrdinal, List<AffixData> newAffixes, String messageKey, String message) {}

    private GearOrbsRules() {}

    /**
     * Pure eligibility check shared between client hover-outline preview and server execution.
     * Returns {@code allowed = true} if and only if {@link #apply} can succeed on this state.
     */
    public static CheckResult canApply(OrbType type, OrbLevel level, int currentRank,
                                       List<AffixData> current, List<PoolStat> pool) {
        if (pool == null || pool.isEmpty()) {
            return new CheckResult(false, FAIL_INELIGIBLE);
        }
        if (currentRank >= RANK_LEGENDARY) {
            return new CheckResult(false, FAIL_LEGENDARY);
        }
        return switch (type) {
            case TRANSMUTATION, ALCHEMY -> {
                if (!current.isEmpty()) yield new CheckResult(false, FAIL_HAS_AFFIXES);
                yield new CheckResult(true, "");
            }
            case AUGMENTATION -> {
                if (current.size() != 1 || (currentRank != RANK_COMMON && currentRank != RANK_UNCOMMON)) {
                    yield new CheckResult(false, FAIL_NEED_ONE_AFFIX);
                }
                if (!hasAvailablePoolStat(pool, current, null)) {
                    yield new CheckResult(false, FAIL_NO_OPEN_SLOT);
                }
                yield new CheckResult(true, "");
            }
            case REGAL -> {
                if (currentRank != RANK_UNCOMMON || current.isEmpty() || current.size() > 2) {
                    yield new CheckResult(false, FAIL_NEED_UNCOMMON);
                }
                if (chooseOpenSide(current) == null || !hasAvailablePoolStat(pool, current, null)) {
                    yield new CheckResult(false, FAIL_NO_OPEN_SLOT);
                }
                yield new CheckResult(true, "");
            }
            case EXALTED -> {
                if ((currentRank != RANK_RARE && currentRank != RANK_EPIC)
                        || current.size() >= 6
                        || chooseOpenSide(current) == null
                        || !hasAvailablePoolStat(pool, current, null)) {
                    yield new CheckResult(false, FAIL_NO_OPEN_SLOT);
                }
                yield new CheckResult(true, "");
            }
            case CHAOS -> {
                if (currentRank != RANK_RARE && currentRank != RANK_EPIC) {
                    yield new CheckResult(false, FAIL_CANNOT_REROLL);
                }
                boolean hasUnlocked = current.stream().anyMatch(a -> !a.locked());
                if (!hasUnlocked) {
                    yield new CheckResult(false, FAIL_CANNOT_REROLL);
                }
                yield new CheckResult(true, "");
            }
            case ANNULMENT -> {
                if (currentRank != RANK_UNCOMMON && currentRank != RANK_RARE && currentRank != RANK_EPIC) {
                    yield new CheckResult(false, FAIL_NO_ANNUL_TARGET);
                }
                boolean anyTarget = false;
                for (var a : current) {
                    if (a.locked()) continue;
                    if (level == OrbLevel.II && a.tier() < 4) continue;
                    anyTarget = true;
                    break;
                }
                yield anyTarget ? new CheckResult(true, "") : new CheckResult(false, FAIL_NO_ANNUL_TARGET);
            }
        };
    }

    /** Returns whether the orb should stay armed after a successful or failed attempt given the remaining stack count. */
    public static boolean shouldKeepArmed(boolean applied, int remainingStackCount) {
        if (!applied) return remainingStackCount >= 1;
        return remainingStackCount >= 1;
    }

    public static OrbResult apply(OrbType type, OrbLevel level, int currentRank,
                                  List<AffixData> current, List<PoolStat> pool, Random rng) {
        CheckResult check = canApply(type, level, currentRank, current, pool);
        if (!check.allowed()) {
            return fail(currentRank, current, check.messageKey());
        }
        List<AffixData> affixes = new ArrayList<>(current);

        return switch (type) {
            case TRANSMUTATION -> {
                AffixData added = rollOne(pool, affixes, level.range, null, rng);
                if (added == null) yield fail(currentRank, current, FAIL_INELIGIBLE);
                affixes.add(added);
                yield new OrbResult(true, RANK_UNCOMMON, affixes, OK_TRANSMUTATION, "Item transmutado para Incomum.");
            }
            case AUGMENTATION -> {
                boolean wantPrefix = !affixes.get(0).prefix();
                AffixData added = rollOne(pool, affixes, level.range, wantPrefix, rng);
                if (added == null) added = rollOne(pool, affixes, level.range, null, rng);
                if (added == null) yield fail(currentRank, current, FAIL_NO_OPEN_SLOT);
                affixes.add(added);
                yield new OrbResult(true, RANK_UNCOMMON, affixes, OK_AUGMENTATION, "Afixo adicionado (Incomum).");
            }
            case REGAL -> {
                Boolean prefSide = chooseOpenSide(affixes);
                AffixData added = rollOne(pool, affixes, level.range, prefSide, rng);
                if (added == null) added = rollOne(pool, affixes, level.range, null, rng);
                if (added == null) yield fail(currentRank, current, FAIL_NO_OPEN_SLOT);
                affixes.add(added);
                yield new OrbResult(true, RANK_RARE, affixes, OK_REGAL, "Item promovido para Raro.");
            }
            case ALCHEMY -> {
                // Roll 4 affixes (2P + 2S)
                for (int i = 0; i < 4; i++) {
                    boolean wantPrefix = (i % 2 == 0);
                    AffixData added = rollOne(pool, affixes, level.range, wantPrefix, rng);
                    if (added == null) added = rollOne(pool, affixes, level.range, null, rng);
                    if (added != null) affixes.add(added);
                }
                if (affixes.isEmpty()) yield fail(currentRank, current, FAIL_INELIGIBLE);
                yield new OrbResult(true, RANK_RARE, affixes, OK_ALCHEMY, "Item transformado em Raro.");
            }
            case EXALTED -> {
                Boolean prefSide = chooseOpenSide(affixes);
                if (prefSide == null) yield fail(currentRank, current, FAIL_NO_OPEN_SLOT);
                AffixData added = rollOne(pool, affixes, level.range, prefSide, rng);
                if (added == null) added = rollOne(pool, affixes, level.range, !prefSide, rng);
                if (added == null) yield fail(currentRank, current, FAIL_NO_OPEN_SLOT);
                affixes.add(added);
                int newRank = (currentRank == RANK_RARE && affixes.size() >= 5) ? RANK_EPIC : currentRank;
                boolean promoted = newRank == RANK_EPIC && currentRank == RANK_RARE;
                yield new OrbResult(true, newRank, affixes,
                        promoted ? OK_EXALTED_EPIC : OK_EXALTED,
                        promoted ? "Item exaltado e promovido para Épico!" : "Novo afixo exaltado adicionado.");
            }
            case CHAOS -> {
                List<AffixData> kept = new ArrayList<>();
                for (var a : affixes) {
                    if (a.locked()) kept.add(a);
                }
                int targetTotal = currentRank == RANK_RARE
                        ? 3 + rng.nextInt(2)   // 3..4
                        : 4 + rng.nextInt(3);  // 4..6
                targetTotal = Math.max(kept.size() + 1, Math.min(6, targetTotal));
                while (kept.size() < targetTotal) {
                    Boolean side = chooseOpenSide(kept);
                    if (side == null) break;
                    AffixData added = rollOne(pool, kept, level.range, side, rng);
                    if (added == null) added = rollOne(pool, kept, level.range, !side, rng);
                    if (added == null) break;
                    kept.add(added);
                }
                yield new OrbResult(true, currentRank, kept, OK_CHAOS, "Afixos destravados reforjados pelo Caos.");
            }
            case ANNULMENT -> {
                List<Integer> candidates = new ArrayList<>();
                for (int i = 0; i < affixes.size(); i++) {
                    var a = affixes.get(i);
                    if (a.locked()) continue;
                    if (level == OrbLevel.II && a.tier() < 4) continue; // Level II protects T3..T1
                    candidates.add(i);
                }
                if (candidates.isEmpty()) {
                    yield fail(currentRank, current, FAIL_NO_ANNUL_TARGET);
                }
                int removeIdx;
                if (level == OrbLevel.III) {
                    int worstTier = -1;
                    for (int idx : candidates) worstTier = Math.max(worstTier, affixes.get(idx).tier());
                    List<Integer> worst = new ArrayList<>();
                    for (int idx : candidates) if (affixes.get(idx).tier() == worstTier) worst.add(idx);
                    removeIdx = worst.get(rng.nextInt(worst.size()));
                } else {
                    removeIdx = candidates.get(rng.nextInt(candidates.size()));
                }
                affixes.remove(removeIdx);
                int newRank = currentRank;
                if (affixes.isEmpty()) newRank = RANK_COMMON;
                else if (affixes.size() <= 2 && newRank > RANK_UNCOMMON) newRank = RANK_UNCOMMON;
                else if (affixes.size() <= 4 && newRank == RANK_EPIC) newRank = RANK_RARE;
                yield new OrbResult(true, newRank, affixes, OK_ANNULMENT, "1 afixo removido por Anulação.");
            }
        };
    }

    private static OrbResult fail(int rank, List<AffixData> current, String key) {
        return new OrbResult(false, rank, current, key, key);
    }

    private static boolean hasAvailablePoolStat(List<PoolStat> pool, List<AffixData> existing, Boolean preferPrefix) {
        Set<String> used = new HashSet<>();
        int pCount = 0, sCount = 0;
        for (var a : existing) {
            used.add(a.stat());
            if (a.prefix()) pCount++;
            else sCount++;
        }
        for (var ps : pool) {
            if (used.contains(ps.stat())) continue;
            if (ps.prefix() && pCount >= 3) continue;
            if (!ps.prefix() && sCount >= 3) continue;
            if (preferPrefix != null && ps.prefix() != preferPrefix) continue;
            return true;
        }
        return false;
    }

    private static Boolean chooseOpenSide(List<AffixData> existing) {
        int p = 0, s = 0;
        for (var a : existing) {
            if (a.prefix()) p++;
            else s++;
        }
        if (p >= 3 && s >= 3) return null;
        if (p >= 3) return false;
        if (s >= 3) return true;
        return p <= s;
    }

    private static AffixData rollOne(List<PoolStat> pool, List<AffixData> existing,
                                     GearRules.TierRange range, Boolean preferPrefix, Random rng) {
        Set<String> used = new HashSet<>();
        int pCount = 0, sCount = 0;
        for (var a : existing) {
            used.add(a.stat());
            if (a.prefix()) pCount++;
            else sCount++;
        }
        List<PoolStat> candidates = new ArrayList<>();
        for (var ps : pool) {
            if (used.contains(ps.stat())) continue;
            if (ps.prefix() && pCount >= 3) continue;
            if (!ps.prefix() && sCount >= 3) continue;
            if (preferPrefix != null && ps.prefix() != preferPrefix) continue;
            candidates.add(ps);
        }
        if (candidates.isEmpty()) return null;

        PoolStat chosen;
        if (Boolean.TRUE.equals(preferPrefix)) {
            List<String> names = candidates.stream().map(PoolStat::stat).toList();
            chosen = candidates.get(GearRules.pickPrefixIndex(names, rng));
        } else {
            chosen = candidates.get(rng.nextInt(candidates.size()));
        }
        int tier = GearRules.rollTierInRange(range, rng);
        double value = GearRules.isElementalResistStat(chosen.stat())
                ? GearRules.rollElementalResist(tier, rng.nextDouble())
                : chosen.unit() * GearRules.tierMultiplier(tier) * (0.85 + rng.nextDouble() * 0.30);
        return new AffixData(chosen.stat(), chosen.prefix(), tier, value, false);
    }
}
