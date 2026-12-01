package dev.movingcastle.thaumicbases.api.bracelet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A stance in which a bracelet held in the main hand casts from the cast key (Concilium's drum stance is the one user).
 * The main-hand bracelet then casts on plain main-hand terms: no discount, no volley, no halved cooldown, and its
 * main-hand right-click passes so the off-hand item takes it. The first registered stance that applies wins.
 */
public interface BraceletStance {
    /** Whether the stance holds for this entity right now (called on both sides). */
    boolean applies(LivingEntity entity);

    /** When two stances apply, the higher priority wins; ties go to the first registered. */
    default int priority() {
        return 0;
    }

    /** Refuse a cast with your own message and sound; nothing is spent when this returns false. */
    default boolean allow(ServerPlayer player, ItemStack focus) {
        return true;
    }

    /**
     * The stance's own cast for this bracelet right now, or null for the plain main-hand cast (the default; Concilium's stances never
     * override). Called on the server for every press, held tick and release in the stance.
     */
    @Nullable
    default BraceletStanceCast override(ServerPlayer player, ItemStack bracelet) {
        return null;
    }

    /** Wraps every cast made in the stance. */
    default void run(ServerPlayer player, Runnable cast) {
        cast.run();
    }
}
