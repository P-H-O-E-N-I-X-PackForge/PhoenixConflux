package net.phoenix.conflux.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.BlockPos;

import net.phoenix.conflux.common.puzzle.BoardGeometry;
import org.junit.jupiter.api.Test;

class BoardGeometryTest {

    /** Ports as the bench pattern places them, for a board whose columns run along (cx, cz) and rows along (rx, rz). */
    private static BoardGeometry build(BlockPos origin, int rx, int rz, int cx, int cz) {
        BlockPos a = origin.offset(rx * 1, 0, rz * 1);
        BlockPos b = origin.offset(rx * 3, 0, rz * 3);
        BlockPos out = origin.offset(rx * 3 + cx * 8, 0, rz * 3 + cz * 8);
        return BoardGeometry.fromPorts(a, b, out);
    }

    @Test
    void everyCellIsFoundWhicheverWayTheBoardFaces() {
        BlockPos origin = new BlockPos(100, 64, -40);
        int[][] axes = { { 0, 1 }, { 0, -1 }, { 1, 0 }, { -1, 0 } };
        for (int[] row : axes) {
            for (int[] col : axes) {
                if (row[0] * col[0] + row[1] * col[1] != 0) continue; // must be perpendicular
                BoardGeometry g = build(origin, row[0], row[1], col[0], col[1]);
                assertNotNull(g);
                assertEquals(origin, g.at(0, 0));
                assertEquals(origin.offset(row[0] * 1, 0, row[1] * 1), g.at(1, 0));
                assertEquals(origin.offset(row[0] * 3 + col[0] * 8, 0, row[1] * 3 + col[1] * 8), g.at(3, 8));
                assertEquals(origin.offset(row[0] * 6 + col[0] * 8, 0, row[1] * 6 + col[1] * 8), g.at(6, 8));
            }
        }
    }

    @Test
    void portsThatAreNotABoardAreRefused() {
        BlockPos o = BlockPos.ZERO;
        // B is not two steps from A along one axis
        assertNull(BoardGeometry.fromPorts(o.offset(0, 0, 1), o.offset(1, 0, 4), o.offset(8, 0, 4)));
        // the output is not eight columns on
        assertNull(BoardGeometry.fromPorts(o.offset(0, 0, 1), o.offset(0, 0, 3), o.offset(5, 0, 3)));
        // rows and columns along the same axis
        assertNull(BoardGeometry.fromPorts(o.offset(0, 0, 1), o.offset(0, 0, 3), o.offset(0, 0, 3 + 8)));
    }
}
