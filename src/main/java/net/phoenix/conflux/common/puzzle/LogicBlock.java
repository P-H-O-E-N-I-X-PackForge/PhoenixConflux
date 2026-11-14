package net.phoenix.conflux.common.puzzle;

import net.minecraft.world.level.block.Block;

/** A piece of a logic board. The block only says which kind of cell it is; the Logic Bench reads the board. */
public class LogicBlock extends Block {

    private final BoardScanner.Cell cell;

    public LogicBlock(Properties properties, BoardScanner.Cell cell) {
        super(properties);
        this.cell = cell;
    }

    public BoardScanner.Cell cell() {
        return cell;
    }
}
