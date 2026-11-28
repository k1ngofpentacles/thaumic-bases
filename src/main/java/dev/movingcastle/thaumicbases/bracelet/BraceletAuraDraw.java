package dev.movingcastle.thaumicbases.bracelet;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The brass bracelet's aura draw (B4, decision D2 A): a worn or held bracelet takes {@link #DRAW_VIS} vis from the chunk aura at the
 * player into its lowest primal. The interval is the kind's {@code auraDrawInterval} (20 ticks for brass, the host vis amulet's step).
 * Nothing happens for a bracelet that is full, so a full bracelet costs one comparison per interval.
 */
public final class BraceletAuraDraw {
    /** Whole vis taken from the aura, and added to the lowest primal, per draw. */
    public static final int DRAW_VIS = 1;

    private BraceletAuraDraw() {
    }

    /** The scheduled call: draws once when the player's tick count is on the interval. */
    public static void tick(ServerPlayer player, ItemStack stack, int interval) {
        if (interval > 0 && player.tickCount % interval == 0) {
            draw(player, stack);
        }
    }

    /** One draw, now. True when vis moved from the aura into the bracelet. */
    public static boolean draw(ServerPlayer player, ItemStack stack) {
        int max = WandVisHelper.getMaxVis(stack);
        ResourceKey<IAspect> lowest = null;
        int lowestAmount = Integer.MAX_VALUE;
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            int amount = WandVisHelper.getVis(stack, primal);
            if (amount < max && amount < lowestAmount) {
                lowestAmount = amount;
                lowest = primal;
            }
        }
        if (lowest == null || WandVisHelper.addVis(stack, lowest, DRAW_VIS, false) >= DRAW_VIS) {
            return false;   // full, or less than one whole vis of room
        }
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        if (AuraHelper.shouldPreserveAura(level, player, pos) || AuraHelper.drainVis(level, pos, DRAW_VIS, false) <= 0.0F) {
            return false;
        }
        WandVisHelper.addVis(stack, lowest, DRAW_VIS, true);
        return true;
    }
}
