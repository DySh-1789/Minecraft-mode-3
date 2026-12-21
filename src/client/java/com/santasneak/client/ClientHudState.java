package com.santasneak.client;

public final class ClientHudState {
    public static boolean shiftActive = false;
    public static float suspicion = 0.0f;
    public static float noiseLevel = 0.0f;
    public static int giftsDelivered = 0;
    public static int giftsTotal = 0;
    public static int score = 0;
    public static boolean caught = false;
    public static boolean voiceConnected = false;

    // Interrogation card state
    public static boolean interrogationOpen = false;
    public static String residentName = "";
    public static String question = "";
    public static int maxDurationSeconds = 20;
    public static float remainingSeconds = 20.0f;
    public static boolean followUp = false;
    public static int santaPieces = 0;
    public static boolean holdingGift = false;
    public static boolean giftPlaced = false;
    public static String providerLabel = "local";
    public static String voiceHint = "";
    public static String statusLine = "";
    public static boolean speaking = false;

    // Brief result banner shown after interrogation closes
    public static String resultVerdict = "";
    public static String resultReply = "";
    public static int resultScore = 0;
    public static long resultExpireMs = 0L;

    public static void showResultBanner(String verdict, int score, String reply) {
        resultVerdict = verdict;
        resultScore = score;
        resultReply = reply;
        resultExpireMs = System.currentTimeMillis() + 4500L;
    }

    public static void resetAll() {
        shiftActive = false;
        suspicion = 0.0f;
        noiseLevel = 0.0f;
        giftsDelivered = 0;
        giftsTotal = 0;
        score = 0;
        caught = false;
        voiceConnected = false;
        interrogationOpen = false;
        residentName = "";
        question = "";
        statusLine = "";
        speaking = false;
        resultVerdict = "";
        resultReply = "";
        resultExpireMs = 0L;
    }

    private ClientHudState() {}
}
