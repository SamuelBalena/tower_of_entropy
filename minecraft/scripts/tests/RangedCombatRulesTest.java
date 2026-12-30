import java.nio.file.Files;
import java.nio.file.Path;

/** Headless rule test verifying ranged combat invariants in live source files. */
public final class RangedCombatRulesTest {
    private static int checks;
    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String rpgBow = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/RpgBow.java"));
        String rpgEvents = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/RpgEvents.java"));
        String combatInput = Files.readString(root.resolve("src/main/java/com/towerofentropy/client/CombatInput.java"));
        String attackMove = Files.readString(root.resolve("src/main/java/com/towerofentropy/combat/AttackMovement.java"));

        // 1. Ranged slow must be -0.40 (-40%) and applied via MULTIPLY_TOTAL
        check(rpgBow.contains("-0.40"), "RpgBow must define -0.40 ranged slow modifier");
        check(rpgBow.contains("MULTIPLY_TOTAL"), "RpgBow slow must use MULTIPLY_TOTAL");
        check(rpgBow.contains("RANGED_SLOW_ID"), "RpgBow must track RANGED_SLOW_ID modifier");

        // 2. Sprint must be disabled for both bow aim and ranged shots (Archer & Mage)
        check(rpgBow.contains("player.setSprinting(false)"), "RpgBow must block sprint during aim/cast");

        // 3. Melee must NOT have the reverted ATTACK_SLOW modifier
        check(!attackMove.contains("ATTACK_SLOW"), "AttackMovement must NOT contain reverted ATTACK_SLOW");

        // 4. Stamina/Mana passive regen must freeze while charging/aiming
        check(rpgEvents.contains("!RpgBow.isChargingOrAiming(player.getUUID())"),
                "RpgEvents must freeze passive resource regen while charging/aiming");

        // 5. Right-click charges/cancels, left-click fires while aiming
        check(rpgBow.contains("public static boolean isChargingOrAiming"),
                "RpgBow must expose isChargingOrAiming");
        check(rpgBow.contains("cancel(player);") && rpgBow.contains("Releasing right-click cancels"),
                "RpgBow.aim release must cancel without firing");

        // 6. Firing resets client zoom/aiming immediately
        check(combatInput.contains("if (aiming)") && combatInput.contains("aiming = false;"),
                "CombatInput must reset aiming=false immediately after firing");

        System.out.println("PASS: " + checks + " RangedCombat rule/invariant checks");
    }
}
