package dev.movingcastle.thaumicbases.spell;

import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.registry.TBDataComponents;
import dev.movingcastle.thaumicbases.registry.TBSpellBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Wand Focus: Activation (Thaumic Bases 1.3.1710.4 {@code FociActivation}), the part directly under the origin. A sneak cast at a block binds it (the
 * data component {@code thaumicbases:activation_target} on the focus, written back through {@link FocusCaster#socketFocus}; 1 vis in all); a plain cast
 * uses the bound block as a right click from where the caster stands, if it is in the same dimension, within {@code 32 + 10 * potency} blocks (D3: the
 * research text says 10 a level, the original code gave 32) and its 3x3x3 surroundings are loaded.
 */
public final class RemoteUseEffect extends AbstractEffectBehavior {
    public static final MapCodec<RemoteUseEffect> CODEC = MapCodec.unit(RemoteUseEffect::new);
    public static final int BASE_RANGE = 32;
    public static final int RANGE_PER_POTENCY = 10;
    /** The part's own {@code vis} is 0.15 a use; binding draws this much more (the original: 1 Ordo to bind, 0.1 Terra + 0.05 Ordo to use). */
    public static final float BIND_EXTRA_VIS = 0.85F;

    /** What a use came to. */
    public enum Result { USED, TOO_FAR, WRONG_DIMENSION, NOT_LOADED, NOT_BOUND }

    @Override
    public SpellBehaviorType<?> type() {
        return TBSpellBehaviors.REMOTE_USE.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (!(ctx.caster() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isShiftKeyDown()) {
            HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
            if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK && TBFocusCosts.drawExtra(player, BIND_EXTRA_VIS)) {
                bind(player, GlobalPos.of(ctx.level().dimension(), block.getBlockPos()));
            }
            return;
        }
        Result result = use(player, boundTarget(player), TBFocusCosts.potency(power));
        switch (result) {
            case TOO_FAR -> player.sendSystemMessage(Component.translatable("message.thaumicbases.activation.too_far"));
            case WRONG_DIMENSION -> player.sendSystemMessage(Component.translatable("message.thaumicbases.activation.wrong_dimension"));
            case NOT_BOUND -> player.sendSystemMessage(Component.translatable("message.thaumicbases.activation.not_bound"));
            default -> {
            }
        }
    }

    /** The block bound on the focus in the caster's wand or bracelet, or null. */
    public static GlobalPos boundTarget(Player player) {
        ItemStack wand = TBFocusCosts.casterStack(player);
        if (wand.isEmpty()) {
            return null;
        }
        return ((FocusCaster) wand.getItem()).socketedFocus(wand).get(TBDataComponents.ACTIVATION_TARGET.get());
    }

    /** Writes the bound block onto the focus socketed in the caster's wand or bracelet. Returns whether there was a focus to write it on. */
    public static boolean bind(Player player, GlobalPos pos) {
        ItemStack wand = TBFocusCosts.casterStack(player);
        if (wand.isEmpty()) {
            return false;
        }
        FocusCaster caster = (FocusCaster) wand.getItem();
        ItemStack focus = caster.socketedFocus(wand).copy();
        if (focus.isEmpty()) {
            return false;
        }
        focus.set(TBDataComponents.ACTIVATION_TARGET.get(), pos);
        caster.socketFocus(wand, focus);
        return true;
    }

    /** The reach for a potency level: {@code 32 + 10 * potency}. */
    public static int range(int potency) {
        return BASE_RANGE + RANGE_PER_POTENCY * potency;
    }

    /** Uses the bound block as the player: the block's own right-click, from the side facing the player, at its centre. */
    public static Result use(ServerPlayer player, GlobalPos bound, int potency) {
        if (bound == null) {
            return Result.NOT_BOUND;
        }
        ServerLevel level = player.serverLevel();
        if (!bound.dimension().equals(level.dimension())) {
            return Result.WRONG_DIMENSION;
        }
        BlockPos pos = bound.pos();
        if (player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) > (double) range(potency) * range(potency)) {
            return Result.TOO_FAR;
        }
        if (!level.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            return Result.NOT_LOADED;
        }
        BlockState state = level.getBlockState(pos);
        Vec3 centre = Vec3.atCenterOf(pos);
        Direction face = Direction.getNearest(player.getX() - centre.x, player.getY() - centre.y, player.getZ() - centre.z);
        state.useWithoutItem(level, player, new BlockHitResult(centre, face, pos, false));
        return Result.USED;
    }
}
