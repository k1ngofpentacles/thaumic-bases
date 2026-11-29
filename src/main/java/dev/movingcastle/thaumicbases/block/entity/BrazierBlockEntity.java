package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.infusion.EssentiaSources;
import dev.movingcastle.thaumicbases.block.TBBrazierBlock;
import dev.movingcastle.thaumicbases.fire.FireScare;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The brazier ({@code TileBraizer}, Thaumic Bases 1.3.1710.4): every 1600 ticks it burns it takes one Ignis from a jar or mirror within 6 blocks
 * (the host's {@link EssentiaSources}, which also streams the essentia like the infusion matrix). The ticker exists only while lit; an unlit
 * brazier is woken by a scheduled block tick every 200 ticks (F2, {@link TBBrazierBlock#tick}), so it never ticks idle.
 */
public class BrazierBlockEntity extends BlockEntity {
    /** One Ignis burns for 1600 ticks. */
    public static final int BURN_TIME = 1600;
    /** The range of the drain, in blocks. */
    public static final int RANGE = 6;
    /** F2: an unlit brazier looks for Ignis again every 200 ticks (the host's own retry delay). */
    public static final int RETRY_TICKS = 200;

    public int burnTime;
    private EssentiaSources sources;

    public BrazierBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.BRAZIER.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("burnTime", burnTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        burnTime = tag.getInt("burnTime");
    }

    /** Takes one Ignis from a source within {@link #RANGE} blocks; the first call builds the (cached) source scan. */
    private boolean drainIgnis(ServerLevel level) {
        if (sources == null) {
            sources = new EssentiaSources(worldPosition, RANGE);
        }
        Holder<IAspect> ignis = level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY).getHolderOrThrow(TTAspects.IGNIS);
        return sources.drain(level, ignis, 0);
    }

    private void light(boolean lit) {
        if (level != null && getBlockState().getValue(TBBrazierBlock.LIT) != lit) {
            level.setBlock(worldPosition, getBlockState().setValue(TBBrazierBlock.LIT, lit), 3);
        }
        setChanged();
    }

    /** The scheduled retry of an unlit brazier ({@link TBBrazierBlock#tick}): on success it burns for {@link #BURN_TIME} ticks; else it asks again later. */
    public void retry(ServerLevel level) {
        if (burnTime <= 0 && drainIgnis(level)) {
            burnTime = BURN_TIME;
            light(true);
        } else if (burnTime <= 0) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), RETRY_TICKS);
        }
    }

    /** One tick of a lit brazier ({@code TileBraizer.func_145845_h}): burn down, refill from the jars when it runs out, scare every 10 ticks. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, BrazierBlockEntity fire) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (fire.burnTime > 0) {
            fire.burnTime--;
        }
        if (fire.burnTime <= 0) {
            if (fire.drainIgnis(server)) {
                fire.burnTime = BURN_TIME;
                fire.setChanged();
            } else {
                fire.light(false);
                server.scheduleTick(pos, state.getBlock(), RETRY_TICKS);
                return;
            }
        }
        if ((level.getGameTime() + pos.asLong()) % FireScare.INTERVAL == 0) {
            FireScare.scare(server, pos);
        }
    }
}
