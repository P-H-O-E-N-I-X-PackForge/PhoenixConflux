package net.phoenix.conflux.common.structure;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.phoenix.conflux.PhoenixConflux;

public final class ConfluxStructures {

    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister
            .create(Registries.STRUCTURE_TYPE, PhoenixConflux.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister
            .create(Registries.STRUCTURE_PIECE, PhoenixConflux.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<ConfluxStructure>> CONFLUX = TYPES.register(
            "conflux_structure",
            () -> (StructureType<ConfluxStructure>) () -> ConfluxStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("conflux_piece",
            () -> (StructurePieceType) ConfluxPiece::new);

    public static final DeferredHolder<StructureType<?>, StructureType<GiantTreeStructure>> GIANT_TREE = TYPES
            .register("conflux_giant_tree", () -> (StructureType<GiantTreeStructure>) () -> GiantTreeStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> GIANT_TREE_PIECE = PIECES
            .register("conflux_giant_tree_piece", () -> (StructurePieceType) GiantTreePiece::new);

    public static final DeferredHolder<StructureType<?>, StructureType<DecorStructure>> DECOR = TYPES
            .register("conflux_decor", () -> (StructureType<DecorStructure>) () -> DecorStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> DECOR_PIECE = PIECES
            .register("conflux_decor_piece", () -> (StructurePieceType) DecorPiece::new);

    private ConfluxStructures() {}

    public static void init(IEventBus modBus) {
        TYPES.register(modBus);
        PIECES.register(modBus);
    }
}
