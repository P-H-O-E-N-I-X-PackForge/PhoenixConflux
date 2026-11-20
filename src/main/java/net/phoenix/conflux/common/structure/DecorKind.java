package net.phoenix.conflux.common.structure;

/**
 * The small and medium structures of the discipline worlds, besides the towers, compounds, shrines and halls: each with
 * the room it needs and how steep the ground under it may be.
 */
public enum DecorKind {

    CINDER_FORGE("cinder_forge", 12, 10, 12, 4, 3),
    BURNT_GROVE("burnt_grove", 16, 16, 12, 3, 5),
    PHOENIX_NEST("phoenix_nest", 14, 14, 18, 3, 4),
    FUMAROLE_FIELD("fumarole_field", 18, 18, 10, 6, 6),

    ECHO_WELL("echo_well", 8, 8, 8, 34, 2),
    SUNKEN_LIBRARY("sunken_library", 14, 10, 10, 6, 2),
    LISTENING_POST("listening_post", 14, 14, 18, 4, 4),

    GRAVITY_ARCH("gravity_arch", 16, 16, 40, 2, 6),
    VOIDGLASS_OBSERVATORY("voidglass_observatory", 11, 11, 24, 4, 3),
    NULL_GARDEN("null_garden", 16, 16, 26, 2, 6),

    DEAD_FACTORY("dead_factory", 17, 11, 16, 6, 3),
    PYLON_FIELD("pylon_field", 19, 19, 24, 4, 5),
    SILO_BUNKER("silo_bunker", 10, 10, 8, 22, 3),

    SOUL_BRIDGE("soul_bridge", 28, 10, 14, 16, 12),
    SHIFTWARD_GATE("shiftward_gate", 9, 6, 16, 3, 3),
    BONE_AMPHITHEATRE("bone_amphitheatre", 16, 16, 10, 3, 3),

    /** The megastructures: over a hundred blocks across, and rare. */
    PYRE_COLOSSUS("pyre_colossus", 41, 41, 50, 22, 4),
    INVERTED_SPIRE("inverted_spire", 35, 35, 80, 4, 4),
    TUMBLER_VAULT("tumbler_vault", 31, 31, 20, 24, 4),
    ASH_TITAN("ash_titan", 39, 20, 24, 3, 4),
    LISTENING_CATHEDRAL("listening_cathedral", 17, 29, 34, 3, 3),
    MYCELIAL_ARCHIVE("mycelial_archive", 31, 31, 36, 3, 4),
    UNLIT_ATLAS("unlit_atlas", 25, 25, 42, 3, 3),
    FOUNDRY_SPINE("foundry_spine", 48, 16, 32, 3, 4),
    MIRROR_CITADEL("mirror_citadel", 32, 32, 14, 3, 3),
    BREATHING_VAULT("breathing_vault", 27, 27, 28, 6, 4),
    /** One in every discipline, in that discipline's own stone. */
    CONVERGENCE_GATE("convergence_gate", 18, 18, 28, 3, 3),

    /** A tall broken obelisk, in the material of whichever discipline it stands in. */
    LANDMARK("landmark", 8, 8, 42, 3, 5),
    /** A trader's camp: tents, a fire, supplies and a wandering trader. */
    MERCHANT_CAMP("merchant_camp", 9, 9, 8, 2, 3);

    public final String id;
    public final int radiusX;
    public final int radiusZ;
    public final int up;
    public final int down;
    public final int maxSlope;

    DecorKind(String id, int radiusX, int radiusZ, int up, int down, int maxSlope) {
        this.id = id;
        this.radiusX = radiusX;
        this.radiusZ = radiusZ;
        this.up = up;
        this.down = down;
        this.maxSlope = maxSlope;
    }

    /** The discipline this structure belongs to, or null for those that appear in every one. */
    public String theme() {
        return switch (this) {
            case CINDER_FORGE, BURNT_GROVE, PHOENIX_NEST, FUMAROLE_FIELD, PYRE_COLOSSUS, ASH_TITAN -> "phoenix";
            case ECHO_WELL, SUNKEN_LIBRARY, LISTENING_POST, LISTENING_CATHEDRAL, MYCELIAL_ARCHIVE -> "sculk";
            case GRAVITY_ARCH, VOIDGLASS_OBSERVATORY, NULL_GARDEN, INVERTED_SPIRE, UNLIT_ATLAS -> "void";
            case DEAD_FACTORY, PYLON_FIELD, SILO_BUNKER, TUMBLER_VAULT, FOUNDRY_SPINE -> "sealed_a";
            case SOUL_BRIDGE, SHIFTWARD_GATE, BONE_AMPHITHEATRE, MIRROR_CITADEL, BREATHING_VAULT -> "sealed_b";
            default -> null;
        };
    }

    public static DecorKind byId(String id) {
        for (DecorKind kind : values()) if (kind.id.equals(id)) return kind;
        return null;
    }
}
