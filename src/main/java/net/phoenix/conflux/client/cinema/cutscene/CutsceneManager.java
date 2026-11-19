package net.phoenix.conflux.client.cinema.cutscene;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenix.conflux.cinema.spec.Condition;
import net.phoenix.conflux.network.S2CCutsceneSyncPacket;
import net.phoenix.conflux.network.S2CPlayCutscenePacket;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The cutscenes this client has been sent by the server, and the starting of them. The server owns the cutscenes (they
 * are data, so the server can check what a client says it is doing); the client reads from them what it shows.
 */
public final class CutsceneManager {

    private static final Map<ResourceLocation, CutsceneDefinition> CUTSCENES = new HashMap<>();

    private CutsceneManager() {}

    /**
     * What the server said about the cutscene being played: its token, which of its conditions are true for the player,
     * and whether this is a replay, in which nothing the cutscene does reaches the server.
     */
    public record Session(long token, Set<String> trueConditions, boolean replay) {

        /** A cutscene started on this client alone, such as from a screen: a replay, with every condition false. */
        public static final Session LOCAL = new Session(0L, Set.of(), true);

        /** Whether a condition is true. A cutscene with no condition is always true. */
        public boolean met(Optional<Condition> condition) {
            return condition.isEmpty() || trueConditions.contains(condition.get().key());
        }
    }

    public static void clear() {
        CUTSCENES.clear();
    }

    /** Takes a cutscene from the server, or forgets them all, as the server says. */
    public static void sync(S2CCutsceneSyncPacket msg) {
        if (msg.isReset()) {
            CUTSCENES.clear();
            return;
        }
        try {
            JsonElement json = JsonParser.parseString(msg.json());
            CutsceneDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> PhoenixConflux.LOGGER.error("Could not read the cutscene {}: {}",
                            msg.id(), error))
                    .ifPresent(definition -> CUTSCENES.put(msg.id(), definition));
        } catch (JsonParseException e) {
            PhoenixConflux.LOGGER.error("The cutscene {} is not valid JSON: {}", msg.id(), e.getMessage());
        }
    }

    public static Optional<CutsceneDefinition> get(ResourceLocation id) {
        return Optional.ofNullable(CUTSCENES.get(id));
    }

    public static Set<ResourceLocation> ids() {
        return CUTSCENES.keySet();
    }

    /** Shows the cutscene the server asked for. */
    public static boolean play(S2CPlayCutscenePacket msg) {
        Optional<CutsceneDefinition> definition = get(msg.id());
        if (definition.isEmpty() || definition.get().pages().isEmpty()) {
            PhoenixConflux.LOGGER.warn("The server asked for the cutscene {}, which this client does not have", msg.id());
            return false;
        }
        Session session = new Session(msg.token(), Set.copyOf(msg.trueConditions()), msg.replay());
        Minecraft.getInstance().setScreen(new CutsceneScreen(msg.id(), definition.get(), session));
        return true;
    }

    /** Shows a cutscene from this client alone, as a replay: nothing it does reaches the server. */
    public static boolean playLocal(ResourceLocation id) {
        Optional<CutsceneDefinition> definition = get(id);
        if (definition.isEmpty() || definition.get().pages().isEmpty()) {
            PhoenixConflux.LOGGER.warn("Tried to play unknown or empty cutscene {}", id);
            return false;
        }
        Minecraft.getInstance().setScreen(new CutsceneScreen(id, definition.get(), Session.LOCAL));
        return true;
    }
}
