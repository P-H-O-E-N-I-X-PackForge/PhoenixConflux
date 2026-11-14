package net.phoenix.conflux.common.dimension;

import net.minecraft.world.level.Level;

/** Which discipline world a level is, as the short key the client effects (shaders, sky, audio, physics) use. */
public final class DisciplineKey {

    private DisciplineKey() {}

    /** "phoenix", "sculk", "void", "sealed_a", "sealed_b", or "" for any other level. */
    public static String of(Level level) {
        String path = level.dimension().location().getPath();
        String discipline = path.startsWith("conflux/") ? path.substring("conflux/".length()) : path;

        if (discipline.startsWith("phoenix")) return "phoenix";
        if (discipline.startsWith("sculk")) return "sculk";
        if (discipline.startsWith("void")) return "void";
        if (discipline.startsWith("sealed_a")) return "sealed_a";
        if (discipline.startsWith("sealed_b")) return "sealed_b";

        return "";
    }

    /** True inside one of the Conflux discipline dimensions. */
    public static boolean isDiscipline(Level level) {
        return level.dimension().location().toString().startsWith("phoenixconflux:conflux/");
    }
}
