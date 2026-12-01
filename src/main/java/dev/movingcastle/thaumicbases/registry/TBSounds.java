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

    /** B9: the revolver's three sounds ({@code revolver_shot.ogg}, {@code revolver_no_ammo.ogg}, {@code revolver_reload.ogg}, 1.3.1710.4). */
    public static final DeferredHolder<SoundEvent, SoundEvent> REVOLVER_SHOT = SOUNDS.register("revolver.shot",
            () -> SoundEvent.createVariableRangeEvent(ThaumicBases.id("revolver.shot")));
    public static final DeferredHolder<SoundEvent, SoundEvent> REVOLVER_CLICK = SOUNDS.register("revolver.click",
            () -> SoundEvent.createVariableRangeEvent(ThaumicBases.id("revolver.click")));
    public static final DeferredHolder<SoundEvent, SoundEvent> REVOLVER_RELOAD = SOUNDS.register("revolver.reload",
            () -> SoundEvent.createVariableRangeEvent(ThaumicBases.id("revolver.reload")));

    /** U-2 part 4: the graft cast's strummed accent, {@code thaumicbases:guitar.cast.<tune>} (the simple tune is {@code SIMPLE}). */
    public static final Map<UkuleleVariant, DeferredHolder<SoundEvent, SoundEvent>> GUITAR_CAST = new EnumMap<>(UkuleleVariant.class);
    /** U-2 part 4: the channelled cast's looping tremolo bed, {@code thaumicbases:guitar.channel.<tune>}. */
    public static final Map<UkuleleVariant, DeferredHolder<SoundEvent, SoundEvent>> GUITAR_CHANNEL = new EnumMap<>(UkuleleVariant.class);

    static {
        for (UkuleleVariant v : UkuleleVariant.values()) {
            GUITAR.put(v, SOUNDS.register(v.soundPath(), () -> SoundEvent.createVariableRangeEvent(ThaumicBases.id(v.soundPath()))));
            String cast = "guitar.cast." + v.id;
            String channel = "guitar.channel." + v.id;
            GUITAR_CAST.put(v, SOUNDS.register(cast, () -> SoundEvent.createVariableRangeEvent(ThaumicBases.id(cast))));
            GUITAR_CHANNEL.put(v, SOUNDS.register(channel, () -> SoundEvent.createVariableRangeEvent(ThaumicBases.id(channel))));
        }
    }

    private TBSounds() {
    }
}
