package net.phoenix.conflux.ending;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import net.phoenix.conflux.common.ending.Ending;
import org.junit.jupiter.api.Test;

class EndingTest {

    @Test
    void thereAreTwentySixEndingsWithUniqueIdsAndSlots() {
        assertEquals(26, Ending.ALL.size());
        Set<String> ids = new HashSet<>();
        Set<Integer> slots = new HashSet<>();
        for (Ending e : Ending.ALL) {
            assertTrue(ids.add(e.id()), e.id());
            assertTrue(slots.add(e.index()), e.id());
        }
    }

    @Test
    void allTheWayAndSwitchedEndingsAreNamedApart() {
        assertEquals("all_void", Ending.allTheWay("void").id());
        assertEquals("sculk_to_void", new Ending("sculk", "void").id());
        assertEquals("none", Ending.NONE.id());
        assertTrue(Ending.allTheWay("phoenix").allTheWay());
        assertFalse(new Ending("phoenix", "void").allTheWay());
    }

    @Test
    void everyEndingHasItsTextFileWithFiveAnimaticLinesAndAnEulogy() throws Exception {
        for (Ending e : Ending.ALL) {
            try (var in = EndingTest.class.getResourceAsStream("/data/phoenixconflux/endings/" + e.id() + ".json")) {
                assertTrue(in != null, "missing text for " + e.id());
                JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                        .getAsJsonObject();
                assertEquals(5, json.getAsJsonArray("animatic").size(), e.id());
                assertTrue(json.getAsJsonArray("eulogy").size() >= 1, e.id());
            }
        }
    }
}
