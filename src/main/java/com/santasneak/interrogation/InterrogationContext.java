package com.santasneak.interrogation;

import java.util.List;

public record InterrogationContext(
        String playerName,
        String residentName,
        String currentQuestion,
        int santaArmorPieces,
        boolean holdingGift,
        boolean giftAlreadyPlacedInHouse,
        boolean openedChestRecently,
        List<String> previousExcuses,
        boolean isFollowUp,
        boolean russian,
        ExcuseSource source
) {
    public boolean wearingSantaDisguise() {
        return santaArmorPieces >= 2;
    }

    public boolean hasGiftEvidence() {
        return holdingGift || giftAlreadyPlacedInHouse;
    }
}
