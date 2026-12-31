import com.towerofentropy.client.ui.BarLiquidPhysics;

public final class BarLiquidPhysicsTest {
    private static int checks = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        BarLiquidPhysics phys = new BarLiquidPhysics();

        // 1. Angle wrapping across 179 -> -179 deg boundary (must be +2 deg, not -358 deg!)
        check(Math.abs(BarLiquidPhysics.wrapAngleDelta(-179f, 179f) - 2f) < 0.01f, "wrap +179 -> -179");
        check(Math.abs(BarLiquidPhysics.wrapAngleDelta(179f, -179f) - (-2f)) < 0.01f, "wrap -179 -> +179");

        // 2. Yaw impulse creates coherent slosh and agitation
        phys.step(0.016f, 20f, 0f, 0f, 0f, false, 0f, 0f, 0f);
        check(phys.bar(BarLiquidPhysics.HEALTH).sloshPos < 0f, "positive yaw pushes liquid left (opposite inertia)");
        check(phys.bar(BarLiquidPhysics.HEALTH).agitation > phys.bar(BarLiquidPhysics.HEALTH).idleFloor + 0.1f, "yaw increases agitation");

        // 3. Spring-damper settles smoothly back to sloshPos ~ 0 and agitation ~ idleFloor at rest
        for (int i = 0; i < 200; i++) {
            phys.stepIdle(0.02f, false);
        }
        check(Math.abs(phys.bar(BarLiquidPhysics.HEALTH).sloshPos) < 0.02f, "sloshPos settles near 0");
        check(Math.abs(phys.bar(BarLiquidPhysics.HEALTH).agitation - phys.bar(BarLiquidPhysics.HEALTH).idleFloor) < 0.02f, "agitation settles to idleFloor");

        // 4. Teleport / alt-tab spike guard (huge dt and extreme yaw produce zero NaN/Inf and no explosion)
        phys.step(10.0f, 175f, 120f, 99f, 50f, false, 0f, 0f, 0f);
        for (int i = 0; i < BarLiquidPhysics.COUNT; i++) {
            var b = phys.bar(i);
            check(Float.isFinite(b.sloshPos) && Float.isFinite(b.sloshVel) && Float.isFinite(b.agitation), "finite after teleport/alt-tab");
            check(Math.abs(b.sloshPos) <= 1.0f && b.agitation <= 1.0f, "bounded after spike");
        }

        // 5. Meniscus right-edge bounds: 0% stays 0, 100% stays maxWidth, partial stays inside [1..maxWidth] with near-zero mean
        phys.step(0.016f, 25f, 0f, 0f, 0f, false, 0f, 0f, 0f);
        check(phys.meniscusEdge(BarLiquidPhysics.HEALTH, 5, 12, 0, 134) == 0, "0% fill stays 0");
        check(phys.meniscusEdge(BarLiquidPhysics.HEALTH, 5, 12, 134, 134) == 134, "100% fill never overflows");
        int sumDiff = 0;
        for (int r = 0; r < 12; r++) {
            int e = phys.meniscusEdge(BarLiquidPhysics.HEALTH, r, 12, 67, 134);
            check(e >= 1 && e <= 134, "partial meniscus strictly within [1..maxWidth]");
            sumDiff += (e - 67);
        }
        check(Math.abs(sumDiff) <= 6, "partial meniscus mean offset stays near zero (honest bar value)");

        // 6. Surface dip bounds: 0..2 for 12px bar, 0..1 for 7px bar
        for (int col = 0; col < 134; col += 7) {
            int d12 = phys.surfaceDip(BarLiquidPhysics.HEALTH, col, 134, 12);
            check(d12 >= 0 && d12 <= 2, "12px bar surfaceDip in [0..2]");
            int d7 = phys.surfaceDip(BarLiquidPhysics.RESOURCE, col, 101, 7);
            check(d7 >= 0 && d7 <= 1, "7px bar surfaceDip in [0..1]");
        }

        System.out.println("PASS: " + checks + " BarLiquidPhysics checks");
    }
}
