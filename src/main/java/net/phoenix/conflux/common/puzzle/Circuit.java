package net.phoenix.conflux.common.puzzle;

import java.util.List;

/**
 * A netlist: {@code inputs} input signals, then gates. Signal {@code i} is input {@code i} when {@code i < inputs},
 * otherwise the output of gate {@code i - inputs}. A gate may only read signals that come before it, so a circuit
 * can never loop. Each output names the signal it reads.
 */
public record Circuit(int inputs, List<Node> gates, int[] outputs) {

    /** A gate and the signals it reads; {@code b} is ignored for one-input gates. */
    public record Node(Gate gate, int a, int b) {}

    public boolean isValid() {
        if (inputs < 1 || inputs > 4 || outputs.length == 0) return false;
        for (int i = 0; i < gates.size(); i++) {
            Node n = gates.get(i);
            int limit = inputs + i;
            if (n.a() < 0 || n.a() >= limit) return false;
            if (n.gate().inputs() == 2 && (n.b() < 0 || n.b() >= limit)) return false;
        }
        for (int out : outputs) {
            if (out < 0 || out >= inputs + gates.size()) return false;
        }
        return true;
    }

    /** The output bits for one input combination: bit {@code i} of {@code in} is input {@code i}. */
    public int evaluate(int in) {
        boolean[] signal = new boolean[inputs + gates.size()];
        for (int i = 0; i < inputs; i++) signal[i] = ((in >> i) & 1) != 0;
        for (int i = 0; i < gates.size(); i++) {
            Node n = gates.get(i);
            signal[inputs + i] = n.gate().apply(signal[n.a()], n.gate().inputs() == 2 && signal[n.b()]);
        }
        int result = 0;
        for (int i = 0; i < outputs.length; i++) {
            if (signal[outputs[i]]) result |= 1 << i;
        }
        return result;
    }

    /** One truth-table row per input combination, each row the output bits. */
    public int[] truthTable() {
        int[] table = new int[1 << inputs];
        for (int in = 0; in < table.length; in++) table[in] = evaluate(in);
        return table;
    }
}
