package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumicbases.block.TBCampfireBlock;
import dev.movingcastle.thaumicbases.fire.FireScare;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The campfire's timers ({@code TileCampfire}, Thaumic Bases 1.3.1710.4). {@code logTime} is the log's life, {@code burnTime} the fuel's; both
 * count down only while the fuel burns ({@code burnTime > 0}, the block state {@code burning}). The block state {@code stage} (0 empty, 1 log,
 * 2 burning) is what the player sees. The ticker exists only while {@code burning} ({@link TBCampfireBlock#getTicker}), so an idle campfire
 * costs nothing; as in the original, the fuel keeps burning invisibly when the log runs out first.
 */
public class CampfireBlockEntity extends BlockEntity {
    /** Greatwood log: 6400 ticks (the original's magical log, meta 0). */
    public static final int GREATWOOD_LOG_TIME = 6400;
    /** Any other log: 1600 ticks. */
    public static final int LOG_TIME = 1600;

    public int burnTime;
    public int logTime;

    public CampfireBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.CAMPFIRE.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("burnTime", burnTime);
        tag.putInt("logTime", logTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        burnTime = tag.getInt("burnTime");
        logTime = tag.getInt("logTime");
    }

    /** Sets the visible stage and whether the fuel burns (the ticker's switch); the block state is the only place either lives. */
    private void set(int stage, boolean burning) {
        if (level != null) {
            BlockState state = getBlockState();
            if (state.getValue(TBCampfireBlock.STAGE) != stage || state.getValue(TBCampfireBlock.BURNING) != burning) {
                level.setBlock(worldPosition, state.setValue(TBCampfireBlock.STAGE, stage).setValue(TBCampfireBlock.BURNING, burning), 3);
            }
        }
        setChanged();
    }

    private int stage() {
        return getBlockState().getValue(TBCampfireBlock.STAGE);
    }

    /** {@code addLog}: refused while a log lasts; a greatwood log lasts 6400 ticks, any {@code minecraft:logs} item 1600; stage 1. */
    public boolean addLog(ItemStack log) {
        if (log.isEmpty() || logTime > 0) {
            return false;
        }
        if (log.is(TTItems.LOG_GREATWOOD.get())) {
            logTime = GREATWOOD_LOG_TIME;
        } else if (log.is(ItemTags.LOGS)) {
            logTime = LOG_TIME;
        } else {
            return false;
        }
        set(1, burnTime > 0);
        return true;
    }

    /** {@code addFuel}: needs a log and no fuel burning; the burn time is the item's smelting fuel value; stage 2. */
    public boolean addFuel(ItemStack fuel) {
        if (fuel.isEmpty() || logTime <= 0 || burnTime > 0) {
            return false;
        }
        int time = fuel.getBurnTime(RecipeType.SMELTING);
        if (time <= 0) {
            return false;
        }
        burnTime = time;
        set(2, true);
        return true;
    }

    /** One tick of a burning campfire ({@code TileCampfire.func_145845_h}): the timers, the stage changes, and the scare scan every 10 ticks. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CampfireBlockEntity fire) {
        if (fire.burnTime > 0) {
            fire.burnTime--;
            if (fire.logTime > 0) {
                fire.logTime--;
            }
        }
        if (fire.burnTime <= 0) {
            fire.set(fire.stage() == 2 ? 1 : fire.stage(), false);
            return;
        }
        if (fire.logTime <= 0) {
            fire.set(0, true);
            return;
        }
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.asLong()) % FireScare.INTERVAL == 0) {
            FireScare.scare(server, pos);
        }
    }
}
