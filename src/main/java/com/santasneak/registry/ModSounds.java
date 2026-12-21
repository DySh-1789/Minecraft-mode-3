package com.santasneak.registry;

import com.santasneak.SantaSneakMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
    public static final SoundEvent SLEIGH_BELL = register("sleigh_bell");
    public static final SoundEvent CHIMNEY_WHOOSH = register("chimney_whoosh");
    public static final SoundEvent GIFT_PLACED = register("gift_placed");
    public static final SoundEvent CAUGHT_ALARM = register("caught_alarm");
    public static final SoundEvent EXCUSE_BELIEVED = register("excuse_believed");
    public static final SoundEvent EXCUSE_SKEPTICAL = register("excuse_skeptical");
    public static final SoundEvent EXCUSE_REJECTED = register("excuse_rejected");

    private static SoundEvent register(String name) {
        Identifier id = new Identifier(SantaSneakMod.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {
        // Static initialization triggers registration
    }

    private ModSounds() {}
}
