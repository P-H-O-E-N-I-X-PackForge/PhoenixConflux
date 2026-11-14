package net.phoenix.conflux.client.cinema.cutscene;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.phoenix.conflux.PhoenixConflux;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class CutsceneManager extends SimpleJsonResourceReloadListener {

    public static final CutsceneManager INSTANCE = new CutsceneManager();

    private Map<ResourceLocation, CutsceneDefinition> cutscenes = Map.of();

    private CutsceneManager() {
        super(new Gson(), "cutscenes");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsons, ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, CutsceneDefinition> loaded = new HashMap<>();
        jsons.forEach((id, json) -> CutsceneDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> PhoenixConflux.LOGGER.error("Failed to load cutscene {}: {}", id, error))
                .ifPresent(definition -> loaded.put(id, definition)));
        cutscenes = Map.copyOf(loaded);
        PhoenixConflux.LOGGER.info("Loaded {} cutscene(s)", cutscenes.size());
    }

    public Set<ResourceLocation> ids() {
        return cutscenes.keySet();
    }

    public Optional<CutsceneDefinition> get(ResourceLocation id) {
        return Optional.ofNullable(cutscenes.get(id));
    }

    public static boolean play(ResourceLocation id) {
        Optional<CutsceneDefinition> definition = INSTANCE.get(id);
        if (definition.isEmpty() || definition.get().pages().isEmpty()) {
            PhoenixConflux.LOGGER.warn("Tried to play unknown or empty cutscene {}", id);
            return false;
        }
        Minecraft.getInstance().setScreen(new CutsceneScreen(id, definition.get()));
        return true;
    }
}
