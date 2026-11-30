package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.effect.Effects;
import com.leclowndu93150.thaumaturge.content.entity.WispEntity;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import dev.movingcastle.thaumicbases.block.TBLinkerBlock;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What the two linking devices share ({@code TileNodeLinker} 1.3.1710.4, {@code TileAuraLinker} 2.1.189.32). The device that was clicked first is the
 * receiver and holds {@link #link}, the position of the transmitter (a device of the same kind that holds no link). The block state {@code linked} mirrors
 * "link is set", so the ticker exists only while linked; it wakes every {@value #INTERVAL} ticks, drops a link whose target is gone, unloaded or itself linked
 * (the original did so every tick) and otherwise {@link #transfer}s. {@link #instability} is the receiver's, and is reset when the link goes.
 *
 * <p>The instability check ({@link #instabilityCheck}, the 1.8.9 form that never rolls at 0, where 1.3 crashed on a 2% roll) fails with one of six effects chosen
 * by {@code nextInt(instability)}; each returns its cost, which is subtracted (the count may go below 0, as in the original; the check ignores it until it is
 * positive again). The receiver is never harmed.
 */
public abstract class AbstractLinkerBlockEntity extends BlockEntity {
    public static final int INTERVAL = 10;

    @Nullable
    protected BlockPos link;
    public int instability;
    /** Client only: the game time of the last beam the renderer added. */
    public long lastBeam = -1;

    protected AbstractLinkerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public BlockPos getLink() {
        return link;
    }

    /** Sets (or, with null, drops) the link, keeping the {@code linked} state and the client in step. */
    public void setLink(@Nullable BlockPos target) {
        link = target;
        if (target == null) {
            instability = 0;
        }
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            if (state.hasProperty(TBLinkerBlock.LINKED) && state.getValue(TBLinkerBlock.LINKED) != (target != null)) {
                level.setBlock(worldPosition, state.setValue(TBLinkerBlock.LINKED, target != null), 3);
            } else {
                level.sendBlockUpdated(worldPosition, state, state, 3);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (link != null) {
            tag.putLong("link", link.asLong());
        }
        tag.putInt("instability", instability);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        link = tag.contains("link") ? BlockPos.of(tag.getLong("link")) : null;
        instability = tag.getInt("instability");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AbstractLinkerBlockEntity be) {
        if (level instanceof ServerLevel server && Math.floorMod(level.getGameTime() + pos.asLong(), (long) INTERVAL) == 0) {
            be.linkTick(server);
        }
    }

    /** One wake-up: validate the link, then transfer. Public so the pack test can step it. */
    public final void linkTick(ServerLevel level) {
        if (link == null) {
            return;
        }
        if (!linkValid(level)) {
            setLink(null);
            return;
        }
        transfer(level);
    }

    /** The target is loaded, of the same kind and holds no link itself (a device linked to itself is dropped too). */
    public boolean linkValid(Level level) {
        if (link == null || !level.isLoaded(link)) {
            return false;
        }
        return level.getBlockEntity(link) instanceof AbstractLinkerBlockEntity other && other.getClass() == getClass() && other.link == null;
    }

    protected abstract void transfer(ServerLevel level);

    /** True when a beam should be drawn now (client). */
    public abstract boolean beamValid(Level level);

    public abstract int beamColour(Level level);

    /** The height above the block's base the beam runs at (original: 0.825 and 0.925). */
    public abstract double beamHeight();

    public abstract int explodeTransmitter(ServerLevel level);

    public abstract int harmTransmitter(ServerLevel level);

    public abstract int fluxNode(ServerLevel level);

    public abstract int fluxTransmission(ServerLevel level);

    /** Zap radius is the original's box around the device: +-5 sideways, 6 down, 4 up. */
    public abstract int zap(ServerLevel level);

    public abstract int wisp(ServerLevel level);

    /** True when the transfer may go on. A failed check applies one effect and costs its price in instability. */
    public boolean instabilityCheck(ServerLevel level) {
        RandomSource random = level.random;
        if (instability > 0 && random.nextInt(50) <= instability) {
            int rnd = random.nextInt(instability);
            int cost;
            if (rnd == 49) {
                cost = explodeTransmitter(level);
            } else if (rnd >= 45) {
                cost = harmTransmitter(level);
            } else if (rnd >= 31) {
                cost = wisp(level);
            } else if (rnd >= 20) {
                cost = zap(level);
            } else if (rnd >= 10) {
                cost = fluxNode(level);
            } else {
                cost = fluxTransmission(level);
            }
            instability -= cost;
            setChanged();
            return false;
        }
        return true;
    }

    // ---- shared effect helpers

    /** The device position the effect happens at: this one or the transmitter, by coin toss (the original's {@code side}). */
    protected BlockPos randomSide(RandomSource random) {
        return random.nextBoolean() && link != null ? link : worldPosition;
    }

    /** A wisp of a random aspect at the middle of the cell below {@code at}'s block (the node). Returns the cost 9. */
    protected static int spawnWisp(ServerLevel level, BlockPos at) {
        Registry<IAspect> registry = level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY);
        List<ResourceLocation> ids = registry.keySet().stream().sorted().toList();
        WispEntity wisp = TTEntities.WISP.get().create(level);
        if (wisp == null || ids.isEmpty()) {
            return 9;
        }
        wisp.moveTo(at.getX() + 0.5, at.getY() - 0.5, at.getZ() + 0.5, 0.0F, 0.0F);
        wisp.setAspect(ids.get(level.random.nextInt(ids.size())));
        level.addFreshEntity(wisp);
        return 9;
    }

    /** Magic damage (4 to 7) to a random player near {@code at}; returns true when one was hit. */
    protected static boolean zapPlayer(ServerLevel level, BlockPos at) {
        int x = at.getX();
        int y = at.getY();
        int z = at.getZ();
        List<Player> players = level.getEntitiesOfClass(Player.class, new AABB(x - 5, y - 6, z - 5, x + 5, y + 4, z + 5));
        if (players.isEmpty()) {
            return false;
        }
        Player target = players.get(level.random.nextInt(players.size()));
        Effects.arcBolt(level, new Vec3(x + 0.5, y - 0.5, z + 0.5)).to(new Vec3(target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ())).send();
        target.hurt(level.damageSources().magic(), 4 + level.random.nextInt(4));
        return true;
    }
}
