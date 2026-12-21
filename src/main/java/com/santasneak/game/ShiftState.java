package com.santasneak.game;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ShiftState {
    private final UUID playerId;
    private final List<HouseTarget> targets = new ArrayList<>();
    private final long startedAtTick;
    private int score = 0;
    private int timesCaught = 0;
    private int excusesBelieved = 0;
    private int excusesRejected = 0;
    private long lastChestOpenTick = -9999L;

    public ShiftState(UUID playerId, List<HouseTarget> targets, long startedAtTick) {
        this.playerId = playerId;
        this.targets.addAll(targets);
        this.startedAtTick = startedAtTick;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public List<HouseTarget> getTargets() {
        return targets;
    }

    public long getStartedAtTick() {
        return startedAtTick;
    }

    public int getDeliveredCount() {
        int c = 0;
        for (HouseTarget t : targets) {
            if (t.isDelivered()) c++;
        }
        return c;
    }

    public int getTotalTargets() {
        return targets.size();
    }

    public boolean allDelivered() {
        return !targets.isEmpty() && getDeliveredCount() >= targets.size();
    }

    public int getScore() {
        return score;
    }

    public void addScore(int delta) {
        this.score = Math.max(0, this.score + delta);
    }

    public int getTimesCaught() {
        return timesCaught;
    }

    public void incrementCaught() {
        this.timesCaught++;
    }

    public int getExcusesBelieved() {
        return excusesBelieved;
    }

    public void incrementBelieved() {
        this.excusesBelieved++;
    }

    public int getExcusesRejected() {
        return excusesRejected;
    }

    public void incrementRejected() {
        this.excusesRejected++;
    }

    public long getLastChestOpenTick() {
        return lastChestOpenTick;
    }

    public void markChestOpened(long tick) {
        this.lastChestOpenTick = tick;
    }

    public String computeRank() {
        if (allDelivered() && excusesRejected == 0 && timesCaught == 0) return "S";
        if (allDelivered() && excusesRejected == 0) return "A";
        if (getDeliveredCount() >= Math.max(1, getTotalTargets() / 2)) return "B";
        return "C";
    }
}
