package dev.movingcastle.thaumicbases.enchantment;

import com.leclowndu93150.thaumaturge.api.nodes.NodeType;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;

/**
 * Tainted's own route (Thaumic Bases 1.3.1710.4 {@code EnchantmentHandler.itemExpire}): a sword that despawns at the centre of a Tainted node
 * is radiated with Tainted of a random level 1 to 3 and gets 1000 more ticks of life. One event per item at despawn time; nothing ticks.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class TaintedNodeRoute {
    /** The extra life (ticks) the radiated sword gets, as the original. */
    public static final int EXTRA_LIFE = 1000;

    private TaintedNodeRoute() {
    }

    @SubscribeEvent
    public static void onExpire(ItemExpireEvent event) {
        ItemEntity item = event.getEntity();
        if (item.level().isClientSide) {
            return;
        }
        if (radiate(item.level(), item.blockPosition(), item.getItem(), item.level().getRandom()) > 0) {
            event.setExtraLife(EXTRA_LIFE);   // 1.21: a positive extra life is what keeps the item (the event is not cancellable)
        }
    }

    /**
     * Adds Tainted (level 1 to 3) to {@code stack} when the block at {@code pos} holds a Tainted node, the stack accepts the enchantment (a
     * sword, no Tainted yet) and every enchantment on it is compatible. Returns the level added, 0 when nothing happened.
     */
    public static int radiate(Level level, BlockPos pos, ItemStack stack, RandomSource random) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof BlockEntityNode node) || node.getNodeType() != NodeType.TAINTED) {
            return 0;
        }
        Optional<Holder.Reference<Enchantment>> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(TBEnchantments.TAINTED);
        if (holder.isEmpty() || !stack.supportsEnchantment(holder.get()) || TBEnchantments.level(stack, TBEnchantments.TAINTED) > 0) {
            return 0;
        }
        ItemEnchantments existing = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!EnchantmentHelper.isEnchantmentCompatible(existing.keySet(), holder.get())) {
            return 0;
        }
        int lvl = 1 + random.nextInt(3);
        stack.enchant(holder.get(), lvl);
        return lvl;
    }
}
