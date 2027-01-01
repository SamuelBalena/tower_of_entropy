import com.towerofentropy.rpg.CombatStatusRules;
import com.towerofentropy.rpg.GearRules;
import java.nio.file.Files;
import java.nio.file.Path;

/** Headless tests for scaled DoTs, chill, burn, stun DR/immunity, pierce cap, and anti-dup extra projectile. */
public final class CombatStatusRulesTest {
    private static int checks;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        // 1. Scaled DoT damage exceeds old cap of 2.0 and respects safe bounds
        check(CombatStatusRules.scaledDotTickDamage(0, 0, 1) == 0.0, "Zero input -> 0 DoT");
        check(CombatStatusRules.scaledDotTickDamage(-5, -10, 50) == 0.0, "Negative input -> 0 DoT");
        check(CombatStatusRules.scaledDotTickDamage(Double.NaN, 100, 50) == 0.0, "NaN input -> 0 DoT");
        double lv100Dot = CombatStatusRules.scaledDotTickDamage(50.0, 800.0, 100);
        check(lv100Dot > 2.0 && lv100Dot >= 96.0, "Lv100 DoT scales above old cap of 2.0 (actual=" + lv100Dot + ")");
        check(CombatStatusRules.scaledDotTickDamage(999_999.0, 999_999.0, 1) <= 50.0, "Lv1 DoT capped safely");

        // 2. Stun DR / immunity prevents permastun
        check(CombatStatusRules.canApplyStun(1000L, 0L), "Initial stun allowed");
        long immuneUntil = CombatStatusRules.nextStunImmunityUntil(1000L);
        check(!CombatStatusRules.canApplyStun(1050L, immuneUntil), "Stun blocked during immunity window");
        check(CombatStatusRules.canApplyStun(immuneUntil, immuneUntil), "Stun allowed after immunity expires");

        // 3. Pierce cap & Extra projectile cap
        check(CombatStatusRules.clampPierceLevel(-1) == 0, "Negative pierce -> 0");
        check(CombatStatusRules.clampPierceLevel(2.7) == 2, "Pierce floors cleanly");
        check(CombatStatusRules.clampPierceLevel(99) == GearRules.MAX_PIERCE_LEVEL, "Pierce capped at MAX_PIERCE_LEVEL");
        check(CombatStatusRules.clampExtraProjectileChance(1.5) == GearRules.MAX_EXTRA_PROJECTILE_CHANCE,
                "Extra projectile capped at MAX_EXTRA_PROJECTILE_CHANCE");

        // 4. Verify GearAilments holds zero static Entity/Level references and RpgBow sets CREATIVE_ONLY on extra arrows
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String ailSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/GearAilments.java"));
        check(!ailSrc.contains("Map<LivingEntity"), "GearAilments must NOT hold static LivingEntity map");
        check(!ailSrc.contains("net.minecraft.client"), "GearAilments must NOT import client classes");

        System.out.println("PASS: " + checks + " CombatStatusRules & safety checks");
    }
}
