package net.phoenix.conflux.common.puzzle;

import net.minecraft.core.BlockPos;

import org.jetbrains.annotations.Nullable;

/**
 * Where a board's cells are in the world, worked out from its ports so it does not matter which way the bench faces.
 * Input A is on row 1 and B on row 3 of the west edge, and the output is on row 3 of the east edge.
 */
public record BoardGeometry(BlockPos start, BlockPos rowStep, BlockPos columnStep) {

    public static final int ROWS = 7;
    public static final int COLS = 9;

    /** The geometry for these three port positions, or null if they are not laid out like a board. */
    @Nullable
    public static BoardGeometry fromPorts(BlockPos a, BlockPos b, BlockPos out) {
        BlockPos ab = b.subtract(a);
        BlockPos bo = out.subtract(b);
        if (!divisible(ab, 2) || !divisible(bo, COLS - 1)) return null;
        BlockPos rowStep = new BlockPos(ab.getX() / 2, ab.getY() / 2, ab.getZ() / 2);
        BlockPos columnStep = new BlockPos(bo.getX() / (COLS - 1), bo.getY() / (COLS - 1), bo.getZ() / (COLS - 1));
        if (!isUnit(rowStep) || !isUnit(columnStep)) return null;
        int dot = rowStep.getX() * columnStep.getX() + rowStep.getY() * columnStep.getY() +
                rowStep.getZ() * columnStep.getZ();
        if (dot != 0) return null;
        return new BoardGeometry(a.subtract(rowStep), rowStep, columnStep);
    }

    /** The world position of a board cell. */
    public BlockPos at(int row, int col) {
        return start.offset(rowStep.getX() * row + columnStep.getX() * col,
                rowStep.getY() * row + columnStep.getY() * col,
                rowStep.getZ() * row + columnStep.getZ() * col);
    }

    private static boolean divisible(BlockPos v, int by) {
        return v.getX() % by == 0 && v.getY() % by == 0 && v.getZ() % by == 0;
    }

    private static boolean isUnit(BlockPos v) {
        return Math.abs(v.getX()) + Math.abs(v.getY()) + Math.abs(v.getZ()) == 1;
    }
}
