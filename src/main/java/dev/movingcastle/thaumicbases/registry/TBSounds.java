package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.ukulele.UkuleleVariant;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The nine guitar tracks (1.8.9 {@code sounds/*.ogg}, CC BY-SA 4.0, Modbder): {@code thaumicbases:guitar.<type>}. */
public final class TBSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ThaumicBases.MODID);
    public static final Map<UkuleleVariant, DeferredHolder<SoundEvent, SoundEvent>> GUITAR = new EnumMap<>(UkuleleVariant.class);

    /** B7: the campfire and brazier loop ({@code fire_loop.ogg}, 1.3.1710.4; played at volume 0.1 and pitch 0.1 per display tick). */
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE_LOOP = SOUNDS.register("fire.loop",
            () -> SoundEvent.createVariableRangeEvent(ThaumicBases.id("fire.loop")));

    static {
        for (UkuleleVariant v : UkuleleVariant.values()) {
            GUITAR.put(v, SOUNDS.register(v.soundPath(), () -> SoundEvent.createVariableRangeEvent(ThaumicBases.id(v.soundPath()))));
        }
    }

    private TBSounds() {
    }
}
