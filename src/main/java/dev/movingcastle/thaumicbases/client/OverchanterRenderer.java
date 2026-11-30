package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.client.effect.instance.BoltInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.block.TBOverchanterBlock;
import dev.movingcastle.thaumicbases.block.entity.OverchanterBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * {@code RenderOverchanter}: the item floats 0.9 blocks above the table and spins one degree a tick; while the work runs a magenta bolt (host
 * {@code BoltInstance}) is re-rolled every 20 ticks from the table top to the item.
 */
public class OverchanterRenderer implements BlockEntityRenderer<OverchanterBlockEntity> {
    private static final int MAGENTA = 0xFF00FF;

    public OverchanterRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(OverchanterBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Level level = table.getLevel();
        if (level == null || table.stack().isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0.9, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees((level.getGameTime() % 360) + partialTick));
        pose.scale(0.7F, 0.7F, 0.7F);
        Minecraft.getInstance().getItemRenderer().renderStatic(table.stack(), ItemDisplayContext.GROUND, light, overlay, pose, buffer, level, 0);
        pose.popPose();
        long now = level.getGameTime();
        if (table.getBlockState().getValue(TBOverchanterBlock.WORKING) && now % 20 == 0 && table.lastBolt != now) {
            table.lastBolt = now;
            var random = level.getRandom();
            Vec3 from = Vec3.atCenterOf(table.getBlockPos()).add(0.0, 0.25, 0.0);
            Vec3 to = Vec3.atCenterOf(table.getBlockPos()).add((random.nextDouble() - 0.5) * 0.3, 0.55 + random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * 0.3);
            BeamManager.addBolt(new BoltInstance(from, to, MAGENTA, 0.1F, null));
        }
    }
}
