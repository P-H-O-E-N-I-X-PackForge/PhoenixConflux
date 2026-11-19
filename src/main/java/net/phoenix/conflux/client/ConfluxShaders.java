package net.phoenix.conflux.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.phoenix.conflux.PhoenixConflux;

import java.io.IOException;
import java.util.function.Consumer;

/** The shaders Conflux owns: the discipline skies, the cinema void and the sealed worlds. */
public final class ConfluxShaders {

    private ConfluxShaders() {}

    public static ShaderInstance NEBULA;

    public static ShaderInstance VOID_GALAXY;

    public static ShaderInstance CINEMA_VOID_GALAXY;

    public static ShaderInstance PHOENIX_SUNFLARE;

    public static ShaderInstance SCULK_ABYSS;

    public static ShaderInstance SEALED_A_INDUSTRIAL;

    public static ShaderInstance SEALED_B_CHAOS;

    public static ShaderInstance VOID_BLACK_HOLE;

    /** The Panoptic tree seen in three dimensions: see fx_tree.fsh. */
    public static ShaderInstance FX_TREE;

    public static void onRegisterShaders(RegisterShadersEvent event) {
        register(event, "phoenixconflux:fx_tree", DefaultVertexFormat.POSITION, s -> FX_TREE = s);
        register(event, "phoenixconflux:phoenix_nebula", DefaultVertexFormat.POSITION, s -> NEBULA = s);
        register(event, "phoenixconflux:void_galaxy", DefaultVertexFormat.POSITION, s -> VOID_GALAXY = s);
        register(event, "phoenixconflux:cinema_void_galaxy", DefaultVertexFormat.POSITION, s -> CINEMA_VOID_GALAXY = s);
        register(event, "phoenixconflux:phoenix_sunflare", DefaultVertexFormat.POSITION, s -> PHOENIX_SUNFLARE = s);
        register(event, "phoenixconflux:sculk_abyss", DefaultVertexFormat.POSITION, s -> SCULK_ABYSS = s);
        register(event, "phoenixconflux:sealed_a_industrial", DefaultVertexFormat.POSITION, s -> SEALED_A_INDUSTRIAL = s);
        register(event, "phoenixconflux:sealed_b_chaos", DefaultVertexFormat.POSITION, s -> SEALED_B_CHAOS = s);
        register(event, "phoenixconflux:void_black_hole", DefaultVertexFormat.POSITION, s -> VOID_BLACK_HOLE = s);
    }

    private static void register(RegisterShadersEvent event, String name, VertexFormat format,
                                 Consumer<ShaderInstance> onLoad) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), name, format), onLoad);
        } catch (IOException e) {
            PhoenixConflux.LOGGER.error("[Conflux] Failed to register shader '{}': {}", name, e.getMessage());
        }
    }
}
