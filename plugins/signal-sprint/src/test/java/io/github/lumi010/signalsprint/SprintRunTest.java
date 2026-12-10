package io.github.lumi010.signalsprint;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SprintRunTest {
    @Test
    void tamperingWithOrderDoesNotAdvance() {
        var run = new SprintRun(4);
        assertEquals(SprintRun.Result.IGNORED, run.arrive(3, 5));
        assertEquals(SprintRun.Result.STARTED, run.arrive(0, 10));
        assertEquals(SprintRun.Result.IGNORED, run.arrive(2, 20));
        assertEquals(1, run.next());
        assertEquals(SprintRun.Result.CHECKPOINT, run.arrive(1, 30));
        assertEquals(SprintRun.Result.IGNORED, run.arrive(1, 35));
        assertEquals(SprintRun.Result.CHECKPOINT, run.arrive(2, 40));
        assertEquals(SprintRun.Result.FINISHED, run.arrive(3, 65));
        assertEquals(55, run.elapsed(65));
        assertEquals(SprintRun.Result.IGNORED, run.arrive(3, 70));
    }

    @Test
    void aSecondRunnerHasIndependentState() {
        var first = new SprintRun(3);
        var second = new SprintRun(3);
        first.arrive(0, 10);
        first.arrive(1, 20);
        assertEquals(0, second.next());
        assertEquals(0, second.elapsed(30));
    }
}
