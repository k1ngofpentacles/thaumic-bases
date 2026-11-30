package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.world.space.LevelSpaces;
import dev.movingcastle.thaumicbases.block.TBRelocatorBlock;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Thaumic Relocator's beam ({@code TileRelocator}, Thaumic Bases 1.3.1710.4).
 *
 * <p>Range (the original, lines 17-55): the relocators in a straight line behind this one count {@code n} (itself included, whatever their facing or
 * variant, as the original's {@code instanceof BlockRelocator} walk does); the beam reaches the free blocks in front, at most {@code 10 * n}, up to the
 * first full solid cube. It is cached and recomputed every {@value #REFRESH} ticks and on a neighbour change ({@link #markStale()}).
 *
 * <p>Motion (the original, lines 57-195): while not powered and the block in front is not solid on its facing, every entity in the beam gets {@value #THRUST}
 * along the facing (push) or towards the block (pull), sneaking entities the opposite. The port adds the host Levitator's rules (D10): a charge refuelled
 * from the chunk aura ({@code AuraHelper.drainVis}, 1 vis = {@value #CHARGE_PER_VIS} charge), each carried entity per tick costing {@code 2 * range}
 * charge (the host's {@code LevitatorReach.visCost()} rule: two per block of reach), a per-axis speed clamp of {@value #SPEED_CAP} and a fall distance
 * reset; no charge, no motion. The beam goes through {@link LevelSpaces} like the host's, so it works on Sable decks.
 *
 * <p>Idle cost: no ticker while powered; a blocked or rangeless relocator only recounts every {@value #REFRESH} ticks; an empty beam is searched again
 * only every {@value #IDLE_RESCAN} ticks.
 */
public class RelocatorBlockEntity extends BlockEntity {
    /** Blocks of reach per relocator in the chain. */
    public static final int RANGE_PER_RELOCATOR = 10;
    public static final int REFRESH = 100;
    /** An empty beam is searched again after this many ticks. */
    public static final int IDLE_RESCAN = 10;
    public static final double THRUST = 0.1;
    /** The host Levitator's per-axis speed limit. */
    public static final double SPEED_CAP = 0.35;
    public static final int CHARGE_PER_VIS = 1200;
    public static final float VIS_DRAW = 1.0F;
    private static final int REFUEL_THRESHOLD = 10;
    /** The host's {@code LevitatorReach.VIS_COST_PER_BLOCK}: charge per carried entity per tick, per block of reach. */
    public static final int CHARGE_PER_BLOCK = 2;
    private static final int SYNC_INTERVAL = 20;

    private int range;
    private boolean frontBlocked;
    private boolean stale = true;
    private int idle;
    private int charge;

    public RelocatorBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.RELOCATOR.get(), pos, state);
    }

    public int range() {
        return range;
    }

    public int charge() {
        return charge;
    }

    /** For the pack test: the charge a vis draw would have given. */
    public void setCharge(int charge) {
        this.charge = charge;
    }

    public void markStale() {
        stale = true;
        idle = 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("charge", charge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = tag.getInt("charge");
        stale = true;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 2);
        }
    }

    // ---------------------------------------------------------------- range

    /** The relocators in a straight line behind {@code pos}, itself included (the original's walk along the opposite direction). */
    public static int chain(Level level, BlockPos pos, Direction facing) {
        int count = 0;
        Direction back = facing.getOpposite();
        BlockPos.MutableBlockPos cursor = pos.mutable();
        while (level.isLoaded(cursor) && level.getBlockState(cursor).getBlock() instanceof TBRelocatorBlock) {
            count++;
            cursor.move(back);
        }
        return count;
    }

    /** The free blocks in front, at most {@code 10 * chain}, stopped by the first full solid cube or an unloaded block. */
    public static int rangeAt(Level level, BlockPos pos, Direction facing) {
        int limit = chain(level, pos, facing) * RANGE_PER_RELOCATOR;
        BlockPos.MutableBlockPos cursor = pos.mutable();
        int free = 0;
        while (free < limit) {
            cursor.move(facing);
            if (!level.isLoaded(cursor) || level.getBlockState(cursor).isSolidRender(level, cursor)) {
                break;
            }
            free++;
        }
        return free;
    }

    /** The original's {@code isSideSolid} test on the block in front: its face towards the relocator is sturdy. */
    public static boolean frontBlocked(Level level, BlockPos pos, Direction facing) {
        BlockPos front = pos.relative(facing);
        return level.isLoaded(front) && level.getBlockState(front).isFaceSturdy(level, front, facing.getOpposite());
    }

    private void measure(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(TBRelocatorBlock.FACING);
        range = rangeAt(level, pos, facing);
        frontBlocked = frontBlocked(level, pos, facing);
        stale = false;
    }

    // ---------------------------------------------------------------- motion

    /** The charge one carried entity costs per tick: the host Levitator's rule (2 per block of reach) for this beam's length. */
    public static int costPerEntity(int range) {
        return range * CHARGE_PER_BLOCK;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RelocatorBlockEntity relocator) {
        if (relocator.stale || (level.getGameTime() + pos.asLong()) % REFRESH == 0) {
            relocator.measure(level, pos, state);
        }
        if (relocator.range <= 0 || relocator.frontBlocked || state.getValue(TBRelocatorBlock.POWERED)) {
            return;
        }
        if (relocator.idle > 0) {
            relocator.idle--;
            return;
        }
        Direction facing = state.getValue(TBRelocatorBlock.FACING);
        boolean pull = state.getBlock() instanceof TBRelocatorBlock block && block.isPull();
        AABB beam = new AABB(pos).expandTowards(facing.getStepX() * (double) relocator.range, facing.getStepY() * (double) relocator.range,
                facing.getStepZ() * (double) relocator.range);
        List<Entity> carried = LevelSpaces.entitiesIn(level, Entity.class, pos, beam, e -> e.isAlive() && !e.isSpectator());
        if (carried.isEmpty()) {
            relocator.idle = IDLE_RESCAN - 1;
            return;
        }
        if (!level.isClientSide() && relocator.charge < REFUEL_THRESHOLD) {
            int gained = (int) (AuraHelper.drainVis(level, pos, VIS_DRAW, false) * CHARGE_PER_VIS);
            if (gained > 0) {
                relocator.charge += gained;
                relocator.sync();
            }
        }
        Vec3 along = LevelSpaces.frameOf(level, pos).directionToWorld(Vec3.atLowerCornerOf(facing.getNormal()));
        int cost = costPerEntity(relocator.range);
        int moved = 0;
        for (Entity entity : carried) {
            if (relocator.charge <= 0) {
                break;
            }
            push(entity, along, pull);
            relocator.charge -= cost;
            moved++;
        }
        if (moved > 0) {
            if (level.isClientSide()) {
                return;
            }
            relocator.setChanged();
            if (level.getGameTime() % SYNC_INTERVAL == 0) {
                relocator.sync();
            }
        }
    }

    /**
     * One tick of thrust: {@value #THRUST} along {@code along} (towards it for push, away for pull), reversed for a sneaking entity, each axis clamped to
     * {@value #SPEED_CAP}, fall distance reset (the host Levitator's limits; the original had no clamp).
     */
    public static void push(Entity entity, Vec3 along, boolean pull) {
        double sign = (pull ? -1.0 : 1.0) * (entity.isShiftKeyDown() ? -1.0 : 1.0);
        Vec3 motion = entity.getDeltaMovement();
        double x = Math.clamp(motion.x + along.x * THRUST * sign, -SPEED_CAP, SPEED_CAP);
        double y = Math.clamp(motion.y + along.y * THRUST * sign, -SPEED_CAP, SPEED_CAP);
        double z = Math.clamp(motion.z + along.z * THRUST * sign, -SPEED_CAP, SPEED_CAP);
        entity.setDeltaMovement(x, y, z);
        entity.resetFallDistance();
    }
}
