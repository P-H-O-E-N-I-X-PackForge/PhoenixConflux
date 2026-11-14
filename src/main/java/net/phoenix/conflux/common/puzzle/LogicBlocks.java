package net.phoenix.conflux.common.puzzle;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.tterrag.registrate.util.entry.BlockEntry;

import static net.phoenix.conflux.PhoenixConflux.REGISTRATE;

/** The blocks a Logic Bench board is built from. */
public final class LogicBlocks {

    private LogicBlocks() {}

    static {
        REGISTRATE.creativeModeTab(() -> net.phoenix.conflux.PhoenixConflux.PHOENIX_CREATIVE_TAB);
    }

    private static BlockEntry<LogicBlock> logic(String id, String name, BoardScanner.Cell cell) {
        return REGISTRATE.block(id, p -> new LogicBlock(p, cell))
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .properties(p -> p.strength(2.0f, 6.0f))
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .lang(name)
                .simpleItem()
                .register();
    }

    public static final BlockEntry<LogicBlock> WIRE = logic("logic_wire", "Signal Wire", BoardScanner.Cell.WIRE);
    public static final BlockEntry<LogicBlock> INPUT_A = logic("logic_input_a", "Logic Input A",
            BoardScanner.Cell.IN_A);
    public static final BlockEntry<LogicBlock> INPUT_B = logic("logic_input_b", "Logic Input B",
            BoardScanner.Cell.IN_B);
    public static final BlockEntry<LogicBlock> INPUT_C = logic("logic_input_c", "Logic Input C",
            BoardScanner.Cell.IN_C);
    public static final BlockEntry<LogicBlock> OUTPUT = logic("logic_output", "Logic Output",
            BoardScanner.Cell.OUT);
    public static final BlockEntry<LogicBlock> GATE_IN = logic("logic_gate_in", "Gate Input",
            BoardScanner.Cell.GATE_IN);
    public static final BlockEntry<LogicBlock> GATE_OUT = logic("logic_gate_out", "Gate Output",
            BoardScanner.Cell.GATE_OUT);
    public static final BlockEntry<LogicBlock> NOT = logic("logic_not", "NOT Gate Core", BoardScanner.Cell.NOT);
    public static final BlockEntry<LogicBlock> AND = logic("logic_and", "AND Gate Core", BoardScanner.Cell.AND);
    public static final BlockEntry<LogicBlock> OR = logic("logic_or", "OR Gate Core", BoardScanner.Cell.OR);
    public static final BlockEntry<LogicBlock> XOR = logic("logic_xor", "XOR Gate Core", BoardScanner.Cell.XOR);

    /** Which board cell a block is, or EMPTY for anything that is not a logic block. */
    public static BoardScanner.Cell cellOf(Block block) {
        return block instanceof LogicBlock logic ? logic.cell() : BoardScanner.Cell.EMPTY;
    }

    public static void init() {}
}
