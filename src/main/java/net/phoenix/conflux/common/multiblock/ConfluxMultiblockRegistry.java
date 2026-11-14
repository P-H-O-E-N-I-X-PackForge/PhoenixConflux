package net.phoenix.conflux.common.multiblock;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.multiblock.Predicates;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.registry.registrate.entry.MachineEntry;
import com.gregtechceu.gtceu.common.data.GTBlocks;

import net.minecraft.network.chat.Component;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenix.conflux.common.hatch.ConfluxPartAbility;
import net.phoenix.conflux.common.panoptic.PanopticEngineMachine;
import net.phoenix.conflux.common.panoptic.PanopticEngineShape;
import net.phoenix.conflux.common.puzzle.LogicBenchMachine;
import net.phoenix.conflux.common.puzzle.LogicBlocks;

import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;
import static net.phoenix.conflux.PhoenixConflux.REGISTRATE;

public final class ConfluxMultiblockRegistry {

    static {
        REGISTRATE.creativeModeTab(() -> PhoenixConflux.PHOENIX_CREATIVE_TAB);
    }

    public static final MachineEntry<MultiblockMachineDefinition> RESONANCE_WEB = REGISTRATE
            .multiblock("conflux_resonance_web", ConfluxResonanceWeb::new)
            .recipeType(com.gregtechceu.gtceu.common.data.GTRecipeTypes.DUMMY_RECIPES)
            .langValue("Conflux Resonance Web")
            .tier(GTValues.UV)
            .rotationState(RotationState.NON_Y_AXIS)
            .tooltips(
                    Component.literal("§bPassive all-type data generator.§r"),
                    Component.literal("Scans nearby Conflux pipes and scales output with network size."),
                    Component.literal("Sends its data out through a Conflux Data Output Hatch."),
                    Component.literal("§eDiversity bonus: +25% per distinct pipe type in range.§r"),
                    Component.literal("§7Scan radius: 24 blocks every 5 seconds.§r"))
            .appearanceBlock(GTBlocks.CASING_HSSE_STURDY)

            .pattern(def -> MultiblockPatternBuilder.start()

                    .slice("CCCCCCCCC", "C       C", "C       C", "C       C", "CCCCCCCCC")

                    .slice("CCCCCCCCC", "C       C", "C G   G C", "C       C", "CCCCCCCCC")

                    .slice("CCCCCCCCC", "C  G G  C", "C G   G C", "C  G G  C", "CCCCCCCCC")

                    .slice("CCCCCCCCC", "C       C", "CGG   GGC", "C       C", "CCCCCCCCC")

                    .slice("CCCECCCCC", "C       C", "CGGGEGGGC", "C       C", "CCCECCCCC")

                    .slice("CCCCCCCCC", "C       C", "CGGHCGGGC", "C       C", "CCCCCCCCC")

                    .slice("CCCCCCCCC", "C  G G  C", "C G   G C", "C  G G  C", "CCCCCCCCC")

                    .slice("CCCCCCCCC", "C       C", "C G   G C", "C       C", "CCCCCCCCC")

                    .slice("CCCCCCCCC", "C       C", "C  CMC  C", "C       C", "CCCCCCCCC")
                    .where('H', controller(def))
                    .where('C', blocks(GTBlocks.CASING_HSSE_STURDY.get()))
                    .where('G', blocks(GTBlocks.CASING_HSSE_STURDY.get())
                            .or(blocks(GTBlocks.CASING_LAMINATED_GLASS.get())))
                    .where('E', blocks(GTBlocks.CASING_HSSE_STURDY.get())
                            .or(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(6)))
                    .where('M', blocks(GTBlocks.CASING_HSSE_STURDY.get())
                            .or(abilities(PartAbility.MAINTENANCE).setMinGlobalLimited(1))
                            .or(abilities(ConfluxPartAbility.CONFLUX_DATA_OUTPUT)
                                    .setMinGlobalLimited(1)
                                    .setMaxGlobalLimited(1)))
                    .where(' ', Predicates.air())
                    .build())
            .workableCasingModel(
                    com.gregtechceu.gtceu.GTCEu.id("block/casings/solid/machine_casing_sturdy_hsse"),
                    PhoenixConflux.id("block/multiblock/conflux_resonance_web"))
            .register();

