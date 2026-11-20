package net.phoenix.conflux.tools;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.phoenix.conflux.PhoenixConflux;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Keeps a Chunky pre-generation from harming the machine it runs on. Every second it looks at how long the server's ticks
 * take (and, in single player, at the game's frame rate); if either is bad for a few seconds in a row it pauses whatever
 * Chunky is generating, and when things have been good for a while it carries on. Nothing is started or stopped that
 * Chunky was not already doing, and nothing happens at all if Chunky is not installed.
 * <p>
 * The limits are in {@code config/phoenix_conflux/chunky_guard.json}.
 */
@EventBusSubscriber(modid = "phoenixconflux")
public final class ChunkyGuard {

    private ChunkyGuard() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Set<String> PAUSED_BY_US = new LinkedHashSet<>();

    // the settings, with what they are when the file does not say
    private static boolean enabled = true;
    private static double pauseAboveMspt = 70.0;
    private static double resumeBelowMspt = 38.0;
    private static int minClientFps = 20;
    private static int resumeClientFps = 35;
    private static int badSecondsToPause = 4;
    private static int goodSecondsToResume = 25;
    private static boolean autoResume = true;

    private static long loadedModified = -1L;
    private static int bad = 0;
    private static int good = 0;
    private static volatile int clientFps = -1;

    /** The game's frame rate, from the client, for the single-player case where the server shares its machine. */
    public static void reportClientFps(int fps) {
        clientFps = fps;
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("phoenix_conflux").resolve("chunky_guard.json");
    }

    private static void loadIfChanged() {
        Path path = file();
        try {
            if (!Files.exists(path)) {
                JsonObject o = new JsonObject();
                o.addProperty("_about", "Pauses a Chunky pre-generation when the game struggles and resumes it when it recovers. " +
                        "pauseAboveMspt: server tick time (ms) that counts as struggling (50 is a full-speed server). " +
                        "minClientFps: in single player, a frame rate below this counts as struggling (0 turns that off). " +
                        "badSecondsToPause / goodSecondsToResume: how long it must stay bad or good before acting.");
                o.addProperty("enabled", enabled);
                o.addProperty("pauseAboveMspt", pauseAboveMspt);
                o.addProperty("resumeBelowMspt", resumeBelowMspt);
                o.addProperty("minClientFps", minClientFps);
                o.addProperty("resumeClientFps", resumeClientFps);
                o.addProperty("badSecondsToPause", badSecondsToPause);
                o.addProperty("goodSecondsToResume", goodSecondsToResume);
                o.addProperty("autoResume", autoResume);
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(o));
            }
            long modified = Files.getLastModifiedTime(path).toMillis();
            if (modified == loadedModified) return;
            JsonObject o = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            enabled = o.has("enabled") ? o.get("enabled").getAsBoolean() : enabled;
            pauseAboveMspt = o.has("pauseAboveMspt") ? o.get("pauseAboveMspt").getAsDouble() : pauseAboveMspt;
            resumeBelowMspt = o.has("resumeBelowMspt") ? o.get("resumeBelowMspt").getAsDouble() : resumeBelowMspt;
            minClientFps = o.has("minClientFps") ? o.get("minClientFps").getAsInt() : minClientFps;
            resumeClientFps = o.has("resumeClientFps") ? o.get("resumeClientFps").getAsInt() : resumeClientFps;
            badSecondsToPause = o.has("badSecondsToPause") ? o.get("badSecondsToPause").getAsInt() : badSecondsToPause;
            goodSecondsToResume = o.has("goodSecondsToResume") ? o.get("goodSecondsToResume").getAsInt() : goodSecondsToResume;
            autoResume = o.has("autoResume") ? o.get("autoResume").getAsBoolean() : autoResume;
            loadedModified = modified;
        } catch (Exception e) {
            PhoenixConflux.LOGGER.warn("[Conflux] could not read chunky_guard.json: {}", e.toString());
            if (loadedModified == -1L) loadedModified = 0L;
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        loadIfChanged();
        if (!enabled || !ChunkyBridge.available()) return;

        double mspt = server.getAverageTickTimeNanos() / 1_000_000.0;
        int fps = server.isSingleplayer() ? clientFps : -1;
        boolean strained = mspt > pauseAboveMspt || (minClientFps > 0 && fps >= 0 && fps < minClientFps);
        boolean calm = mspt < resumeBelowMspt && (minClientFps <= 0 || fps < 0 || fps >= resumeClientFps);

        if (strained) {
            good = 0;
            if (++bad >= badSecondsToPause) {
                bad = 0;
                pauseRunning(server, mspt, fps);
            }
        } else {
            bad = 0;
        }
        if (!PAUSED_BY_US.isEmpty() && autoResume) {
            if (calm) {
                if (++good >= goodSecondsToResume) {
                    good = 0;
                    resumePaused(server);
                }
            } else {
                good = 0;
            }
        }
    }

    private static void pauseRunning(MinecraftServer server, double mspt, int fps) {
        boolean any = false;
        for (var key : server.levelKeys()) {
            String world = key.location().toString();
            if (PAUSED_BY_US.contains(world) || !ChunkyBridge.isRunning(world)) continue;
            if (ChunkyBridge.pause(world)) {
                PAUSED_BY_US.add(world);
                any = true;
            }
        }
        if (any) {
            String why = fps >= 0 && fps < minClientFps ? fps + " frames a second" : String.format("%.0f ms a tick", mspt);
            tell(server, "§6[Conflux] §7Pre-generation paused: the game is struggling (" + why + ")." +
                    (autoResume ? " It carries on by itself when things settle." : " /chunky continue to carry on."));
            PhoenixConflux.LOGGER.info("[Conflux] Paused Chunky ({}): {}", PAUSED_BY_US, why);
        }
    }

    private static void resumePaused(MinecraftServer server) {
        boolean any = false;
        for (String world : new LinkedHashSet<>(PAUSED_BY_US)) {
            if (ChunkyBridge.resume(world)) any = true;
            PAUSED_BY_US.remove(world);
        }
        if (any) tell(server, "§6[Conflux] §7Things have settled: pre-generation carries on.");
    }

    /** Forgets what it paused: the player has taken charge with a Chunky command of their own. */
    public static void releaseAll() {
        PAUSED_BY_US.clear();
    }

    private static void tell(MinecraftServer server, String message) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasPermissions(2)) player.sendSystemMessage(Component.literal(message));
        }
    }
}
