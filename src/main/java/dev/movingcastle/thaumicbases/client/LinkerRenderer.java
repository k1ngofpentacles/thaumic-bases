package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.client.effect.instance.BeamInstance;
import com.leclowndu93150.thaumaturge.client.effect.instance.BoltInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumicbases.block.entity.AbstractLinkerBlockEntity;
import dev.movingcastle.thaumicbases.block.entity.NodeLinkerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The linking devices' client half of the tick: while linked, a host beam from the transmitter to the receiver (white; the aura device's is red when both
 * stand in one chunk) once per game tick, and for the node device a short bolt between each device and its node. The model is the blockstate's.
 */
public class LinkerRenderer implements BlockEntityRenderer<AbstractLinkerBlockEntity> {
    private static final int BEAM_AGE = 8; // see NodeManipulatorRenderer: remaining life must stay above 4 for full opacity
    private static final int BEAM_TYPE = 1;
    private static final float END_MOD = 1.0F;
    private static final float BOLT_WIDTH = 0.5F;

    public LinkerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(AbstractLinkerBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null || be.getLink() == null || level.getGameTime() == be.lastBeam || !be.beamValid(level)) {
            return;
        }
        be.lastBeam = level.getGameTime();
        BlockPos from = be.getLink();
        BlockPos to = be.getBlockPos();
        double h = be.beamHeight();
        BeamManager.addBeam(new BeamInstance(from.getX() + 0.5, from.getY() + h, from.getZ() + 0.5, to.getX() + 0.5, to.getY() + h, to.getZ() + 0.5,
                be.beamColour(level), BEAM_AGE, BEAM_TYPE, END_MOD, false, -1, false));
        if (be instanceof NodeLinkerBlockEntity) {
            BeamManager.addBolt(new BoltInstance(from.getX() + 0.5, from.getY() + h - 1.3, from.getZ() + 0.5, from.getX() + 0.5, from.getY() + h - 0.6,
                    from.getZ() + 0.5, 0xFFFFFF, BOLT_WIDTH));
            BeamManager.addBolt(new BoltInstance(to.getX() + 0.5, to.getY() + h - 0.6, to.getZ() + 0.5, to.getX() + 0.5, to.getY() + h - 1.3,
                    to.getZ() + 0.5, 0xFFFFFF, BOLT_WIDTH));
        }
    }
}
