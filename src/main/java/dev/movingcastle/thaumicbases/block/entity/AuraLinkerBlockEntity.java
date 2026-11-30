package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Aura Linking Device's work ({@code TileAuraLinker}, Thaumic Bases 2.1.189.32; design {@code tb-b11-design.md} section 4). Free-standing. Every wake-up,
 * only when the two devices stand in different chunks and neither device nor the block below it is powered by redstone, one vis is drained from the
 * transmitter's chunk and, if the instability check passes, added to the receiver's chunk (the original's random primal is the host's one pool). When the
 * receiver's chunk cannot take the vis nothing is drained (lane call). Instability grows when {@code nextInt(100) > vis at the source}.
 */
public class AuraLinkerBlockEntity extends AbstractLinkerBlockEntity {
    public static final int RED = 0xFF0000;
    public static final int WHITE = 0xFFFFFF;
    /** The harm effect drains up to this much vis from the source. */
    public static final int HARM_CAP = 6;

    public AuraLinkerBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.AURA_LINKER.get(), pos, state);
    }

    public static boolean sameChunk(BlockPos a, BlockPos b) {
        return (a.getX() >> 4) == (b.getX() >> 4) && (a.getZ() >> 4) == (b.getZ() >> 4);   // real chunk coordinates (the original's x / 16 is wrong below 0)
    }

    private static boolean powered(Level level, BlockPos pos) {
        return level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.below());
    }

    @Override
    protected void transfer(ServerLevel level) {
        if (sameChunk(worldPosition, link) || powered(level, worldPosition) || powered(level, link)) {
            return;
        }
        int atSource = (int) AuraHelper.getVis(level, link);
        if (atSource <= 0 || !AuraHelper.canAcceptVis(level, worldPosition, 1.0F)) {
            return;
        }
        if (AuraHelper.drainVis(level, link, 1.0F, true) < 1.0F) {
            return;
        }
        AuraHelper.drainVis(level, link, 1.0F, false);
        if (instabilityCheck(level)) {
            AuraHelper.addVis(level, worldPosition, 1.0F);
        }
        if (level.random.nextInt(100) > atSource) {
            instability++;
        }
        setChanged();
    }

    // ---- effects (the 1.8.9 ones; harm and explosion hit the transmitter as the text and the design say)

    @Override
    public int explodeTransmitter(ServerLevel level) {
        level.removeBlock(link, false);
        level.explode(null, link.getX() + 0.5, link.getY() - 0.5, link.getZ() + 0.5, 2.0F, Level.ExplosionInteraction.BLOCK);
        return instability;
    }

    @Override
    public int harmTransmitter(ServerLevel level) {
        int current = (int) AuraHelper.getVis(level, link);
        if (current <= 0) {
            return 0;
        }
        int reduced = level.random.nextInt(Math.min(current, HARM_CAP));
        if (reduced > 0) {
            AuraHelper.drainVis(level, link, reduced, false);
        }
        return reduced;
    }

    @Override
    public int wisp(ServerLevel level) {
        return spawnWisp(level, randomSide(level.random));
    }

    @Override
    public int zap(ServerLevel level) {
        return zapPlayer(level, link) ? 9 : 0;   // 1.8.9 zaps at the drained device, the text's transmitter
    }

    @Override
    public int fluxNode(ServerLevel level) {
        AuraHelper.polluteAura(level, randomSide(level.random), 3.0F, true);
        return 5;
    }

    @Override
    public int fluxTransmission(ServerLevel level) {
        AuraHelper.polluteAura(level, randomSide(level.random), 3.0F, true);
        return 3;
    }

    // ---- client

    @Override
    public boolean beamValid(Level level) {
        return link != null && linkValid(level);
    }

    @Override
    public int beamColour(Level level) {
        return link != null && sameChunk(worldPosition, link) ? RED : WHITE;
    }

    @Override
    public double beamHeight() {
        return 0.925;
    }
}
