package com.santasneak.interrogation;

import java.util.UUID;

public class InterrogationSession {
    private final UUID playerId;
    private final UUID villagerId;
    private final String residentName;
    private String currentQuestion;
    private int remainingTicks;
    private boolean followUp;
    private boolean evaluating;

    public InterrogationSession(UUID playerId, UUID villagerId, String residentName,
                                String initialQuestion, int durationTicks) {
        this.playerId = playerId;
        this.villagerId = villagerId;
        this.residentName = residentName;
        this.currentQuestion = initialQuestion;
        this.remainingTicks = durationTicks;
        this.followUp = false;
        this.evaluating = false;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public UUID getVillagerId() {
        return villagerId;
    }

    public String getResidentName() {
        return residentName;
    }

    public String getCurrentQuestion() {
        return currentQuestion;
    }

    public void setCurrentQuestion(String currentQuestion) {
        this.currentQuestion = currentQuestion;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }

    public void decrementTick() {
        if (remainingTicks > 0 && !evaluating) {
            remainingTicks--;
        }
    }

    public void setRemainingTicks(int remainingTicks) {
        this.remainingTicks = remainingTicks;
    }

    public boolean isFollowUp() {
        return followUp;
    }

    public void setFollowUp(boolean followUp) {
        this.followUp = followUp;
    }

    public boolean isEvaluating() {
        return evaluating;
    }

    public void setEvaluating(boolean evaluating) {
        this.evaluating = evaluating;
    }
}
