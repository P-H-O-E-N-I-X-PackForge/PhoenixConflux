package net.phoenix.conflux.common.puzzle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads a flat board of cells into a {@link Circuit}. Signals flow west to east: input ports sit on the west edge,
 * the output port on the east. A gate is three cells in a row, gate-in, gate core, gate-out, and wires carry a signal
 * between a source (an input port or a gate-out) and the cells that read it.
 *
 * <p>
 * The board is {@code grid[row][col]}. This class knows nothing about blocks, so it can be tested on its own.
 */
public final class BoardScanner {

    /** What a board cell holds. */
    public enum Cell {

        EMPTY,
        WIRE,
        IN_A,
        IN_B,
        IN_C,
        OUT,
        GATE_IN,
        GATE_OUT,
        NOT,
        AND,
        OR,
        XOR;

        boolean isCore() {
            return this == NOT || this == AND || this == OR || this == XOR;
        }

        Gate gate() {
            return switch (this) {
                case NOT -> Gate.NOT;
                case AND -> Gate.AND;
                case OR -> Gate.OR;
                case XOR -> Gate.XOR;
                default -> null;
            };
        }

        int inputIndex() {
            return switch (this) {
                case IN_A -> 0;
                case IN_B -> 1;
                case IN_C -> 2;
                default -> -1;
            };
        }
    }

    /** What the scan found: a circuit, or the reasons there is none. */
    public record Result(Circuit circuit, List<String> problems) {

        public boolean ok() {
            return circuit != null;
        }
    }

    // neighbour offsets: north (row-1), west (col-1), south (row+1), east (col+1)
    private static final int[][] N = { { -1, 0 }, { 0, -1 }, { 1, 0 }, { 0, 1 } };
    private static final int NORTH = 0;
    private static final int WEST = 1;
    private static final int SOUTH = 2;
    private static final int EAST = 3;

    private final Cell[][] grid;
    private final int rows;
    private final int cols;
    private final int inputs;
    private final List<String> problems = new ArrayList<>();

    private BoardScanner(Cell[][] grid, int inputs) {
        this.grid = grid;
        this.rows = grid.length;
        this.cols = rows == 0 ? 0 : grid[0].length;
        this.inputs = inputs;
    }

    /** Scan a board that uses the first {@code inputs} input ports. */
    public static Result scan(Cell[][] grid, int inputs) {
        return new BoardScanner(grid, inputs).run();
    }

    private Cell at(int r, int c) {
        return r < 0 || c < 0 || r >= rows || c >= cols ? Cell.EMPTY : grid[r][c];
    }

    // A signal is a source: an input port ("in:k"), or a gate's output ("gate:r,c").
    private static String inSignal(int index) {
        return "in:" + index;
    }

    private static String gateSignal(int r, int c) {
        return "gate:" + r + "," + c;
    }

    /** The signal a source cell puts out, or null if the cell is not a live source. */
    private String sourceAt(int r, int c) {
        Cell cell = at(r, c);
        int index = cell.inputIndex();
        if (index >= 0) return index < inputs ? inSignal(index) : null;
        if (cell == Cell.GATE_OUT) return gateSignal(r, c - 1);
        return null;
    }

    /** True if the source at (r, c) puts its signal out through the neighbour in direction d. */
    private boolean sourceFaces(int r, int c, int d) {
        Cell cell = at(r, c);
        if (cell.inputIndex() >= 0) return true;
        if (cell == Cell.GATE_OUT) return d != WEST;
        return false;
    }

    /** True if the reader at (r, c) takes a signal in through the neighbour in direction d. */
    private boolean readerFaces(int r, int c, int d) {
        Cell cell = at(r, c);
        if (cell == Cell.GATE_IN || cell == Cell.OUT) return d != EAST;
        return false;
    }

