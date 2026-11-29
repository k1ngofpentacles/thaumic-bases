package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.research.pool.AspectPools;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The knowledge fragments of the Rosa Mysteria (ItemKnoseFragment.java:75-117, 1.3: aspect-pool points, not the 1.8.9 XP orbs). A fragment of a
 * primal gives 8 of it, the mixed one 2 of each primal, the tainted one 8 vitium and 2 temporary warp, then a random handful of one point of each
 * other compound aspect with a chance to stop (1 in 24 per aspect) and, per aspect added, a tenth of a chance of 1 more warp (15% temporary, else sticky).
 */
public class FragmentItem extends Item {
    public static final List<String> KINDS = List.of("air", "fire", "water", "earth", "order", "entropy", "mixed", "tainted");
    private static final List<ResourceKey<IAspect>> KIND_PRIMAL = List.of(TTAspects.AER, TTAspects.IGNIS, TTAspects.AQUA, TTAspects.TERRA,
            TTAspects.ORDO, TTAspects.PERDITIO);
    private final String kind;

    public FragmentItem(String kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public String kind() {
        return kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            apply(sp, kind, sp.getRandom());
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void grant(ServerPlayer player, ResourceKey<IAspect> aspect, int amount) {
        Holder<IAspect> holder = player.serverLevel().registryAccess().registryOrThrow(IAspect.REGISTRY_KEY).getHolderOrThrow(aspect);
        AspectPools.grant(player, holder, amount);
    }

    /** Applies one fragment of {@code kind} to the player; returns the number of aspects given (tests). */
    public static int apply(ServerPlayer player, String kind, RandomSource random) {
        int index = KINDS.indexOf(kind);
        if (index < 6) {
            grant(player, KIND_PRIMAL.get(index), 8);
            return 1;
        }
        if (index == 6) {
            KIND_PRIMAL.forEach(p -> grant(player, p, 2));
            return 6;
        }
        var registry = player.serverLevel().registryAccess().registryOrThrow(IAspect.REGISTRY_KEY);
        int added = 0;
        grant(player, TTAspects.VITIUM, 8);
        WarpHelper.addWarp(player, 2, WarpType.TEMPORARY);
        added++;
        for (var holder : registry.holders().toList()) {
            ResourceKey<IAspect> key = holder.key();
            if (TTAspects.PRIMALS.contains(key) || key.equals(TTAspects.VITIUM)) {
                continue;
            }
            if (random.nextBoolean()) {
                AspectPools.grant(player, holder, 1);
                added++;
            }
            if (random.nextInt(24) == 0) {
                break;
            }
        }
        for (int i = 0; i < added; i++) {
            if (random.nextFloat() <= 0.1F) {
                WarpHelper.addWarp(player, 1, random.nextFloat() <= 0.15F ? WarpType.TEMPORARY : WarpType.NORMAL);
            }
        }
        return added;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thaumicbases.fragment.tooltip").withStyle(net.minecraft.ChatFormatting.AQUA));
    }

    @SuppressWarnings("unused")
    private static final ResourceKey<?> UNUSED = Registries.BLOCK;
}
