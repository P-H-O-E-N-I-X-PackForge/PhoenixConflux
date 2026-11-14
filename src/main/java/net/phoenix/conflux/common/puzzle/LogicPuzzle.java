package net.phoenix.conflux.common.puzzle;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A target truth table. Any circuit that produces it solves the puzzle, not only the one it was made from. */
public record LogicPuzzle(int inputs, int outputs, int[] table, int par) {

    private static final int MAX_TRIES = 400;

    /** True if the circuit has the right shape and gives this puzzle's output for every input combination. */
    public boolean solvedBy(Circuit circuit) {
        if (circuit == null || !circuit.isValid()) return false;
        if (circuit.inputs() != inputs || circuit.outputs().length != outputs) return false;
        for (int in = 0; in < table.length; in++) {
            if (circuit.evaluate(in) != table[in]) return false;
        }
        return true;
    }

    /**
     * A puzzle for a seed. Higher difficulty means more inputs and more gates. The same seed and difficulty always give
     * the same puzzle, and the table is never constant and always depends on every input.
     */
    public static LogicPuzzle generate(long seed, int difficulty) {
        int level = Math.max(1, Math.min(3, difficulty));
        int inputs = level == 1 ? 2 : 3;
        int gateCount = 2 + level;
        Random random = new Random(seed * 0x9E3779B97F4A7C15L + level);
        for (int attempt = 0; attempt < MAX_TRIES; attempt++) {
            Circuit circuit = randomCircuit(random, inputs, gateCount);
            if (isInteresting(circuit)) return new LogicPuzzle(inputs, 1, circuit.truthTable(), gateCount);
        }
        return fallback(inputs);
    }

    private static Circuit randomCircuit(Random random, int inputs, int gateCount) {
        List<Circuit.Node> gates = new ArrayList<>();
        Gate[] kinds = Gate.values();
        for (int i = 0; i < gateCount; i++) {
            int limit = inputs + i;
            Gate gate = kinds[random.nextInt(kinds.length)];
            int a = limit - 1 - random.nextInt(Math.min(limit, 3));
            int b = random.nextInt(limit);
            if (b == a && gate.inputs() == 2) b = (b + 1) % limit;
            gates.add(new Circuit.Node(gate, a, b));
        }
        return new Circuit(inputs, gates, new int[] { inputs + gateCount - 1 });
    }

    private static boolean isInteresting(Circuit circuit) {
        int[] table = circuit.truthTable();
        boolean anyOne = false;
        boolean anyZero = false;
        for (int row : table) {
            if ((row & 1) != 0) anyOne = true;
            else anyZero = true;
        }
        if (!anyOne || !anyZero) return false;
        for (int input = 0; input < circuit.inputs(); input++) {
            boolean matters = false;
            for (int row = 0; row < table.length; row++) {
                if ((table[row] & 1) != (table[row ^ (1 << input)] & 1)) {
                    matters = true;
                    break;
                }
            }
            if (!matters) return false;
        }
        return true;
    }

    private static LogicPuzzle fallback(int inputs) {
        int[] table = new int[1 << inputs];
        for (int row = 0; row < table.length; row++) table[row] = Integer.bitCount(row) & 1;
        return new LogicPuzzle(inputs, 1, table, inputs - 1);
    }
}
