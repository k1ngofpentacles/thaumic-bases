package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeData;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Node Linking Device's work ({@code TileNodeLinker}, Thaumic Bases 1.3.1710.4; design {@code tb-b11-design.md} section 3). Both devices sit on regular host
 * nodes. Every wake-up moves one point from the transmitter node to the receiver node, in the order K1 (the user's answer): while the transmitter holds stock
 * it is a stock step; when its stock is empty, capacity steps (its base shrinks); when its base is empty too the transmitter node fades away (is removed).
 * Fixes (D3 and the design): a stock step only fills an aspect the receiver holds and that is below its base (the original let it pass the base by one); the
 * instability check never rolls at 0.
 */
public class NodeLinkerBlockEntity extends AbstractLinkerBlockEntity {
    /** A capacity step passes on to the receiver with this chance (the original's 70%). */
    public static final double CAPACITY_PASS = 0.7;
    /** A stock step adds instability with this chance (the original's 33%). */
    public static final double STOCK_INSTABILITY = 0.33;

    public NodeLinkerBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.NODE_LINKER.get(), pos, state);
    }

    @Nullable
    private static BlockEntityNode nodeUnder(Level level, BlockPos pos) {
        return NodeManipulatorBlockEntity.nodeBelow(level, pos);
    }

    private static void setLists(BlockEntityNode node, AspectList stock, AspectList base) {
        node.applyNodeData(new NodeData(node.getNodeType(), Optional.ofNullable(node.getNodeModifier()), stock, base));
    }

    @Override
    protected void transfer(ServerLevel level) {
        BlockEntityNode receiver = nodeUnder(level, worldPosition);
        BlockEntityNode transmitter = nodeUnder(level, link);
        if (receiver == null || transmitter == null) {
            return;
        }
        RandomSource random = level.random;
        if (transmitter.getAspects().totalAmount() > 0) {
            stockStep(level, receiver, transmitter, random);
        } else {
            capacityStep(level, receiver, transmitter, random);
        }
    }

    private void stockStep(ServerLevel level, BlockEntityNode receiver, BlockEntityNode transmitter, RandomSource random) {
        List<AspectInstance> stock = transmitter.getAspects().entries();
        Holder<IAspect> aspect = stock.get(random.nextInt(stock.size())).aspect();
        int held = receiver.getAspects().amountOf(aspect);
        if (held > 0 && held < receiver.getAspectsBase().amountOf(aspect) && instabilityCheck(level)) {
            receiver.fill(aspect, 1);
        }
        BlockEntityNode again = nodeUnder(level, link);   // an effect may have taken the transmitter's node
        if (again != null) {
            again.drain(aspect, 1);
        }
        if (random.nextDouble() <= STOCK_INSTABILITY) {
            instability++;
        }
        setChanged();
    }

    private void capacityStep(ServerLevel level, BlockEntityNode receiver, BlockEntityNode transmitter, RandomSource random) {
        List<AspectInstance> base = transmitter.getAspectsBase().entries();
        if (base.isEmpty()) {
            level.removeBlock(link.below(), false);   // "will fade away"
            return;
        }
        Holder<IAspect> aspect = base.get(random.nextInt(base.size())).aspect();
        if (random.nextDouble() <= CAPACITY_PASS && instabilityCheck(level)) {
            setLists(receiver, receiver.getAspects().add(aspect, 1), receiver.getAspectsBase().add(aspect, 1));
        }
        BlockEntityNode again = nodeUnder(level, link);
        if (again != null) {
            setLists(again, again.getAspects(), again.getAspectsBase().remove(aspect, 1));
        }
        instability++;
        setChanged();
    }

    // ---- effects (each returns its cost; effects hit the transmitter, never the receiver)

    @Override
    public int explodeTransmitter(ServerLevel level) {
        level.removeBlock(link.below(), false);
        level.explode(null, link.getX() + 0.5, link.getY() - 0.5, link.getZ() + 0.5, 2.0F, Level.ExplosionInteraction.BLOCK);
        return instability;
    }

    @Override
    public int harmTransmitter(ServerLevel level) {
        BlockEntityNode node = nodeUnder(level, link);
        if (node == null) {
            return 0;
        }
        boolean base = level.random.nextBoolean();
        AspectList list = base ? node.getAspectsBase() : node.getAspects();
        if (list.totalAmount() <= 0 || list.isEmpty()) {
            return 0;
        }
        AspectInstance picked = list.entries().get(level.random.nextInt(list.size()));
        int by = Math.min(4 + level.random.nextInt(16), picked.amount());
        if (base) {
            setLists(node, node.getAspects(), list.remove(picked.aspect(), by));
        } else {
            node.drain(picked.aspect(), by);
        }
        return base ? 25 : 6;
    }

    @Override
    public int wisp(ServerLevel level) {
        return spawnWisp(level, randomSide(level.random));
    }

    @Override
    public int zap(ServerLevel level) {
        return zapPlayer(level, randomSide(level.random)) ? 5 : 0;
    }

    @Override
    public int fluxNode(ServerLevel level) {
        BlockPos at = randomSide(level.random);
        Direction off = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
        placeFlux(level, at.below().relative(off), TTBlocks.FLUX_GOO.get().defaultBlockState());
        return 5;
    }

    @Override
    public int fluxTransmission(ServerLevel level) {
        BlockPos at = randomSide(level.random);
        placeFlux(level, at.above(), TTBlocks.FLUX_GAS.get().defaultBlockState());
        return 3;
    }

    /** K4 (user, 2026-11-30): flux goes only into air or a replaceable block; a taken spot gets nothing, the cost is still paid. */
    public static boolean placeFlux(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState flux) {
        if (!level.getBlockState(pos).canBeReplaced()) {
            return false;
        }
        return level.setBlock(pos, flux, 3);
    }

    // ---- client

    @Override
    public boolean beamValid(Level level) {
        return link != null && linkValid(level) && nodeUnder(level, worldPosition) != null && nodeUnder(level, link) != null;
    }

    @Override
    public int beamColour(Level level) {
        return 0xFFFFFF;
    }

    @Override
    public double beamHeight() {
        return 0.825;
    }
}
