import com.towerofentropy.client.ui.BarLiquidPhysics;

public final class BarLiquidPhysicsTest {
    private static int checks = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        BarLiquidPhysics waves = new BarLiquidPhysics();

        // 1. Calm phase progression & dt clamping (huge alt-tab dt must not blow up)
        float p0 = waves.phase(BarLiquidPhysics.HEALTH);
        waves.step(0.016f);
        check(waves.phase(BarLiquidPhysics.HEALTH) > p0, "phase advances smoothly");
        waves.step(10.0f);
        for (int i = 0; i < BarLiquidPhysics.COUNT; i++) {
            check(Float.isFinite(waves.phase(i)) && waves.phase(i) >= 0f && waves.phase(i) < 629f, "phase finite and wrapped");
        }

        // 2. Meniscus bounds: 0% stays 0, 100% stays maxWidth, partial stays in [1..maxWidth] with near-zero mean
        check(waves.meniscusEdge(BarLiquidPhysics.HEALTH, 5, 12, 0, 134) == 0, "0% fill stays 0");
        check(waves.meniscusEdge(BarLiquidPhysics.HEALTH, 5, 12, 134, 134) == 134, "100% fill never overflows");
        int sumDiff = 0;
        for (int r = 0; r < 12; r++) {
            int e = waves.meniscusEdge(BarLiquidPhysics.HEALTH, r, 12, 67, 134);
            check(e >= 1 && e <= 134, "partial meniscus in [1..maxWidth]");
            sumDiff += (e - 67);
        }
        check(Math.abs(sumDiff) <= 6, "partial meniscus mean offset near zero");

        // 3. Surface dip bounds [0..1] and depthWaveRow bounds [2..h-1]
        for (int col = 0; col < 134; col += 8) {
            int d12 = waves.surfaceDip(BarLiquidPhysics.HEALTH, col, 134, 12);
            check(d12 == 0 || d12 == 1, "12px bar calm dip in [0..1]");
            int dr12 = waves.depthWaveRow(BarLiquidPhysics.HEALTH, col, 134, 12);
            check(dr12 >= 2 && dr12 <= 11, "12px depthWaveRow in [2..11]");
            int d7 = waves.surfaceDip(BarLiquidPhysics.RESOURCE, col, 101, 7);
            check(d7 == 0 || d7 == 1, "7px bar calm dip in [0..1]");
        }

        System.out.println("PASS: " + checks + " BarLiquidPhysics checks");
    }
}
