package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.api.damagesource.TTDamageTypes;
import com.leclowndu93150.thaumaturge.api.entity.ThaumaturgeEntityTypeTags;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.api.nodes.NodeType;
import com.leclowndu93150.thaumaturge.content.taint.ecology.TaintBiomeManager;
import com.leclowndu93150.thaumaturge.data.worldgen.biome.TTBiomes;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.leclowndu93150.thaumaturge.registry.TTParticles;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.registry.TBAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Concentrated Taint Flask (B12b part 3; original ItemConcentratedTaint.java:36-160, 1:1; facts docs/design/tb-b12b-facts-original.md section 1).
 * <ul>
 * <li>On a block: a host aura node becomes TAINTED; otherwise 100 tries in the 16x16 square at +0..15 (y +-1): the column's biome turns tainted lands, a
 * taint fibre where the block below is solid and the spot replaceable, and the host's bottle-of-taint burst of particles there.</li>
 * <li>On a mob that is not a taint mob: Flux Taint 200 ticks amplifier 1; a player also drops all worn armour (1200 ticks pickup delay), Blindness and Night Vision.</li>
 * <li>Drunk (32 ticks, needs research {@code thaumicbases:taint_minor}): below full health it kills, at full health it leaves 1 HP, effects and warp by depth.</li>
 * </ul>
 */
public class ConcentratedTaintItem extends Item {
    public static final ResourceLocation RESEARCH = ResourceLocation.fromNamespaceAndPath(ThaumicBases.MODID, "taint_minor");
    public static final int DRINK_TICKS = 32;
    public static final int TRIES = 100;
    public static final int REACH = 16;

    /** The warp branch of a full-health drink (original :132-155). */
    public enum Depth { ABOVE, NETHER_DEEP, DEEP_ELSEWHERE }

    public ConcentratedTaintItem(Properties properties) {
        super(properties);
    }

    // ------------------------------------------------------------------ on a block

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide || !(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        // the original always consumes one, creative or not (:38)
        context.getItemInHand().shrink(1);
        BlockPos pos = context.getClickedPos();
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
        spread(server, pos, server.random);
        return InteractionResult.CONSUME;
    }

    /** The block use without the stack and sound: a node taints, else the 100 tries. */
    public static void spread(ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BlockEntityNode node) {
            node.setNodeType(NodeType.TAINTED);
            return;
        }
        for (int i = 0; i < TRIES; i++) {
            BlockPos target = new BlockPos(pos.getX() + random.nextInt(REACH), pos.getY() + random.nextInt(2) - random.nextInt(2), pos.getZ() + random.nextInt(REACH));
            TaintBiomeManager.replaceColumn(level, target, TTBiomes.TAINTED_LANDS);
            BlockPos below = target.below();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && level.getBlockState(target).canBeReplaced()) {
                level.setBlock(target, TTBlocks.TAINT_FIBRE.get().defaultBlockState(), 3);
            }
            burst(level, target);
        }
    }

    /**
     * The host's bottle-of-taint break effect (EntityBottleTaint.handleEntityEvent, id 3, runs on the client): 100 taint_splosion particles at the spot. The
     * host sends it as an entity event, which needs the entity, so the nearest server call is a particle packet of the same type and count.
     */
    private static void burst(ServerLevel level, BlockPos pos) {
        level.sendParticles(TTParticles.TAINT_SPLOSION.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 100, 0.0, 0.0, 0.0, 0.5);
    }

    // ------------------------------------------------------------------ on a mob

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (isTaintMob(target)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            stack.shrink(1);
            apply(target);
        }
        player.swing(hand);
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    /** The original's {@code ITaintedMob}: the host's entity tag, or a taint trait (the host's tainted cows and the like are vanilla mobs carrying one). */
    public static boolean isTaintMob(LivingEntity target) {
        return target.getType().is(ThaumaturgeEntityTypeTags.TAINTED) || MobTraits.isTainted(target);
    }

    /** Flux Taint 200 ticks amplifier 1 (ambient); a player drops all worn armour with a 1200 tick pickup delay and gets Blindness and Night Vision 200 ticks. */
    public static void apply(LivingEntity target) {
        target.addEffect(new MobEffectInstance(TTMobEffects.FLUX_TAINT, 200, 1, true, true));
        if (target instanceof Player victim) {
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack armour = victim.getItemBySlot(slot);
                if (!armour.isEmpty()) {
                    ItemEntity dropped = new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), armour.copy());
                    dropped.setPickUpDelay(1200);
                    if (!victim.level().isClientSide) {
                        victim.level().addFreshEntity(dropped);
                    }
                    victim.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0, true, true));
            victim.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 200, 0, true, true));
        }
    }

    // ------------------------------------------------------------------ drinking

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DRINK_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!PlayerResearchAccess.of(player).hasCompleted(RESEARCH)) {
            return InteractionResultHolder.pass(stack);
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return stack;
        }
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            drink(sp);
        }
        if (player.getAbilities().instabuild) {
            return stack;
        }
        stack.shrink(1);
        // the original's empty-essence item (itemEssence meta 0, an empty phial) is the host's phial, whose block-and-item shape differs; the brief names
        // the host phial first only "if one exists": the host has TTItems.PHIAL (an empty glass phial), see the notes
        ItemStack empty = new ItemStack(com.leclowndu93150.thaumaturge.registry.TTItems.PHIAL.get());
        if (stack.isEmpty()) {
            return empty;
        }
        if (!player.getInventory().add(empty)) {
            player.drop(empty, false);
        }
        return stack;
    }

    /** The warp branch for a full-health drink. */
    public static Depth depth(double y, int minBuildHeight, boolean nether) {
        if (y > minBuildHeight + 6) {
            return Depth.ABOVE;
        }
        return nether ? Depth.NETHER_DEEP : Depth.DEEP_ELSEWHERE;
    }

    /** The drink's effect (original :121-156), server side. */
    public static void drink(ServerPlayer player) {
        if (player.getHealth() < player.getMaxHealth()) {
            slay(player);
            return;
        }
        player.setHealth(1.0F);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 600, 0, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 4, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 4, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, true, true));
        Level level = player.level();
        switch (depth(player.getY(), level.getMinBuildHeight(), level.dimension() == Level.NETHER)) {
            case ABOVE -> {
                say(player, "message.thaumicbases.howl_below");
                WarpHelper.addWarp(player, 6, WarpType.PERMANENT);
            }
            case NETHER_DEEP -> {
                say(player, "message.thaumicbases.taint_develop");
                WarpHelper.addWarp(player, 18, WarpType.PERMANENT);
                WarpHelper.addWarp(player, 6, WarpType.NORMAL);
                WarpHelper.addWarp(player, 1, WarpType.TEMPORARY);
                player.setData(TBAttachments.TAINT_PROGRESS.get(), Boolean.TRUE);
            }
            case DEEP_ELSEWHERE -> {
                say(player, "message.thaumicbases.howl_deeper");
                WarpHelper.addWarp(player, 12, WarpType.PERMANENT);
            }
        }
    }

    /**
     * The lethal hit (:122-124): the original hits 99 times with 2.1474836E9 to get through armour and the hit-immunity window; one hit of Float.MAX_VALUE of the
     * host's taint damage type with the immunity window cleared is the same result (the type has no bypass tag, but armour, absorption and resistance only
     * scale the amount down by a fraction, which Float.MAX_VALUE survives).
     */
    public static void slay(LivingEntity target) {
        target.invulnerableTime = 0;
        target.hurt(new DamageSource(target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TTDamageTypes.TAINT)), Float.MAX_VALUE);
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
    }
}
