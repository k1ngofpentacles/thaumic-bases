package dev.movingcastle.thaumicbases.item;

import dev.movingcastle.thaumicbases.api.TobaccoApi;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Greatwood and Silverwood Smoking Pipes (adapted from Thaumic Bases' {@code ItemSmokingPipe}, CC BY-SA 4.0, Modbder; the
 * finish without tobacco is the 1.8.9 version's fix). Use starts only with a tobacco in the inventory; the bow animation runs 64
 * ticks, with smoke in the second half; on finish the first tobacco in the inventory is burnt and one is consumed.
 * Smoke is sent from the server so other players see it (design note 3.5).
 */
public class SmokingPipeItem extends Item {
    public static final int USE_TICKS = 64;
    private final boolean silverwood;

    public SmokingPipeItem(boolean silverwood, Properties properties) {
        super(properties.stacksTo(1));
        this.silverwood = silverwood;
    }

    public boolean isSilverwood() {
        return this.silverwood;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (TobaccoApi.findTobacco(player).isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (remaining < 32 && level instanceof ServerLevel server) {
            smoke(server, entity);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof Player player)) {
            return stack;
        }
        ItemStack tobacco = TobaccoApi.findTobacco(player);
        if (tobacco.isEmpty()) {
            return stack;   // the tobacco left the inventory during the draw (the 1.8.9 fix)
        }
        TobaccoApi.smoke(player, tobacco, this.silverwood);
        tobacco.shrink(1);
        if (level instanceof ServerLevel server) {
            for (int i = 0; i < 100; i++) {
                smoke(server, player);
            }
        }
        // the silverwood pipe with a tainted tobacco leaves its hand empty (the pipe was dropped)
        return player.getItemInHand(player.getUsedItemHand()).isEmpty() ? ItemStack.EMPTY : stack;
    }

    /** One puff at the eye position plus a fifth of the look vector, moving at a tenth of it (count 0 = the offsets are the velocity). */
    private void smoke(ServerLevel level, LivingEntity entity) {
        Vec3 look = entity.getLookAngle();
        Vec3 eye = entity.getEyePosition();
        ParticleOptions type = this.silverwood ? ParticleTypes.POOF : ParticleTypes.SMOKE;
        level.sendParticles(type, eye.x + look.x / 5.0, eye.y + look.y / 5.0, eye.z + look.z / 5.0, 0,
                look.x / 10.0, look.y / 10.0, look.z / 10.0, 1.0);
    }
}
