/** Headless unit test for one-tap hotbar auto-consume state machine. */
public final class AutoConsumeRulesTest {
    enum WeaponState { SHEATHED, DRAWING, DRAWN, SHEATHING }
    enum Phase { IDLE, PENDING, CONSUMING }

    static final class Model {
        Phase phase = Phase.IDLE;
        int slot = -1, startTick = -1, selected = 0;
        boolean holdingUse = false;
        boolean toggledWeapon = false;

        void pressHotbar(int targetSlot, boolean consumable, WeaponState weapon, int tick, boolean isUsing) {
            toggledWeapon = false;
            boolean wasInCombat = weapon != WeaponState.SHEATHED;
            if (weapon == WeaponState.DRAWN) toggledWeapon = true;
            selected = targetSlot;
            if (consumable) {
                if (wasInCombat) {
                    stop();
                    phase = Phase.PENDING;
                    slot = targetSlot;
                    startTick = tick;
                } else if (!isUsing) {
                    start(targetSlot, tick);
                }
            } else {
                stop();
            }
        }

        void tick(int tick, WeaponState weapon, boolean alive, boolean rolling,
                  boolean screenOpen, boolean consumableStillThere, boolean isUsing) {
            if (screenOpen || !alive) {
                stop();
                return;
            }
            if (phase == Phase.PENDING) {
                boolean expired = selected != slot || !consumableStillThere || rolling || (tick - startTick > 40);
                if (expired) {
                    stop();
                } else if (weapon == WeaponState.SHEATHED && !isUsing) {
                    start(slot, tick);
                }
                return;
            }
            if (phase == Phase.CONSUMING) {
                boolean finished = tick > startTick + 1 && !isUsing;
                boolean invalid = selected != slot || !consumableStillThere || rolling
                        || weapon == WeaponState.DRAWN || finished;
                if (invalid) stop();
                else holdingUse = true;
            }
        }

        private void start(int s, int tick) {
            phase = Phase.CONSUMING;
            slot = s;
            startTick = tick;
            holdingUse = true;
        }

        void stop() {
            phase = Phase.IDLE;
            slot = -1;
            startTick = -1;
            holdingUse = false;
        }
    }

    private static int checks;
    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        Model m = new Model();

        // 1. Pressing consumable while DRAWN -> enters PENDING and requests toggleWeapon, does NOT hold use yet
        m.pressHotbar(0, true, WeaponState.DRAWN, 10, false);
        check(m.toggledWeapon, "must toggle weapon out of DRAWN");
        check(m.phase == Phase.PENDING, "must enter PENDING while DRAWN");
        check(!m.holdingUse, "must NOT hold keyUse before SHEATHED");

        // 2. Still SHEATHING -> stays PENDING
        m.tick(12, WeaponState.SHEATHING, true, false, false, true, false);
        check(m.phase == Phase.PENDING && !m.holdingUse, "must stay PENDING while SHEATHING");

        // 3. Server confirms SHEATHED -> transitions to CONSUMING and holds keyUse
        m.tick(14, WeaponState.SHEATHED, true, false, false, true, false);
        check(m.phase == Phase.CONSUMING && m.holdingUse, "must start CONSUMING once SHEATHED");

        // 4. Stays CONSUMING while using item
        m.tick(20, WeaponState.SHEATHED, true, false, false, true, true);
        check(m.phase == Phase.CONSUMING && m.holdingUse, "must keep holding keyUse while eating");

        // 5. Finishes eating -> returns to IDLE and releases keyUse
        m.tick(46, WeaponState.SHEATHED, true, false, false, true, false);
        check(m.phase == Phase.IDLE && !m.holdingUse, "must stop when consumption finishes");

        // 6. Cancel on roll
        m.pressHotbar(1, true, WeaponState.SHEATHED, 50, false);
        check(m.phase == Phase.CONSUMING && m.holdingUse, "direct consume when already SHEATHED");
        m.tick(52, WeaponState.SHEATHED, true, true, false, true, true);
        check(m.phase == Phase.IDLE && !m.holdingUse, "must cancel immediately on roll");

        // 7. Cancel on slot switch
        m.pressHotbar(1, true, WeaponState.SHEATHED, 60, false);
        m.selected = 2;
        m.tick(61, WeaponState.SHEATHED, true, false, false, true, true);
        check(m.phase == Phase.IDLE && !m.holdingUse, "must cancel immediately on slot switch");

        // 8. Cancel on screen open
        m.pressHotbar(1, true, WeaponState.SHEATHED, 70, false);
        m.tick(71, WeaponState.SHEATHED, true, false, true, true, true);
        check(m.phase == Phase.IDLE && !m.holdingUse, "must cancel immediately when screen opens");

        // 9. Timeout on PENDING if server never confirms SHEATHED
        m.pressHotbar(0, true, WeaponState.DRAWN, 100, false);
        m.tick(141, WeaponState.SHEATHING, true, false, false, true, false);
        check(m.phase == Phase.IDLE && !m.holdingUse, "PENDING must expire after 40 ticks");

        // 10. Logout / stop clears everything
        m.pressHotbar(0, true, WeaponState.SHEATHED, 150, false);
        m.stop();
        check(m.phase == Phase.IDLE && !m.holdingUse && m.slot == -1, "logout/stop must clear state");

        System.out.println("PASS: " + checks + " AutoConsume state-machine checks");
    }
}