    private Result run() {
        // 1. wires: connected components of wire cells
        int[][] net = new int[rows][cols];
        for (int[] row : net) java.util.Arrays.fill(row, -1);
        int nets = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] != Cell.WIRE || net[r][c] >= 0) continue;
                flood(net, r, c, nets++);
            }
        }

        // 2. each net's driver: the sources touching it
        List<Set<String>> drivers = new ArrayList<>();
        for (int i = 0; i < nets; i++) drivers.add(new HashSet<>());
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                String signal = sourceAt(r, c);
                if (signal == null) continue;
                for (int d = 0; d < 4; d++) {
                    if (!sourceFaces(r, c, d)) continue;
                    int nr = r + N[d][0];
                    int nc = c + N[d][1];
                    if (at(nr, nc) == Cell.WIRE) drivers.get(net[nr][nc]).add(signal);
                }
            }
        }
        for (Set<String> set : drivers) {
            if (set.size() > 1) problems.add("Two outputs are wired into the same wire.");
        }

        // 3. gates: every core needs its gate-in on the west and gate-out on the east
        Map<String, Circuit.Node> pending = new HashMap<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Cell cell = grid[r][c];
                if (!cell.isCore()) continue;
                if (at(r, c - 1) != Cell.GATE_IN || at(r, c + 1) != Cell.GATE_OUT) {
                    problems.add("A " + cell + " gate is missing its input or output cell.");
                    continue;
                }
                List<String> reads = readers(r, c - 1, net, drivers);
                Gate gate = cell.gate();
                if (reads.isEmpty()) {
                    problems.add("A " + cell + " gate has nothing wired into it.");
                    continue;
                }
                if (reads.size() > gate.inputs()) {
                    problems.add("A " + cell + " gate has more wires in than it takes.");
                    continue;
                }
                String a = reads.get(0);
                String b = reads.size() > 1 ? reads.get(1) : a;
                pending.put(gateSignal(r, c), new Circuit.Node(gate, 0, 0));
                gateReads.put(gateSignal(r, c), new String[] { a, b });
            }
        }

        // 4. the output port
        int outRow = -1;
        int outCol = -1;
        for (int r = 0; r < rows && outRow < 0; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == Cell.OUT) {
                    outRow = r;
                    outCol = c;
                    break;
                }
            }
        }
        if (outRow < 0) problems.add("There is no output port on the board.");
        String outSignal = null;
        if (outRow >= 0) {
            List<String> reads = readers(outRow, outCol, net, drivers);
            if (reads.isEmpty()) problems.add("Nothing is wired into the output port.");
            else if (reads.size() > 1) problems.add("More than one wire is going into the output port.");
            else outSignal = reads.get(0);
        }
        if (!problems.isEmpty() || outSignal == null) return new Result(null, List.copyOf(problems));

        // 5. order the gates that matter, from the output back, so each reads only earlier signals
        List<String> order = new ArrayList<>();
        Set<String> visiting = new HashSet<>();
        Set<String> done = new HashSet<>();
        if (!visit(outSignal, order, visiting, done)) {
            problems.add("The gates are wired in a loop.");
            return new Result(null, List.copyOf(problems));
        }
        if (!problems.isEmpty()) return new Result(null, List.copyOf(problems));

        Map<String, Integer> id = new HashMap<>();
        for (int i = 0; i < inputs; i++) id.put(inSignal(i), i);
        List<Circuit.Node> nodes = new ArrayList<>();
        for (String signal : order) {
            Circuit.Node proto = pending.get(signal);
            String[] reads = gateReads.get(signal);
            id.put(signal, inputs + nodes.size());
            nodes.add(new Circuit.Node(proto.gate(), id.get(reads[0]), id.get(reads[1])));
        }
        Circuit circuit = new Circuit(inputs, nodes, new int[] { id.get(outSignal) });
        return circuit.isValid() ? new Result(circuit, List.of()) :
                new Result(null, List.of("The board does not make a valid circuit."));
    }

    private final Map<String, String[]> gateReads = new HashMap<>();

    private boolean visit(String signal, List<String> order, Set<String> visiting, Set<String> done) {
        if (signal.startsWith("in:") || done.contains(signal)) return true;
        if (!gateReads.containsKey(signal)) {
            problems.add("A wire leads to a gate that is not built properly.");
            return true;
        }
        if (!visiting.add(signal)) return false;
        for (String read : gateReads.get(signal)) {
            if (!visit(read, order, visiting, done)) return false;
        }
        visiting.remove(signal);
        done.add(signal);
        order.add(signal);
        return true;
    }

    /** The distinct signals that reach the reader cell at (r, c), in north, west, south order. */
    private List<String> readers(int r, int c, int[][] net, List<Set<String>> drivers) {
        List<String> out = new ArrayList<>();
        for (int d : new int[] { NORTH, WEST, SOUTH }) {
            int nr = r + N[d][0];
            int nc = c + N[d][1];
            if (!readerFaces(r, c, d)) continue;
            String signal = null;
            Cell neighbour = at(nr, nc);
            if (neighbour == Cell.WIRE) {
                Set<String> set = drivers.get(net[nr][nc]);
                if (set.size() == 1) signal = set.iterator().next();
            } else if (sourceAt(nr, nc) != null && sourceFaces(nr, nc, opposite(d))) {
                signal = sourceAt(nr, nc);
            }
            if (signal != null && !out.contains(signal)) out.add(signal);
        }
        return out;
    }

    private static int opposite(int d) {
        return (d + 2) % 4;
    }

    private void flood(int[][] net, int r0, int c0, int id) {
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        queue.add(new int[] { r0, c0 });
        net[r0][c0] = id;
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            for (int[] d : N) {
                int r = cur[0] + d[0];
                int c = cur[1] + d[1];
                if (r < 0 || c < 0 || r >= rows || c >= cols) continue;
                if (grid[r][c] == Cell.WIRE && net[r][c] < 0) {
                    net[r][c] = id;
                    queue.add(new int[] { r, c });
                }
            }
        }
    }

    /** Parse a test board: '.' empty, '-' wire, A B C ports, O output, '[' ']' gate ends, ! & | ^ NOT AND OR XOR. */
    public static Cell[][] parse(String... lines) {
        int width = 0;
        for (String line : lines) width = Math.max(width, line.length());
        Cell[][] grid = new Cell[lines.length][];
        for (int r = 0; r < lines.length; r++) {
            grid[r] = new Cell[width];
            java.util.Arrays.fill(grid[r], Cell.EMPTY);
            for (int c = 0; c < lines[r].length(); c++) {
                grid[r][c] = switch (lines[r].charAt(c)) {
                    case '-' -> Cell.WIRE;
                    case 'A' -> Cell.IN_A;
                    case 'B' -> Cell.IN_B;
                    case 'C' -> Cell.IN_C;
                    case 'O' -> Cell.OUT;
                    case '[' -> Cell.GATE_IN;
                    case ']' -> Cell.GATE_OUT;
                    case '!' -> Cell.NOT;
                    case '&' -> Cell.AND;
                    case '|' -> Cell.OR;
                    case '^' -> Cell.XOR;
                    default -> Cell.EMPTY;
                };
            }
        }
        return grid;
    }
}
