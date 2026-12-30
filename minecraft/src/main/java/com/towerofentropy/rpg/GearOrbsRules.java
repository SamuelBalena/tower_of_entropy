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

    public record AffixData(String stat, boolean prefix, int tier, double value, boolean locked) {}
    public record PoolStat(String stat, boolean prefix, double unit) {}
    public record OrbResult(boolean applied, int newRankOrdinal, List<AffixData> newAffixes, String message) {}

    private GearOrbsRules() {}

    public static OrbResult apply(OrbType type, OrbLevel level, int currentRank,
                                  List<AffixData> current, List<PoolStat> pool, Random rng) {
        if (currentRank >= RANK_LEGENDARY) {
            return new OrbResult(false, currentRank, current, "Orbes não podem ser usados em itens Lendários.");
        }
        List<AffixData> affixes = new ArrayList<>(current);

        return switch (type) {
            case TRANSMUTATION -> {
                if (!affixes.isEmpty()) {
                    yield fail(currentRank, current, "Transmutação exige item sem afixos (Branco).");
                }
                AffixData added = rollOne(pool, affixes, level.range, null, rng);
                if (added == null) yield fail(currentRank, current, "Nenhum afixo disponível para este item.");
                affixes.add(added);
                yield new OrbResult(true, RANK_UNCOMMON, affixes, "Item transmutado para Incomum.");
            }
            case AUGMENTATION -> {
                if (affixes.size() != 1 || (currentRank != RANK_COMMON && currentRank != RANK_UNCOMMON)) {
                    yield fail(currentRank, current, "Ampliação exige item Comum ou Incomum com exatamente 1 afixo.");
                }
                boolean wantPrefix = !affixes.get(0).prefix();
                AffixData added = rollOne(pool, affixes, level.range, wantPrefix, rng);
                if (added == null) added = rollOne(pool, affixes, level.range, null, rng);
                if (added == null) yield fail(currentRank, current, "Sem slot ou afixo disponível.");
                affixes.add(added);
                yield new OrbResult(true, RANK_UNCOMMON, affixes, "Afixo adicionado (Incomum).");
            }
            case REGAL -> {
                if (currentRank != RANK_UNCOMMON || affixes.isEmpty() || affixes.size() > 2) {
                    yield fail(currentRank, current, "Régia exige item Incomum (1–2 afixos).");
                }
                Boolean prefSide = chooseOpenSide(affixes);
                AffixData added = rollOne(pool, affixes, level.range, prefSide, rng);
                if (added == null) added = rollOne(pool, affixes, level.range, null, rng);
                if (added == null) yield fail(currentRank, current, "Sem slot livre para promover.");
                affixes.add(added);
                yield new OrbResult(true, RANK_RARE, affixes, "Item promovido para Raro.");
            }
            case ALCHEMY -> {
                if (!affixes.isEmpty()) {
                    yield fail(currentRank, current, "Alquimia exige item sem afixos (Branco).");
                }
                // Roll 4 affixes (2P + 2S)
                for (int i = 0; i < 4; i++) {
                    boolean wantPrefix = (i % 2 == 0);
                    AffixData added = rollOne(pool, affixes, level.range, wantPrefix, rng);
                    if (added == null) added = rollOne(pool, affixes, level.range, null, rng);
                    if (added != null) affixes.add(added);
                }
                if (affixes.isEmpty()) yield fail(currentRank, current, "Nenhum afixo disponível para este item.");
                yield new OrbResult(true, RANK_RARE, affixes, "Item transformado em Raro.");
            }
            case EXALTED -> {
                if ((currentRank != RANK_RARE && currentRank != RANK_EPIC) || affixes.size() >= 6) {
                    yield fail(currentRank, current, "Exaltada exige item Raro ou Épico com menos de 6 afixos.");
                }
                Boolean prefSide = chooseOpenSide(affixes);
                if (prefSide == null) yield fail(currentRank, current, "Sem slots livres (3P + 3S cheio).");
                AffixData added = rollOne(pool, affixes, level.range, prefSide, rng);
                if (added == null) added = rollOne(pool, affixes, level.range, !prefSide, rng);
                if (added == null) yield fail(currentRank, current, "Nenhum afixo restante no pool.");
                affixes.add(added);
                int newRank = (currentRank == RANK_RARE && affixes.size() >= 5) ? RANK_EPIC : currentRank;
                yield new OrbResult(true, newRank, affixes, newRank == RANK_EPIC && currentRank == RANK_RARE
                        ? "Item exaltado e promovido para Épico!" : "Novo afixo exaltado adicionado.");
            }
            case CHAOS -> {
                if (currentRank != RANK_RARE && currentRank != RANK_EPIC) {
                    yield fail(currentRank, current, "Caos exige item Raro ou Épico.");
                }
                List<AffixData> kept = new ArrayList<>();
                int unlockedCount = 0;
                for (var a : affixes) {
                    if (a.locked()) kept.add(a);
                    else unlockedCount++;
                }
                if (unlockedCount == 0) {
                    yield fail(currentRank, current, "Todos os afixos estão travados [Fixo].");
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
                yield new OrbResult(true, currentRank, kept, "Afixos destravados reforjados pelo Caos.");
            }
            case ANNULMENT -> {
                if (currentRank != RANK_UNCOMMON && currentRank != RANK_RARE && currentRank != RANK_EPIC) {
                    yield fail(currentRank, current, "Anulação exige item Incomum, Raro ou Épico.");
                }
                List<Integer> candidates = new ArrayList<>();
                for (int i = 0; i < affixes.size(); i++) {
                    var a = affixes.get(i);
                    if (a.locked()) continue;
                    if (level == OrbLevel.II && a.tier() < 4) continue; // Level II protects T3..T1
                    candidates.add(i);
                }
                if (candidates.isEmpty()) {
                    String reason = level == OrbLevel.II
                            ? "Nenhum afixo destravado T7–T4 elegível (T3–T1 protegidos)."
                            : "Nenhum afixo destravado para anular.";
                    yield fail(currentRank, current, reason);
                }
                int removeIdx;
                if (level == OrbLevel.III) {
                    // Level III: always remove from the worst tier (highest tier number) among unlocked affixes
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
                yield new OrbResult(true, newRank, affixes, "1 afixo removido por Anulação.");
            }
        };
    }

    private static OrbResult fail(int rank, List<AffixData> current, String msg) {
        return new OrbResult(false, rank, current, msg);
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
        double value = chosen.unit() * GearRules.tierMultiplier(tier) * (0.85 + rng.nextDouble() * 0.30);
        return new AffixData(chosen.stat(), chosen.prefix(), tier, value, false);
    }
}
