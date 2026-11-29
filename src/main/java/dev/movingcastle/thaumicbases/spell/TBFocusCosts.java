package dev.movingcastle.thaumicbases.spell;

import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Finds the wand (or bracelet) a focus is cast from, for the costs the four B8 parts draw themselves and for Activation's bound block. A host
 * spell part has one flat {@code vis}; a cost that depends on the target (a block's hardness, a mob's health, lava) is drawn by the effect here,
 * through the caster's {@link FocusCaster#drawVis}, the same even split over the six primals the engine uses.
 */
public final class TBFocusCosts {
    private TBFocusCosts() {
    }

    /** The casting bracelet when a bracelet cast runs, else a wand in the main hand, else one in the off hand, else a worn bracelet, else empty. */
    public static ItemStack casterStack(LivingEntity entity) {
        ItemStack casting = BraceletApi.casting();
        if (!casting.isEmpty() && casting.getItem() instanceof FocusCaster) {
            return casting;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = entity.getItemInHand(hand);
            if (held.getItem() instanceof FocusCaster) {
                return held;
            }
        }
        ItemStack worn = BraceletApi.caster(entity);
        return !worn.isEmpty() && worn.getItem() instanceof FocusCaster ? worn : ItemStack.EMPTY;
    }

    /** Draws {@code vis} (generic vis, split evenly over the primals) from the caster's wand or bracelet. True when nothing is owed or the draw worked. */
    public static boolean drawExtra(LivingEntity entity, float vis) {
        if (vis <= 0.0F) {
            return true;
        }
        ItemStack stack = casterStack(entity);
        if (stack.isEmpty() || !(entity instanceof Player player)) {
            return false;
        }
        return ((FocusCaster) stack.getItem()).drawVis(stack, player, vis, false, false);
    }

    /** G3 (user): each level of the host Amplify modifier (power x(1 + 0.25 level)) is one potency level, 0 to 5. A plain cast reads 0. */
    public static int potency(float power) {
        return Math.max(0, Math.min(5, Math.round((power - 1.0F) / 0.25F)));
    }
}
