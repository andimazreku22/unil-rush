package unil.rush.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "run_events")
public class RunEvent implements Serializable {
    public enum Type { STARTED, DAY_COMPLETED, WARNING, WARNING_LATE, WARNING_CAUGHT, LOST, ABANDONED, UPDATED }

    @Id
    @Column(name = "event_id", length = 36)
    private String eventID;
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "run_id", nullable = false)
    private Run run;
    @Transient
    private UUID runID;
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 24)
    private Type type;
    @Column(nullable = false)
    private int day;
    @Column(nullable = false)
    private int score;
    @Column(nullable = false)
    private int warnings;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RunStatus status;
    @Enumerated(EnumType.STRING)
    @Column(name = "defeat_cause", length = 20)
    private DefeatCause defeatCause;
    @Column(name = "sequence_no", nullable = false)
    private long sequenceNo;

    public RunEvent() { }

    public RunEvent(Run run, Type type, long sequenceNo) {
        this.eventID = UUID.randomUUID().toString();
        this.run = run;
        this.type = type;
        this.day = run.getDay();
        this.score = run.getScore();
        this.warnings = run.getWarnings();
        this.status = run.getStatus();
        this.defeatCause = run.getDefeatCause();
        this.sequenceNo = sequenceNo;
    }

    public UUID getEventID() { return eventID == null ? null : UUID.fromString(eventID); }
    public void setEventID(UUID id) { eventID = id == null ? null : id.toString(); }
    public UUID getRunID() { return run == null ? runID : run.getRunID(); }
    public void setRunID(UUID id) { runID = id; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public int getDay() { return day; }
    public void setDay(int day) { this.day = day; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getWarnings() { return warnings; }
    public void setWarnings(int warnings) { this.warnings = warnings; }
    public RunStatus getStatus() { return status; }
    public void setStatus(RunStatus status) { this.status = status; }
    public DefeatCause getDefeatCause() { return defeatCause; }
    public void setDefeatCause(DefeatCause cause) { defeatCause = cause; }
    public long getSequenceNo() { return sequenceNo; }
    public void setSequenceNo(long sequenceNo) { this.sequenceNo = sequenceNo; }
}
