package dev.movingcastle.thaumicbases.api.bracelet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * A stance in which a bracelet held in the main hand casts from the cast key (Concilium's drum stance is the one user).
 * The main-hand bracelet then casts on plain main-hand terms: no discount, no volley, no halved cooldown, and its
 * main-hand right-click passes so the off-hand item takes it. The first registered stance that applies wins.
 */
public interface BraceletStance {
    /** Whether the stance holds for this entity right now (called on both sides). */
    boolean applies(LivingEntity entity);

    /** Refuse a cast with your own message and sound; nothing is spent when this returns false. */
    default boolean allow(ServerPlayer player, ItemStack focus) {
        return true;
    }

    /** Wraps every cast made in the stance. */
    default void run(ServerPlayer player, Runnable cast) {
        cast.run();
    }
}