    public static final MachineEntry<MultiblockMachineDefinition> HARMONIC_LENS = REGISTRATE
            .multiblock("conflux_harmonic_lens", ConfluxHarmonicLens::new)
            .recipeType(com.gregtechceu.gtceu.common.data.GTRecipeTypes.DUMMY_RECIPES)
            .langValue("Conflux Harmonic Lens")
            .tier(GTValues.ZPM)
            .rotationState(RotationState.NON_Y_AXIS)
            .tooltips(
                    Component.literal("§bConflux data type transmuter.§r"),
                    Component.literal("Converts one Conflux data type to another at 70% base efficiency."),
                    Component.literal("Takes data from a Conflux Data Input Hatch and sends it to an Output Hatch."),
                    Component.literal("§eNearby researchers increase conversion efficiency (+0.5% / 50 nodes).§r"),
                    Component.literal("§7Screwdriver: cycle types. Shift+Screwdriver: cycle input type.§r"))
            .appearanceBlock(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST)

            .pattern(def -> MultiblockPatternBuilder.start()

                    .slice("XXX", "XHX", "XXX")

                    .slice("XXX", "XSX", "XXX")

                    .slice("XEX", "X X", "XEX")

                    .slice("XXX", "X X", "XXX")

                    .slice("XEX", "X X", "XEX")

                    .slice("XXX", "XMX", "XXX")

                    .slice("XXX", "XXX", "XXX")
                    .where('H', controller(def))
                    .where('X', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get()))
                    .where('E', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                            .or(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(4))
                            .or(abilities(ConfluxPartAbility.CONFLUX_DATA_OUTPUT)
                                    .setMinGlobalLimited(1)
                                    .setMaxGlobalLimited(1)))
                    .where('S', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                            .or(abilities(ConfluxPartAbility.CONFLUX_DATA_INPUT)
                                    .setMinGlobalLimited(1)
                                    .setMaxGlobalLimited(1)))
                    .where('M', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                            .or(abilities(PartAbility.MAINTENANCE).setMinGlobalLimited(1)))
                    .where(' ', Predicates.air())
                    .build())
            .workableCasingModel(
                    com.gregtechceu.gtceu.GTCEu.id("block/casings/solid/machine_casing_robust_tungstensteel"),
                    PhoenixConflux.id("block/multiblock/conflux_harmonic_lens"))
            .register();

    public static final MachineEntry<MultiblockMachineDefinition> PANOPTIC_ENGINE = REGISTRATE
            .multiblock("conflux_panoptic_engine",
                    PanopticEngineMachine::new)
            .recipeType(com.gregtechceu.gtceu.common.data.GTRecipeTypes.DUMMY_RECIPES)
            .langValue("Panoptic Engine")
            .tier(GTValues.UHV)
            .rotationState(RotationState.NON_Y_AXIS)
            .tooltips(
                    Component.literal("§bThe engine that sees everything, including whoever is using it.§r"),
                    Component.literal(
                            "Its puzzle is built from your own research and is different for each discipline."),
                    Component.literal(
                            "Rings stand around a stepped platform, and a tree grows from its heart as the puzzle is solved."),
                    Component.literal("§7Progress belongs to your team and survives the machine being rebuilt.§r"),
                    Component.literal("§eOnce complete, its tree sheds leaves of your discipline into an output bus.§r"),
                    Component.literal("§eOr, in power mode, it floods an output energy hatch with power.§r"),
                    Component.literal("§7Shift + right-click it holding 8 of your leaves to change mode.§r"))
            .appearanceBlock(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST)
            .pattern(def -> {
                String[][] slices = PanopticEngineShape.slices();
                MultiblockPatternBuilder b = MultiblockPatternBuilder.start();
                for (String[] slice : slices) b = b.slice(slice);
                return b.where('H', controller(def))
                        .where('C', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get()))
                        .where('G', blocks(GTBlocks.CASING_LAMINATED_GLASS.get()))
                        .where('E', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                                .or(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1)
                                        .setMaxGlobalLimited(4)))
                        .where('M', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                                .or(abilities(PartAbility.MAINTENANCE).setMinGlobalLimited(1)))
                        .where('D', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                                .or(abilities(ConfluxPartAbility.CONFLUX_DATA_INPUT)
                                        .setMinGlobalLimited(1).setMaxGlobalLimited(1)))
                        .where('F', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                                .or(abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(6))
                                .or(abilities(PartAbility.EXPORT_ITEMS).setMaxGlobalLimited(2))
                                .or(abilities(PartAbility.OUTPUT_ENERGY).setMaxGlobalLimited(2)))
                        .where(' ', Predicates.any())
                        .build();
            })

            .modelProperty(com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties.RECIPE_LOGIC_STATUS,
                    com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic.Status.IDLE)
            .model(com.gregtechceu.gtceu.common.data.models.GTMachineModels.createWorkableCasingMachineModel(
                    com.gregtechceu.gtceu.GTCEu.id("block/casings/solid/machine_casing_robust_tungstensteel"),
                    PhoenixConflux.id("block/multiblock/conflux_panoptic_engine")))
            .register();

    /** The board is 7 rows by 9 columns on the top layer: inputs A, B, C on the west edge, the output on the east. */
    public static final MachineEntry<MultiblockMachineDefinition> LOGIC_BENCH = REGISTRATE
            .multiblock("logic_bench", LogicBenchMachine::new)
            .recipeType(com.gregtechceu.gtceu.common.data.GTRecipeTypes.DUMMY_RECIPES)
            .langValue("Logic Bench")
            .tier(GTValues.ZPM)
            .rotationState(RotationState.NON_Y_AXIS)
            .tooltips(
                    Component.literal("§bResearch by circuit instead of by computation.§r"),
                    Component.literal("Put a data stick, orb or module and the item to research in an input bus."),
                    Component.literal("The Bench asks for a truth table: build a circuit on its board that gives it."),
                    Component.literal("Gates are three blocks in a row: a Gate Input, a core, a Gate Output."),
                    Component.literal("Wire with Signal Wire. Signals run from the A, B, C ports to the Output port."),
                    Component.literal("§7Once solved, the research is written to the data item.§r"))
            .appearanceBlock(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST)
            .pattern(def -> MultiblockPatternBuilder.start()
                    .slice("FFFFFFFFFFF", "XXXXXXXXXXX")
                    .slice("F.........F", "XXXXXXXXXXX")
                    .slice("Fa........F", "XXXXXXXXXXX")
                    .slice("F.........F", "XXXXXXXXXXX")
                    .slice("Fb.......oF", "XXXXXXXXXXX")
                    .slice("F.........F", "XXXXXXXXXXX")
                    .slice("Fc........F", "XXXXXXXXXXX")
                    .slice("F.........F", "XXXXXXXXXXX")
                    .slice("FFFFFFFFFFF", "XXEIXHXUMXX")
                    .where('H', controller(def))
                    .where('X', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get()))
                    .where('F', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get()))
                    .where('E', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                            .or(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2)))
                    .where('I', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                            .or(abilities(PartAbility.IMPORT_ITEMS).setMinGlobalLimited(1).setMaxGlobalLimited(2)))
                    .where('U', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                            .or(abilities(PartAbility.EXPORT_ITEMS).setMinGlobalLimited(1).setMaxGlobalLimited(2)))
                    .where('M', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get())
                            .or(abilities(PartAbility.MAINTENANCE).setMinGlobalLimited(1)))
                    .where('a', blocks(LogicBlocks.INPUT_A.get()))
                    .where('b', blocks(LogicBlocks.INPUT_B.get()))
                    .where('c', blocks(LogicBlocks.INPUT_C.get()))
                    .where('o', blocks(LogicBlocks.OUTPUT.get()))
                    .where('.', Predicates.any())
                    .build())
            .workableCasingModel(
                    com.gregtechceu.gtceu.GTCEu.id("block/casings/solid/machine_casing_robust_tungstensteel"),
                    PhoenixConflux.id("block/multiblock/logic_bench"))
            .register();

    public static void init() {}

    private ConfluxMultiblockRegistry() {}
}
