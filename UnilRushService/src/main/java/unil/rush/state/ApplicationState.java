package unil.rush.state;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import unil.rush.domain.*;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@ApplicationScoped
@Transactional
public class ApplicationState {
    @PersistenceContext(unitName = "UnilRushPU")
    private EntityManager manager;

    public void addPlayer(Player player) {
        if (player.getUsername() == null || player.getFaculty() == null || !player.hasPassword())
            throw new BadRequestException("Username, faculty and password are required");
        if (usernameExists(player.getUsername()))
            throw new ClientErrorException("Username already taken", 409);
        player.setPlayerID(UUID.randomUUID());
        manager.persist(player);
    }

    public Player getPlayer(UUID id) {
        return manager.find(Player.class, id.toString());
    }

    public List<Player> getAllPlayers() {
        return manager.createQuery("SELECT p FROM Player p", Player.class).getResultList();
    }

    public Player authenticate(String username, String password) {
        if (username == null || password == null) return null;
        List<Player> matches = manager.createQuery(
                "SELECT p FROM Player p WHERE p.username = :name", Player.class)
                .setParameter("name", username).setMaxResults(1).getResultList();
        return matches.isEmpty() || !matches.get(0).checkPassword(password) ? null : matches.get(0);
    }

    public boolean usernameExists(String username) {
        return manager.createQuery("SELECT COUNT(p) FROM Player p WHERE p.username = :name", Long.class)
                .setParameter("name", username).getSingleResult() > 0;
    }

    public boolean removePlayer(UUID id) {
        Player player = manager.find(Player.class, id.toString(), LockModeType.PESSIMISTIC_WRITE);
        if (player == null) return false;
        manager.remove(player);
        return true;
    }

    public boolean updatePlayer(UUID id, Player change) {
        Player player = manager.find(Player.class, id.toString(), LockModeType.PESSIMISTIC_WRITE);
        if (player == null) return false;
        if (change.getUsername() != null && !change.getUsername().equals(player.getUsername())) {
            if (usernameExists(change.getUsername())) throw new ClientErrorException("Username already taken", 409);
            player.setUsername(change.getUsername());
        }
        if (change.getAvatar() != null) player.setAvatar(change.getAvatar());
        if (change.getFaculty() != null) player.setFaculty(change.getFaculty());
        return true;
    }

    public Run addRun(Run run) {
        if (run.getPlayerID() == null) return null;
        Player player = getPlayer(run.getPlayerID());
        if (player == null) return null;
        run.attachPlayer(player);
        run.setRunID(UUID.randomUUID());
        run.start();
        manager.persist(run);
        manager.persist(new RunEvent(run, RunEvent.Type.STARTED, 1));
        return run;
    }

    public Run getRun(UUID id) {
        return manager.find(Run.class, id.toString());
    }

    public List<Run> getAllRuns() {
        return manager.createQuery("SELECT r FROM Run r", Run.class).getResultList();
    }

    public boolean removeRun(UUID id) {
        Run run = manager.find(Run.class, id.toString(), LockModeType.PESSIMISTIC_WRITE);
        if (run == null) return false;
        manager.remove(run);
        return true;
    }

    private void record(Run run, RunEvent.Type type) {
        Long last = manager.createQuery(
                "SELECT MAX(e.sequenceNo) FROM RunEvent e WHERE e.run = :run", Long.class)
                .setParameter("run", run).getSingleResult();
        manager.persist(new RunEvent(run, type, last == null ? 1 : last + 1));
    }

    private boolean mutate(UUID id, Consumer<Run> operation, RunEvent.Type type) {
        Run run = manager.find(Run.class, id.toString(), LockModeType.PESSIMISTIC_WRITE);
        if (run == null) return false;
        operation.accept(run);
        record(run, type);
        return true;
    }

    public boolean updateRun(UUID id, Run changes) {
        return mutate(id, run -> {
            if (changes.getScore() > 0) run.setScore(changes.getScore());
            if (changes.getDay() > 0) run.setDay(changes.getDay());
        }, RunEvent.Type.UPDATED);
    }

    public boolean addWarning(UUID id) {
        return addWarning(id, null);
    }

    public boolean addWarning(UUID id, WarningCause cause) {
        RunEvent.Type type = RunEvent.Type.WARNING;
        if (cause == WarningCause.LATE)
            type = RunEvent.Type.WARNING_LATE;
        if (cause == WarningCause.CAUGHT)
            type = RunEvent.Type.WARNING_CAUGHT;
        return mutate(id, Run::addWarning, type);
    }

    public boolean nextDay(UUID id) {
        return mutate(id, Run::nextDay, RunEvent.Type.DAY_COMPLETED);
    }

    public boolean loseRun(UUID id, DefeatCause cause) {
        return mutate(id, run -> run.lose(cause), RunEvent.Type.LOST);
    }

    public boolean abandonRun(UUID id) {
        return mutate(id, Run::abandon, RunEvent.Type.ABANDONED);
    }

    public List<RunEvent> getRunEvents(UUID id) {
        Run run = getRun(id);
        if (run == null) return null;
        return manager.createQuery("SELECT e FROM RunEvent e WHERE e.run = :run ORDER BY e.sequenceNo", RunEvent.class)
                .setParameter("run", run).getResultList();
    }

    public LeaderBoard getLeaderboard() {
        Map<UUID, Player> players = getAllPlayers().stream()
                .collect(Collectors.toMap(Player::getPlayerID, p -> p));
        return new LeaderBoard(getAllRuns(), players);
    }
}
