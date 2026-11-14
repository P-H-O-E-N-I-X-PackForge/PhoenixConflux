package net.phoenix.conflux.puzzle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.phoenix.conflux.common.puzzle.Circuit;
import net.phoenix.conflux.common.puzzle.Gate;
import net.phoenix.conflux.common.puzzle.LogicPuzzle;
import org.junit.jupiter.api.Test;

class LogicPuzzleTest {

    private static Circuit xorOfTwo() {
        return new Circuit(2, List.of(new Circuit.Node(Gate.XOR, 0, 1)), new int[] { 2 });
    }

    @Test
    void gatesComputeTheirTruthTables() {
        assertTrue(Gate.NOT.apply(false, false));
        assertFalse(Gate.AND.apply(true, false));
        assertTrue(Gate.OR.apply(true, false));
        assertTrue(Gate.XOR.apply(true, false));
        assertFalse(Gate.XOR.apply(true, true));
    }

    @Test
    void aCircuitEvaluatesEveryInputCombination() {
        assertArrayEquals(new int[] { 0, 1, 1, 0 }, xorOfTwo().truthTable());
    }

    @Test
    void aCircuitMayNotReadASignalThatComesLater() {
        var loop = new Circuit(2, List.of(new Circuit.Node(Gate.AND, 0, 2)), new int[] { 2 });
        assertFalse(loop.isValid());
        var badOutput = new Circuit(2, List.of(), new int[] { 5 });
        assertFalse(badOutput.isValid());
        assertTrue(xorOfTwo().isValid());
    }

    @Test
    void theSameSeedAlwaysMakesTheSamePuzzle() {
        for (int level = 1; level <= 3; level++) {
            assertArrayEquals(LogicPuzzle.generate(1234L, level).table(), LogicPuzzle.generate(1234L, level).table());
        }
    }

    @Test
    void everyPuzzleIsNeitherConstantNorIgnoresAnInput() {
        for (long seed = 0; seed < 300; seed++) {
            for (int level = 1; level <= 3; level++) {
                LogicPuzzle puzzle = LogicPuzzle.generate(seed, level);
                int ones = 0;
                for (int row : puzzle.table()) ones += row & 1;
                assertTrue(ones > 0 && ones < puzzle.table().length, "constant at seed " + seed);
                for (int input = 0; input < puzzle.inputs(); input++) {
                    boolean matters = false;
                    for (int row = 0; row < puzzle.table().length; row++) {
                        if ((puzzle.table()[row] & 1) != (puzzle.table()[row ^ (1 << input)] & 1)) matters = true;
                    }
                    assertTrue(matters, "input " + input + " ignored at seed " + seed);
                }
            }
        }
    }

    @Test
    void harderLevelsHaveMoreInputsAndGates() {
        assertEquals(2, LogicPuzzle.generate(7L, 1).inputs());
        assertEquals(3, LogicPuzzle.generate(7L, 3).inputs());
        assertTrue(LogicPuzzle.generate(7L, 3).par() > LogicPuzzle.generate(7L, 1).par());
    }

    @Test
    void anyCircuitWithTheRightTableSolvesIt() {
        LogicPuzzle xor = new LogicPuzzle(2, 1, new int[] { 0, 1, 1, 0 }, 1);
        assertTrue(xor.solvedBy(xorOfTwo()));
        // a different way to build XOR: (a OR b) AND NOT (a AND b)
        var other = new Circuit(2, List.of(
                new Circuit.Node(Gate.OR, 0, 1),
                new Circuit.Node(Gate.AND, 0, 1),
                new Circuit.Node(Gate.NOT, 3, 0),
                new Circuit.Node(Gate.AND, 2, 4)), new int[] { 5 });
        assertTrue(xor.solvedBy(other));
        var wrong = new Circuit(2, List.of(new Circuit.Node(Gate.OR, 0, 1)), new int[] { 2 });
        assertFalse(xor.solvedBy(wrong));
        assertFalse(xor.solvedBy(null));
    }
}
