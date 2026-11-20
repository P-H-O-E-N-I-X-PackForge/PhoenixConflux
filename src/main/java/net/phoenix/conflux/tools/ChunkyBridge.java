package net.phoenix.conflux.tools;

import net.phoenix.conflux.PhoenixConflux;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Chunky's API, reached by reflection so that Chunky stays optional: nothing here loads, and nothing breaks, if the mod is
 * not installed. (Its API is the interface {@code org.popcraft.chunky.api.ChunkyAPI}, which it hands out through
 * {@code ChunkyProvider.get().getApi()}.)
 */
public final class ChunkyBridge {

    private ChunkyBridge() {}

    /** The last progress Chunky reported for a world, so the status command has something to say. */
    public record Progress(float percent, long chunks, double rate, long hours, long minutes, long seconds,
                           boolean complete) {}

    private static final Map<String, Progress> PROGRESS = new ConcurrentHashMap<>();
    private static Object api;
    private static Class<?> apiClass;
    private static boolean listening;

    /** Chunky's API, or null when Chunky is not there (or not started yet). */
    private static synchronized Object api() {
        if (api != null) return api;
        try {
            Class<?> provider = Class.forName("org.popcraft.chunky.ChunkyProvider");
            Object chunky = provider.getMethod("get").invoke(null);
            if (chunky == null) return null;
            api = chunky.getClass().getMethod("getApi").invoke(chunky);
            apiClass = Class.forName("org.popcraft.chunky.api.ChunkyAPI");
            listen();
        } catch (Throwable t) {
            api = null;
        }
        return api;
    }

    public static boolean available() {
        return api() != null;
    }

    private static Object call(String name, Class<?>[] types, Object... args) {
        Object target = api();
        if (target == null) return null;
        try {
            Method m = apiClass.getMethod(name, types);
            return m.invoke(target, args);
        } catch (Throwable t) {
            PhoenixConflux.LOGGER.warn("[Conflux] Chunky call {} failed: {}", name, t.toString());
            return null;
        }
    }

    public static boolean isRunning(String world) {
        return Boolean.TRUE.equals(call("isRunning", new Class<?>[] { String.class }, world));
    }

    public static boolean pause(String world) {
        return Boolean.TRUE.equals(call("pauseTask", new Class<?>[] { String.class }, world));
    }

    public static boolean resume(String world) {
        return Boolean.TRUE.equals(call("continueTask", new Class<?>[] { String.class }, world));
    }

    public static boolean cancel(String world) {
        return Boolean.TRUE.equals(call("cancelTask", new Class<?>[] { String.class }, world));
    }

    /** Starts a pre-generation: a circle round a point, filled from the middle out. */
    public static boolean start(String world, double centerX, double centerZ, double radius) {
        return Boolean.TRUE.equals(call("startTask",
                new Class<?>[] { String.class, String.class, double.class, double.class, double.class, double.class,
                        String.class },
                world, "circle", centerX, centerZ, radius, radius, "concentric"));
    }

    public static Progress progress(String world) {
        return PROGRESS.get(world);
    }

    private static void listen() {
        if (listening) return;
        listening = true;
        try {
            Consumer<Object> onProgress = event -> {
                try {
                    Class<?> c = event.getClass();
                    String world = (String) c.getMethod("world").invoke(event);
                    PROGRESS.put(world, new Progress((Float) c.getMethod("progress").invoke(event),
                            (Long) c.getMethod("chunks").invoke(event), (Double) c.getMethod("rate").invoke(event),
                            (Long) c.getMethod("hours").invoke(event), (Long) c.getMethod("minutes").invoke(event),
                            (Long) c.getMethod("seconds").invoke(event), (Boolean) c.getMethod("complete").invoke(event)));
                } catch (Throwable ignored) {
                    // a progress report we cannot read is not worth a message
                }
            };
            apiClass.getMethod("onGenerationProgress", Consumer.class).invoke(api, onProgress);
        } catch (Throwable t) {
            PhoenixConflux.LOGGER.warn("[Conflux] Could not listen to Chunky's progress: {}", t.toString());
        }
    }
}
