import com.towerofentropy.client.ui.HudLayoutConfig;
import java.nio.file.Files;
import java.nio.file.Path;

public final class HudLayoutConfigTest {
    private static int checks = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        // 1. Defaults
        HudLayoutConfig def = HudLayoutConfig.defaults();
        check(def.status.offsetX == 0f && def.status.offsetY == 0f, "default status offset");
        check(def.status.scale == 1.0f && def.status.opacity == 1.0f, "default status scale/opacity");
        check(def.showHealthNumbers && def.showFoodNumbers && def.showResourceNumbers && def.showBarFrame && def.animateBars, "default toggles true");

        // 2. Round-trip JSON serialization & disk persistence
        HudLayoutConfig custom = HudLayoutConfig.defaults();
        custom.status.offsetX = 14f;
        custom.status.offsetY = -8f;
        custom.status.scale = 1.25f;
        custom.status.opacity = 0.85f;
        custom.hotbar.offsetY = -12f;
        custom.minimap.scale = 0.75f;
        custom.showFoodNumbers = false;
        custom.showBarFrame = false;
        custom.animateBars = false;

        Path tmp = Files.createTempFile("toe-hud-test", ".json");
        try {
            HudLayoutConfig.saveToDisk(tmp, custom);
            HudLayoutConfig loaded = HudLayoutConfig.loadFromDisk(tmp);
            check(Math.abs(loaded.status.offsetX - 14f) < 0.01f, "loaded status offsetX");
            check(Math.abs(loaded.status.offsetY - (-8f)) < 0.01f, "loaded status offsetY");
            check(Math.abs(loaded.status.scale - 1.25f) < 0.01f, "loaded status scale");
            check(Math.abs(loaded.status.opacity - 0.85f) < 0.01f, "loaded status opacity");
            check(Math.abs(loaded.hotbar.offsetY - (-12f)) < 0.01f, "loaded hotbar offsetY");
            check(Math.abs(loaded.minimap.scale - 0.75f) < 0.01f, "loaded minimap scale");
            check(loaded.showHealthNumbers && !loaded.showFoodNumbers && loaded.showResourceNumbers && !loaded.showBarFrame && !loaded.animateBars, "loaded toggles");
        } finally {
            Files.deleteIfExists(tmp);
        }

        // 2b. Legacy JSON without animateBars field must default animateBars=true without losing saved layout
        HudLayoutConfig legacy = HudLayoutConfig.fromJson(
                "{\"status\":{\"offsetX\":12,\"offsetY\":-4,\"scale\":1.10,\"opacity\":0.90},\"showBarFrame\":true}");
        check(legacy.animateBars, "legacy json defaults animateBars=true");
        check(Math.abs(legacy.status.offsetX - 12f) < 0.01f && Math.abs(legacy.status.scale - 1.10f) < 0.01f, "legacy json preserves layout");

        // 3. Clamping extreme / invalid values
        HudLayoutConfig extreme = HudLayoutConfig.fromJson(
                "{\"status\":{\"offsetX\":99999,\"offsetY\":-99999,\"scale\":9.0,\"opacity\":0.01}}");
        check(extreme.status.offsetX == HudLayoutConfig.MAX_OFFSET, "clamp max offsetX");
        check(extreme.status.offsetY == -HudLayoutConfig.MAX_OFFSET, "clamp min offsetY");
        check(extreme.status.scale == HudLayoutConfig.MAX_SCALE, "clamp max scale");
        check(extreme.status.opacity == HudLayoutConfig.MIN_OPACITY, "clamp min opacity");

        // 4. Screen bounds clamping (never lose element off-screen)
        check(HudLayoutConfig.clampScreenX(-50f, 120f, 640) == 0f, "clampScreenX min");
        check(HudLayoutConfig.clampScreenX(700f, 120f, 640) == 520f, "clampScreenX max");
        check(HudLayoutConfig.clampScreenY(-20f, 60f, 360) == 0f, "clampScreenY min");
        check(HudLayoutConfig.clampScreenY(400f, 60f, 360) == 300f, "clampScreenY max");

        System.out.println("PASS: " + checks + " HudLayoutConfig checks");
    }
}
