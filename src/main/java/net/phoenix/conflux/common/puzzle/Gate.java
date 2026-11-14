package net.phoenix.conflux.common.puzzle;

/** The parts a logic puzzle is built from. */
public enum Gate {

    NOT(1),
    AND(2),
    OR(2),
    XOR(2);

    private final int inputs;

    Gate(int inputs) {
        this.inputs = inputs;
    }

    public int inputs() {
        return inputs;
    }

    public boolean apply(boolean a, boolean b) {
        return switch (this) {
            case NOT -> !a;
            case AND -> a && b;
            case OR -> a || b;
            case XOR -> a ^ b;
        };
    }
}
