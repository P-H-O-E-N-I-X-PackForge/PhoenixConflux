package net.phoenix.conflux.common.ending;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * How a team's run ended. {@code to} is the discipline it finished in. {@code from} is the discipline it gave up
 * first, or null if it stayed with one all the way. {@code to == null} means it never chose one.
 */
public record Ending(@Nullable String from, @Nullable String to) {

    public static final List<String> DISCIPLINES = List.of("phoenix", "sculk", "void", "sealed_a", "sealed_b");

    public static final Ending NONE = new Ending(null, null);

    /** Every ending, in a fixed order: none, the five all-the-way endings, then the twenty switches. */
    public static final List<Ending> ALL = all();

    private static List<Ending> all() {
        List<Ending> list = new ArrayList<>();
        list.add(NONE);
        for (String d : DISCIPLINES) list.add(new Ending(null, d));
        for (String from : DISCIPLINES) {
            for (String to : DISCIPLINES) {
                if (!from.equals(to)) list.add(new Ending(from, to));
            }
        }
        return List.copyOf(list);
    }

    public static Ending allTheWay(String discipline) {
        return new Ending(null, discipline);
    }

    public boolean allTheWay() {
        return to != null && from == null;
    }

    /** A stable name for the ending, also the name of its text file. */
    public String id() {
        if (to == null) return "none";
        return from == null ? "all_" + to : from + "_to_" + to;
    }

    /** Which slot of the epilogue dimension this ending's hall stands in. */
    public int index() {
        return Math.max(0, ALL.indexOf(this));
    }

    /** The discipline whose look the hall takes, or null for the plain hall. */
    public @Nullable String theme() {
        return to;
    }
}
