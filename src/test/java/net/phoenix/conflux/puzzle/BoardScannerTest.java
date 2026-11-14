package net.phoenix.conflux.puzzle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.phoenix.conflux.common.puzzle.BoardScanner;
import net.phoenix.conflux.common.puzzle.LogicPuzzle;
import org.junit.jupiter.api.Test;

class BoardScannerTest {

    private static BoardScanner.Result scan(int inputs, String... rows) {
        return BoardScanner.scan(BoardScanner.parse(rows), inputs);
    }

    private static boolean mentions(BoardScanner.Result result, String text) {
        return result.problems().stream().anyMatch(p -> p.contains(text));
    }

    @Test
    void twoWiresMeetingAtAGateGiveItsTwoOperands() {
        var result = scan(2,
                "A---",
                "...[^]-O",
                "B---");
        assertTrue(result.ok(), result.problems().toString());
        assertArrayEquals(new int[] { 0, 1, 1, 0 }, result.circuit().truthTable());
    }

    @Test
    void aBoardCanSolveAPuzzle() {
        var puzzle = new LogicPuzzle(2, 1, new int[] { 0, 1, 1, 0 }, 1);
        var board = scan(2,
                "A---",
                "...[^]-O",
                "B---");
        assertTrue(puzzle.solvedBy(board.circuit()));
        var wrong = scan(2,
                "A---",
                "...[&]-O",
                "B---");
        assertFalse(puzzle.solvedBy(wrong.circuit()));
    }

    @Test
    void aSourceNextToAGateInputNeedsNoWire() {
        var result = scan(2, "A[&]-O");
        assertTrue(result.ok(), result.problems().toString());
        // one operand, read twice: A AND A
        assertArrayEquals(new int[] { 0, 1, 0, 1 }, result.circuit().truthTable());
    }

    @Test
    void aNotGateInverts() {
        var result = scan(2, "A-[!]-O");
        assertTrue(result.ok(), result.problems().toString());
        assertArrayEquals(new int[] { 1, 0, 1, 0 }, result.circuit().truthTable());
    }

    @Test
    void gatesChainThroughTheirOutputs() {
        // (A AND B), then NOT: NAND
        var result = scan(2,
                "A---",
                "...[&]-[!]-O",
                "B---");
        assertTrue(result.ok(), result.problems().toString());
        assertArrayEquals(new int[] { 1, 1, 1, 0 }, result.circuit().truthTable());
    }

    @Test
    void aGateMissingItsOutputCellIsReported() {
        var result = scan(2, "A-[&-O");
        assertFalse(result.ok());
        assertTrue(mentions(result, "missing"));
    }

    @Test
    void twoSourcesOnOneWireIsAShort() {
        var result = scan(2,
                "A--",
                "B--");
        assertFalse(result.ok());
        assertTrue(mentions(result, "same wire"));
    }

    @Test
    void noOutputPortIsReported() {
        var result = scan(2, "A-[^]-.");
        assertFalse(result.ok());
        assertTrue(mentions(result, "no output port"));
    }

    @Test
    void nothingIntoTheOutputPortIsReported() {
        var result = scan(2, "O");
        assertFalse(result.ok());
        assertTrue(mentions(result, "Nothing is wired"));
    }

    @Test
    void aGateWiredBackIntoItselfIsALoop() {
        var result = scan(2,
                "..---",
                "..[^]-O");
        assertFalse(result.ok());
        assertTrue(mentions(result, "loop"));
    }

    @Test
    void anInputPortBeyondThePuzzleIsNotLive() {
        var result = scan(2, "C-[&]-O");
        assertFalse(result.ok());
        assertTrue(mentions(result, "nothing wired"));
    }

    @Test
    void aGateTakesNoMoreInputsThanItHas() {
        var result = scan(3,
                "A---",
                "B..[!]-O",
                "C---");
        assertFalse(result.ok());
    }
}
