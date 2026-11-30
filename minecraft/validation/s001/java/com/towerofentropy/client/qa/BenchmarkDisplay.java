package com.towerofentropy.client.qa;

import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.logging.LogUtils;
import java.util.Optional;
import java.util.StringJoiner;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

final class BenchmarkDisplay {
    private BenchmarkDisplay() {}

    static void logWindow(Minecraft minecraft, int width, int height) {
        var window = minecraft.getWindow();
        int[] framebufferWidth = new int[1];
        int[] framebufferHeight = new int[1];
        GLFW.glfwGetFramebufferSize(window.getWindow(), framebufferWidth, framebufferHeight);
        var target = minecraft.getMainRenderTarget();
        LogUtils.getLogger().info(
                "TOE_BENCH_DISPLAY fullscreen={} requested={}x{} framebuffer={}x{} main={}x{} vsync={} fpsLimit={} fov={} renderDistance={} simulationDistance={}",
                GLFW.glfwGetWindowMonitor(window.getWindow()) != 0L, width, height,
                framebufferWidth[0], framebufferHeight[0], target.width, target.height,
                minecraft.options.enableVsync().get(), window.getFramerateLimit(), minecraft.options.fov().get(),
                minecraft.options.renderDistance().get(), minecraft.options.simulationDistance().get());
    }

    static void select(Minecraft minecraft, int width, int height) {
        var window = minecraft.getWindow();
        long monitor = GLFW.glfwGetWindowMonitor(window.getWindow());
        if (monitor == 0L) monitor = GLFW.glfwGetPrimaryMonitor();
        var modes = GLFW.glfwGetVideoModes(monitor);
        VideoMode selected = null;
        if (modes != null) {
            for (int index = 0; index < modes.limit(); index++) {
                VideoMode mode = new VideoMode(modes.get(index));
                if (mode.getWidth() == width && mode.getHeight() == height
                        && (selected == null || mode.getRefreshRate() > selected.getRefreshRate())) {
                    selected = mode;
                }
            }
        }
        if (selected == null) {
            throw new IllegalStateException("Fullscreen mode unavailable: " + width + "x" + height
                    + " on " + GLFW.glfwGetMonitorName(monitor));
        }
        window.setPreferredFullscreenVideoMode(Optional.of(selected));
        if (!window.isFullscreen()) window.toggleFullScreen();
        window.changeFullscreenVideoMode();
        minecraft.options.enableVsync().set(false);
        window.updateVsync(false);
        // Minecraft treats its maximum slider value as unlimited.
        minecraft.options.framerateLimit().set(260);
        window.setFramerateLimit(260);
    }

    static void verify(Minecraft minecraft, int width, int height) {
        var window = minecraft.getWindow();
        long handle = window.getWindow();
        long monitor = GLFW.glfwGetWindowMonitor(handle);
        var mode = monitor == 0L ? null : GLFW.glfwGetVideoMode(monitor);
        int[] framebufferWidth = new int[1];
        int[] framebufferHeight = new int[1];
        GLFW.glfwGetFramebufferSize(handle, framebufferWidth, framebufferHeight);
        var main = minecraft.getMainRenderTarget();
        try {
            var iris = Class.forName("net.irisshaders.iris.Iris");
            var manager = iris.getMethod("getPipelineManager").invoke(null);
            var pipeline = manager.getClass().getMethod("getPipelineNullable").invoke(manager);
            var field = pipeline.getClass().getDeclaredField("renderTargets");
            field.setAccessible(true);
            var targets = field.get(pipeline);
            var type = targets.getClass();
            int shaderWidth = (int) type.getMethod("getCurrentWidth").invoke(targets);
            int shaderHeight = (int) type.getMethod("getCurrentHeight").invoke(targets);
            var buffers = new StringJoiner(",");
            int count = (int) type.getMethod("getRenderTargetCount").invoke(targets);
            for (int index = 0; index < count; index++) {
                var target = type.getMethod("get", int.class).invoke(targets, index);
                if (target == null) continue;
                int w = (int) target.getClass().getMethod("getWidth").invoke(target);
                int h = (int) target.getClass().getMethod("getHeight").invoke(target);
                buffers.add("colortex" + index + "=" + w + "x" + h);
            }
            boolean vsync = minecraft.options.enableVsync().get();
            int fpsLimit = window.getFramerateLimit();
            String monitorMode = mode == null ? "none" : mode.width() + "x" + mode.height() + "@" + mode.refreshRate();
            LogUtils.getLogger().info(
                    "TOE_BENCH_DISPLAY fullscreen={} requested={}x{} monitor={} framebuffer={}x{} main={}x{} depth={} shader={}x{} scale={}x{} buffers={} vsync={} fpsLimit={} fov={} renderDistance={} simulationDistance={}",
                    window.isFullscreen() && monitor != 0L, width, height, monitorMode,
                    framebufferWidth[0], framebufferHeight[0], main.width, main.height, main.useDepth,
                    shaderWidth, shaderHeight, (double) shaderWidth / Math.max(framebufferWidth[0], 1),
                    (double) shaderHeight / Math.max(framebufferHeight[0], 1), buffers, vsync,
                    fpsLimit == 260 ? "unlimited" : fpsLimit, minecraft.options.fov().get(),
                    minecraft.options.renderDistance().get(), minecraft.options.simulationDistance().get());
            if (!window.isFullscreen() || mode == null || mode.width() != width || mode.height() != height
                    || framebufferWidth[0] != width || framebufferHeight[0] != height
                    || main.width != width || main.height != height || shaderWidth != width || shaderHeight != height
                    || vsync || fpsLimit != 260) {
                throw new IllegalStateException("Fullscreen benchmark display settings did not match the request");
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not verify Oculus render targets", error);
        }
    }
}
