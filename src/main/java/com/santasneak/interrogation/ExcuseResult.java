package com.santasneak.interrogation;

public record ExcuseResult(
        ExcuseVerdict verdict,
        int score,
        String npcReply,
        String providerName
) {
}
