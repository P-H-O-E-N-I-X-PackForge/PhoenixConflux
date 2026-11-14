package net.phoenix.conflux.panoptic;

import net.phoenix.conflux.common.panoptic.PanopticEngineShape;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PanopticEngineShapeTest {

    private static int count(String[][] slices, char c) {
        int n = 0;
        for (String[] slice : slices) for (String row : slice) for (char ch : row.toCharArray()) if (ch == c) n++;
        return n;
    }

    @Test
    void theShapeIsABoxOfTheRightSize() {
        String[][] s = PanopticEngineShape.slices();
        assertEquals(PanopticEngineShape.SIZE, s.length);
        for (String[] slice : s) {
            assertEquals(PanopticEngineShape.HEIGHT, slice.length);
            for (String row : slice) assertEquals(PanopticEngineShape.SIZE, row.length());
        }
    }

    @Test
    void oneControllerOnTheFrontFaceAndHatchSpots() {
        String[][] s = PanopticEngineShape.slices();
        assertEquals(1, count(s, 'H'));
        String[] front = s[s.length - 1];
        int row = PanopticEngineShape.HEIGHT - 1 - PanopticEngineShape.CONTROLLER_Y;
        assertEquals('H', front[row].charAt(PanopticEngineShape.CENTRE));
        assertTrue(count(s, 'E') >= 2);
        assertEquals(1, count(s, 'M'));
        assertEquals(1, count(s, 'D'));
        assertTrue(count(s, 'F') >= 2);
    }

    @Test
    void theTreeAxisStaysClearAboveTheDais() {
        String[][] s = PanopticEngineShape.slices();
        for (int y = PanopticEngineShape.CONTROLLER_Y; y < PanopticEngineShape.HEIGHT; y++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    char ch = s[PanopticEngineShape.CENTRE + dz][PanopticEngineShape.HEIGHT - 1 - y]
                            .charAt(PanopticEngineShape.CENTRE + dx);
                    assertEquals(' ', ch, "axis at y=" + y);
                }
            }
        }
    }

    @Test
    void itIsBigButBuildable() {
        String[][] s = PanopticEngineShape.slices();
        int blocks = 0;
        for (String[] slice : s) for (String row : slice) for (char ch : row.toCharArray()) if (ch != ' ') blocks++;
        assertTrue(blocks > 800, "blocks " + blocks);
        assertTrue(blocks < 4500, "blocks " + blocks);
        System.out.println("Panoptic Engine blocks: " + blocks);
    }
}
