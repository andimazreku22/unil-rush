package unil.rush.domain;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class RunEventTest {
    @Test
    void snapshotRemainsUnchangedWhenRunProgresses() {
        Run run = new Run(UUID.randomUUID());
        run.setRunID(UUID.randomUUID());
        RunEvent start = new RunEvent(run, RunEvent.Type.STARTED, 1);
        run.nextDay();
        RunEvent completed = new RunEvent(run, RunEvent.Type.DAY_COMPLETED, 2);
        assertEquals(1, start.getDay());
        assertEquals(0, start.getScore());
        assertEquals(2, completed.getDay());
        assertEquals(100, completed.getScore());
        assertEquals(run.getRunID(), completed.getRunID());
        assertNotEquals(start.getEventID(), completed.getEventID());
    }

    @Test
    void warningsKeepTheirCauseInHistory() {
        Run run = new Run(UUID.randomUUID());
        run.addWarning();
        RunEvent late = new RunEvent(run, RunEvent.Type.WARNING_LATE, 2);
        run.addWarning();
        run.addWarning();
        RunEvent caught = new RunEvent(run, RunEvent.Type.WARNING_CAUGHT, 4);
        assertEquals(RunStatus.IN_PROGRESS, late.getStatus());
        assertEquals(1, late.getWarnings());
        assertEquals(RunStatus.LOST, caught.getStatus());
        assertEquals(DefeatCause.EXPELLED, caught.getDefeatCause());
        assertEquals(3, caught.getWarnings());
    }
}
