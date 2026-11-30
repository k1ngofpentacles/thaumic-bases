package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * {@code TileRelocator.onWandRightClick} (Thaumic Bases 1.3.1710.4): a wand clicked on a relocator turns it to face the clicked side, or the opposite side
 * while sneaking, keeping its variant, with the host's {@code cameraticks} sound (the original's {@code thaumcraft:cameraticks}). The click is claimed on
 * both sides so the wand does nothing else with the block.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class RelocatorWand {
    private RelocatorWand() {
    }

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof ItemWand)) {
            return;
        }
        Level level = event.getLevel();
        BlockState state = level.getBlockState(event.getPos());
        if (!(state.getBlock() instanceof TBRelocatorBlock)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        if (level.isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        turn(level, event.getPos(), state, event.getFace() == null ? Direction.UP : event.getFace(), player);
    }

    /** Sets the facing to {@code clicked} (sneaking: its opposite) and plays the sound; public for the pack test. */
    public static void turn(Level level, BlockPos pos, BlockState state, Direction clicked, Player player) {
        Direction facing = player.isShiftKeyDown() ? clicked.getOpposite() : clicked;
        level.setBlock(pos, state.setValue(TBRelocatorBlock.FACING, facing), 3);
        level.playSound(null, pos, TTSounds.CAMERA_TICKS.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
