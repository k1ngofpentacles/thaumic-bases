package dev.movingcastle.thaumicbases.item;

import dev.movingcastle.thaumicbases.registry.TBBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Bucket of Pyrofluid (ItemPyrofluidBucket.java): right-click a block face to set a stage-0 pyrofluid block on the other side and keep the empty
 * bucket. The original set it with no check at all (it replaced whatever was there); here only a replaceable block (air, grass, water) is taken, so a
 * bucket never deletes a placed block.
 */
public class PyrofluidBucketItem extends Item {
    public PyrofluidBucketItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos target = context.getClickedPos().relative(context.getClickedFace());
        BlockState current = level.getBlockState(target);
        if (!current.canBeReplaced()) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            level.setBlockAndUpdate(target, TBBlocks.PYROFLUID.get().defaultBlockState());
            Player player = context.getPlayer();
            if (player != null && !player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
                ItemStack empty = new ItemStack(Items.BUCKET);
                if (context.getItemInHand().isEmpty()) {
                    player.setItemInHand(context.getHand(), empty);
                } else if (!player.getInventory().add(empty)) {
                    player.drop(empty, false);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
