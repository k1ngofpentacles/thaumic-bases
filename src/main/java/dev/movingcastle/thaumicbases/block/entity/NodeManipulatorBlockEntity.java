package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.nodes.NodeModifier;
import com.leclowndu93150.thaumaturge.api.nodes.NodeType;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import dev.movingcastle.thaumicbases.block.TBNodeManipulatorBlock;
import dev.movingcastle.thaumicbases.node.NodeFocus;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Node Focus Manipulator's work ({@code TileNodeManipulator}, Thaumic Bases 1.3.1710.4). It sits directly above a host node; the focus is the block state
 * {@code focus} (the original's metadata). {@link #workTime} is one shared counter that survives focus swaps (the original: "possible to save progress").
 * The ticker exists only with a focus and wakes every {@value #INTERVAL} ticks, adding {@value #INTERVAL} to the counter where the original added 1 per tick.
 * It works only on a regular, not energized node.
 *
 * <p>The foci: Brightness (no modifier to BRIGHT, 24000), Hunger / Instability / Purity / Sinister / Taint (NORMAL to the type; 6000, 8400, 3600, 7200,
 * 7200), Stability (the longest applicable time of FADING 6000, PALE 12000, DARK 2400, HUNGRY 600, UNSTABLE 8400; steps FADING to PALE, PALE to none,
 * then the type to NORMAL), Destruction, Efficiency and Speed as below. D3 fixes: Destruction drains the node for each orb and at the end removes the
 * node, not the manipulator; Efficiency refunds every drained point at 50% (the original: one point per aspect and tick); Speed (K2) is 5 times the host
 * node's own regeneration: the manipulator adds 4 further host refills for each host refill interval (refill rule of {@code BlockEntityNode.handleFeeding}:
 * one vis point drawn from the chunk, three per point of aspect, flux for a TAINTED node), without the host's starvation rule.
 */
public class NodeManipulatorBlockEntity extends BlockEntity {
    public static final int INTERVAL = 20;
    /** The original's times in ticks. */
    public static final int BRIGHTNESS = 24000;
    public static final int HUNGER = 6000;
    public static final int INSTABILITY = 8400;
    public static final int PURITY = 3600;
    public static final int SINISTER = 7200;
    public static final int TAINT = 7200;
    /** The orb period of Destruction: every 10 ticks. */
    public static final int ORB_PERIOD = 10;
    /** Speed's extra refills per host refill: 5 times the rate is the host's one plus four more. */
    public static final int SPEED_EXTRA = 4;
    private static final float REFILL_VIS = 3.0F;

    public int workTime;
    /** Client only: the game time of the last beam the renderer added. */
    public long lastBeam = -1;
    private int speedCarry;
    @Nullable
    private AspectList lastStock;

    public NodeManipulatorBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.NODE_MANIPULATOR.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("workTime", workTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        workTime = tag.getInt("workTime");
    }

    /** The regular node directly below, or null (none, or an energized one: the text calls those too powerful). */
    @Nullable
    public static BlockEntityNode nodeBelow(Level level, BlockPos pos) {
        return level.getBlockEntity(pos.below()) instanceof BlockEntityNode node && !node.isEnergized() ? node : null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, NodeManipulatorBlockEntity be) {
        if (!(level instanceof ServerLevel server) || (level.getGameTime() + pos.asLong()) % INTERVAL != 0) {
            return;
        }
        NodeFocus focus = NodeFocus.ofState(state.getValue(TBNodeManipulatorBlock.FOCUS));
        if (focus != null) {
            be.work(server, pos, focus, INTERVAL);
        }
    }

    /** Called when the focus is swapped: Efficiency compares against what the node held when it began. */
    public void focusChanged() {
        lastStock = null;
        speedCarry = 0;
        setChanged();
    }

    /** The time Stability waits before its next step on this node (0: nothing to restore). */
    public static int stabilityTime(BlockEntityNode node) {
        int max = 0;
        if (node.getNodeModifier() == NodeModifier.FADING) {
            max = 6000;
        }
        if (node.getNodeModifier() == NodeModifier.PALE) {
            max = 12000;
        }
        if (node.getNodeType() == NodeType.DARK) {
            max = 2400;
        }
        if (node.getNodeType() == NodeType.HUNGRY) {
            max = 600;
        }
        if (node.getNodeType() == NodeType.UNSTABLE) {
            max = 8400;
        }
        return max;
    }

    /** The time Destruction waits at the node's current modifier before its next step. */
    public static int destructionTime(BlockEntityNode node) {
        NodeModifier m = node.getNodeModifier();
        return m == NodeModifier.BRIGHT ? 1200 : m == NodeModifier.PALE ? 3600 : m == NodeModifier.FADING ? 7200 : 2400;
    }

    /** The host's refill interval for a node's modifier (the part of {@code refillInterval} the manipulator can read: 600, bright 400, pale 900, fading 0). */
    public static int refillInterval(BlockEntityNode node) {
        NodeModifier m = node.getNodeModifier();
        return m == NodeModifier.BRIGHT ? 400 : m == NodeModifier.PALE ? 900 : m == NodeModifier.FADING ? 0 : 600;
    }

    /** {@code ticks} ticks of work of {@code focus}; public so the pack test can jump ahead. */
    public void work(ServerLevel level, BlockPos pos, NodeFocus focus, int ticks) {
        BlockEntityNode node = nodeBelow(level, pos);
        if (node == null) {
            return;
        }
        switch (focus) {
            case BRIGHTNESS -> {
                if (node.getNodeModifier() == null && advance(ticks, BRIGHTNESS)) {
                    node.setNodeModifier(NodeModifier.BRIGHT);
                    node.nodeChange();
                }
            }
            case HUNGER -> typeFocus(node, NodeType.HUNGRY, ticks, HUNGER);
            case INSTABILITY -> typeFocus(node, NodeType.UNSTABLE, ticks, INSTABILITY);
            case PURITY -> typeFocus(node, NodeType.PURE, ticks, PURITY);
            case SINISTER -> typeFocus(node, NodeType.DARK, ticks, SINISTER);
            case TAINT -> typeFocus(node, NodeType.TAINTED, ticks, TAINT);
            case STABILITY -> stability(node, ticks);
            case DESTRUCTION -> destruction(level, pos, node, ticks);
            case EFFICIENCY -> efficiency(level, node);
            case SPEED -> speed(level, pos, node, ticks);
        }
        setChanged();
    }

    /** Adds {@code ticks} to the counter; true (and the counter reset) when it has reached {@code limit}. */
    private boolean advance(int ticks, int limit) {
        workTime += ticks;
        if (workTime >= limit) {
            workTime = 0;
            return true;
        }
        return false;
    }

    private void typeFocus(BlockEntityNode node, NodeType target, int ticks, int limit) {
        if (node.getNodeType() == NodeType.NORMAL && advance(ticks, limit)) {
            node.setNodeType(target);
            node.nodeChange();
        }
    }

    private void stability(BlockEntityNode node, int ticks) {
        int limit = stabilityTime(node);
        if (limit == 0) {
            workTime = 0;   // the original: nothing to restore still resets the shared counter (workTime >= 0)
            return;
        }
        if (!advance(ticks, limit)) {
            return;
        }
        if (node.getNodeModifier() == NodeModifier.FADING) {
            node.setNodeModifier(NodeModifier.PALE);
        } else if (node.getNodeModifier() == NodeModifier.PALE) {
            node.setNodeModifier(null);
        } else if (node.getNodeType() == NodeType.DARK || node.getNodeType() == NodeType.HUNGRY || node.getNodeType() == NodeType.UNSTABLE) {
            node.setNodeType(NodeType.NORMAL);
        }
        node.nodeChange();
    }

    private void destruction(ServerLevel level, BlockPos pos, BlockEntityNode node, int ticks) {
        int limit = destructionTime(node);
        if (workTime >= limit) {
            workTime = 0;
            NodeModifier m = node.getNodeModifier();
            if (m == NodeModifier.FADING) {
                level.removeBlock(pos.below(), false);   // D3: the node goes (the original removed the manipulator)
                return;
            }
            node.setNodeModifier(m == NodeModifier.BRIGHT ? null : NodeModifier.PALE == m ? NodeModifier.FADING : NodeModifier.PALE);
            node.nodeChange();
            return;
        }
        workTime += ticks;
        for (int i = 0; i < ticks / ORB_PERIOD; i++) {
            List<AspectInstance> stock = node.getAspects().entries();
            if (stock.isEmpty()) {
                break;
            }
            Holder<IAspect> aspect = stock.get(level.random.nextInt(stock.size())).aspect();
            if (node.drain(aspect, 1)) {   // D3: the orb's point comes out of the node
                aspect.unwrapKey().ifPresent(key -> level.addFreshEntity(new EntityAspectOrb(level, pos.getX() + 0.5, pos.getY() - 0.5, pos.getZ() + 0.5, key, 1)));
            }
        }
    }

    /** Each point drained since the last step is given back with a 50% chance (D3 and the text: "works with everything"). */
    private void efficiency(ServerLevel level, BlockEntityNode node) {
        AspectList now = node.getAspects();
        if (lastStock != null) {
            RandomSource random = level.random;
            for (AspectInstance before : lastStock.entries()) {
                int drained = before.amount() - now.amountOf(before.aspect());
                for (int i = 0; i < drained; i++) {
                    if (random.nextFloat() < 0.5F) {
                        node.fill(before.aspect(), 1);
                    }
                }
            }
        }
        lastStock = node.getAspects();
    }

    /** K2: four extra host refills per host refill interval. */
    private void speed(ServerLevel level, BlockPos pos, BlockEntityNode node, int ticks) {
        int interval = refillInterval(node);
        if (interval <= 0) {
            return;
        }
        speedCarry += ticks * SPEED_EXTRA;   // whole units of 1/interval refill: no float drift
        while (speedCarry >= interval) {
            speedCarry -= interval;
            refill(level, pos, node);
        }
    }

    /** One host refill ({@code handleFeeding}): a random depleted aspect gains 1 for 3 vis (flux for a tainted node) from the chunk. */
    private static void refill(ServerLevel level, BlockPos pos, BlockEntityNode node) {
        List<Holder<IAspect>> depleted = new ArrayList<>();
        for (AspectInstance entry : node.getAspects().entries()) {
            if (entry.amount() < node.getAspectsBase().amountOf(entry.aspect())) {
                depleted.add(entry.aspect());
            }
        }
        if (depleted.isEmpty()) {
            return;
        }
        Holder<IAspect> target = depleted.get(level.random.nextInt(depleted.size()));
        boolean tainted = node.getNodeType() == NodeType.TAINTED;
        float drained = tainted ? AuraHelper.drainFlux(level, pos, REFILL_VIS, false) : AuraHelper.drainVis(level, pos, REFILL_VIS, false);
        if (drained >= REFILL_VIS - 0.01F) {
            node.fill(target, 1);
        } else if (drained > 0.0F) {
            if (tainted) {
                AuraHelper.addFlux(level, pos, drained);
            } else {
                AuraHelper.addVis(level, pos, drained);
            }
        }
    }
}
