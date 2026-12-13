package unil.rush.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.UUID;

import static unil.rush.domain.RunStatus.ABANDONED;
import static unil.rush.domain.RunStatus.IN_PROGRESS;

@Entity
@Table(name = "runs")
public class Run implements Serializable {
    @Id
    @Column(name = "run_id", length = 36)
    private String runID;
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;
    @Transient
    private UUID playerID;
    @Column(nullable = false)
    private int day;
    @Column(nullable = false)
    private int warnings;
    @Column(nullable = false)
    private int score;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RunStatus status;
    @Enumerated(EnumType.STRING)
    @Column(name = "defeat_cause", length = 20)
    private DefeatCause defeatCause;

    public Run(UUID playerID) {
        setPlayerID(playerID);
        start();

    }

    public Run() {

    }

    public int getScore() {
        return score;
    }

    public int getDay() {
        return day;
    }

    public int getWarnings() {
        return warnings;
    }

    public RunStatus getStatus() {
        return status;
    }

    public DefeatCause getDefeatCause() {
        return (defeatCause);
    }

    public UUID getRunID() {
        return runID == null ? null : UUID.fromString(runID);
    }

    public UUID getPlayerID() {
        return player == null ? playerID : player.getPlayerID();
    }

    public void setRunID(UUID runID) {
        this.runID = runID == null ? null : runID.toString();
    }

    public void setDay(int day) {
        if (day < 1)
            throw new IllegalArgumentException("Day must start at 1");
        this.day = day;
    }

    public void setScore(int score) {
        if (score < 0)
            throw new IllegalArgumentException("The score can not be a negative number");
        this.score = score;
    }

    public void setPlayerID(UUID playerID) {
        if (playerID == null)
            throw new IllegalArgumentException("The playerID can not be null");
        this.playerID = playerID;
    }

    public void attachPlayer(Player player) {
        if (player == null || player.getPlayerID() == null)
            throw new IllegalArgumentException("A persisted player is required");
        this.player = player;
        this.playerID = player.getPlayerID();
    }

    public void addWarning() {
        if (status != RunStatus.IN_PROGRESS)
            throw new IllegalStateException("The run is finished");
        warnings = warnings + 1;
        if (warnings == 3) {
            defeatCause = DefeatCause.EXPELLED;
            status = RunStatus.LOST;
        }
    }
    public void nextDay()
    {
        if (status != RunStatus.IN_PROGRESS)
            throw new IllegalStateException("The run is finished");
        day = day + 1;
        score = score + 100;
    }

    // chaque jour y a moins de temps, plus d'obstacles et sa va plus vite
    public int getTimeLimit()
    {
        int time = 16 - day;
        if (time < 13)
            time = 13;
        // apres le jour 7 : 1 sec de moins par jour jusqu'a 10 (en dessous c'est impossible d'arriver à l'heure)
        if (day > 7)
            time = 13 - (day - 7);
        if (time < 10)
            time = 10;
        return time;
    }

    public int getObstacleCount()
    {
        int obstacles = 3 + day;
        // apres le jour 5 : 1 obstacle de plus tous les 2 jours jusqu'a 10 (si on en met plus les sauts passent plus)
        if (day > 5)
            obstacles = 8 + (day - 4) / 2;
        if (obstacles > 10)
            obstacles = 10;
        return obstacles;
    }

    // la vitesse en px par seconde
    public int getSpeed()
    {
        int speed = 240 + 20 * (day - 1);
        // apres le jour 5 sa monte moins vite (+10 par jour) jusqu'a 350
        if (day > 5)
            speed = 320 + 10 * (day - 5);
        if (speed > 350)
            speed = 350;
        return speed;
    }

    public void start() {
        day = 1;
        warnings = 0;
        score = 0;
        status = IN_PROGRESS;
        defeatCause = null;
    }

    public void lose(DefeatCause cause) {
        if (status != IN_PROGRESS)
            throw new IllegalStateException("the run is finished.");
        if (cause == null)
            throw new IllegalArgumentException("The cause can not be null");
        if (cause == DefeatCause.EXPELLED)
            throw new IllegalArgumentException("EXPELLED only happens after 3 warnings");
        status = RunStatus.LOST;
        defeatCause = cause;
    }

    public void abandon() {
        if (status != IN_PROGRESS)
            throw new IllegalStateException("The run is finished you can't abandon");
        status = ABANDONED;
    }

    public void setWarnings(int warnings) {
        this.warnings = warnings;
    }
    public void setStatus(RunStatus status) {
        this.status = status;
    }

    public void setDefeatCause(DefeatCause defeatCause) {
        this.defeatCause = defeatCause;
    }


}
