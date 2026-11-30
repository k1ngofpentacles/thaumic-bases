package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.client.effect.instance.BeamInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumicbases.block.TBNodeManipulatorBlock;
import dev.movingcastle.thaumicbases.block.entity.NodeManipulatorBlockEntity;
import dev.movingcastle.thaumicbases.node.NodeFocus;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The manipulator's beam ({@code TileNodeManipulator}, the client half of its tick): while a focus is installed and a regular node is below, a beam of
 * the focus's colour runs from the block's centre down to the node's, once per game tick (the host beam, type 2, short-lived). The model itself is the
 * blockstate's; this renderer draws nothing.
 */
public class NodeManipulatorRenderer implements BlockEntityRenderer<NodeManipulatorBlockEntity> {
    private static final int BEAM_AGE = 8; // host opacity is 0.4 only while more than 4 ticks remain; re-added each tick, refresh keeps remaining = BEAM_AGE
    private static final int BEAM_TYPE = 2;
    private static final float END_MOD = 0.5F;

    public NodeManipulatorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(NodeManipulatorBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null || level.getGameTime() == be.lastBeam) {
            return;
        }
        NodeFocus focus = NodeFocus.ofState(be.getBlockState().getValue(TBNodeManipulatorBlock.FOCUS));
        if (focus == null || NodeManipulatorBlockEntity.nodeBelow(level, be.getBlockPos()) == null) {
            return;
        }
        be.lastBeam = level.getGameTime();
        BlockPos p = be.getBlockPos();
        BeamManager.addBeam(new BeamInstance(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, p.getX() + 0.5, p.getY() - 0.5, p.getZ() + 0.5, focus.colour,
                BEAM_AGE, BEAM_TYPE, END_MOD, false, -1, false));
    }
}
