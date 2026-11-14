package net.phoenix.conflux.common.ending;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenix.conflux.common.research.WorldResearchData;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Works out how a team's run ended and reads the words for it from {@code data/phoenixconflux/endings}. */
public final class Endings {

    private Endings() {}

    /** The words for an ending: a title, the five lines of the reborn animatic, and the eulogy pages. */
    public record Text(String title, List<String> animatic, List<String> eulogy) {

        static final Text FALLBACK = new Text("R E B O R N",
                List.of("You were the fire.", "You are the forge.", "Rise.", "R E B O R N", "The Conflux remembers."),
                List.of("The Conflux remembers."));
    }

    /** The ending of a team's run, from the discipline it is in and the first one it gave up. */
    public static Ending resolve(ServerLevel level, UUID team) {
        WorldResearchData data = WorldResearchData.get(level);
        String to = data.disciplineOf(team);
        if (to == null) return Ending.NONE;
        String from = data.abandonedFrom(team);
        return from == null || from.equals(to) ? Ending.allTheWay(to) : new Ending(from, to);
    }

    public static Text text(MinecraftServer server, Ending ending) {
        ResourceLocation file = PhoenixConflux.id("endings/" + ending.id() + ".json");
        try (Reader reader = server.getResourceManager().openAsReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            String title = json.has("title") ? json.get("title").getAsString() : Text.FALLBACK.title();
            List<String> animatic = strings(json, "animatic");
            while (animatic.size() < 5) animatic.add("");
            List<String> eulogy = strings(json, "eulogy");
            if (eulogy.isEmpty()) eulogy.add(Text.FALLBACK.eulogy().get(0));
            return new Text(title, animatic, eulogy);
        } catch (IOException | RuntimeException e) {
            PhoenixConflux.LOGGER.warn("[Conflux] No text for the ending {}: {}", ending.id(), e.getMessage());
            return Text.FALLBACK;
        }
    }

    private static List<String> strings(JsonObject json, String key) {
        List<String> out = new ArrayList<>();
        if (json.has(key)) {
            for (JsonElement e : json.getAsJsonArray(key)) out.add(e.getAsString());
        }
        return out;
    }

    /** The accent colour of a discipline, as 0xRRGGBB. */
    public static int accent(String discipline) {
        if (discipline == null) return 0xE8E0D0;
        return switch (discipline) {
            case "phoenix" -> 0xFFB05A;
            case "sculk" -> 0x6EE8E0;
            case "void" -> 0xC8A0FF;
            case "sealed_a" -> 0xD8D8E8;
            case "sealed_b" -> 0xFF70C8;
            default -> 0xE8E0D0;
        };
    }
}
