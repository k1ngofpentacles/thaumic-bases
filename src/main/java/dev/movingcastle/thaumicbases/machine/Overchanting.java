package dev.movingcastle.thaumicbases.machine;

import dev.movingcastle.thaumicbases.registry.TBDataComponents;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * The enchantment rules of the Overchanting Table ({@code TileOverchanter.findEnchantment} and the finish at {@code enchantingTime >= 32}, Thaumic Bases
 * 1.3.1710.4), as pure functions. Only the stack's own enchantments ({@link DataComponents#ENCHANTMENTS}, the original's {@code ench} list) count; stored
 * enchantments of books and the host's infusion enchantments are not touched. The order is the item tooltip's (the text of {@code tb.rec.overchanter.page.1}:
 * "the same as for the displayment"); the original walked its NBT list, whose order was the order of enchanting.
 */
public final class Overchanting {
    private Overchanting() {
    }

    public static ItemEnchantments enchantments(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    public static List<ResourceLocation> overchanted(ItemStack stack) {
        return stack.getOrDefault(TBDataComponents.OVERCHANTED.get(), List.of());
    }

    /** The stack's enchantments in tooltip order: the {@code tooltip_order} tag first (in the tag's order), then the rest as the component lists them. */
    public static List<Holder<Enchantment>> tooltipOrder(ItemStack stack, HolderLookup.Provider registries) {
        ItemEnchantments enchantments = enchantments(stack);
        List<Holder<Enchantment>> out = new ArrayList<>();
        HolderSet<Enchantment> first = registries.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.TOOLTIP_ORDER).map(set -> (HolderSet<Enchantment>) set)
                .orElse(HolderSet.direct());
        for (Holder<Enchantment> holder : first) {
            if (enchantments.getLevel(holder) > 0) {
                out.add(holder);
            }
        }
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (!out.contains(holder)) {
                out.add(holder);
            }
        }
        return out;
    }

    /** The first enchantment in tooltip order that has not been overchanted yet, or null. */
    @Nullable
    public static Holder<Enchantment> next(ItemStack stack, HolderLookup.Provider registries) {
        List<ResourceLocation> done = overchanted(stack);
        for (Holder<Enchantment> holder : tooltipOrder(stack, registries)) {
            if (holder.unwrapKey().map(k -> !done.contains(k.location())).orElse(false)) {
                return holder;
            }
        }
        return null;
    }

    /** True when the table could start on this stack: it has enchantments and one of them has not been raised. */
    public static boolean canStart(ItemStack stack, HolderLookup.Provider registries) {
        return !stack.isEmpty() && !enchantments(stack).isEmpty() && next(stack, registries) != null;
    }

    /** Raises {@code holder} by one level (no maximum) and records it. */
    public static void apply(ItemStack stack, Holder<Enchantment> holder) {
        EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(holder, mutable.getLevel(holder) + 1));
        holder.unwrapKey().ifPresent(key -> {
            List<ResourceLocation> done = new ArrayList<>(overchanted(stack));
            done.add(key.location());
            stack.set(TBDataComponents.OVERCHANTED.get(), List.copyOf(done));
        });
    }

    /** For the pack test: the registry access of a level or server. */
    public static HolderLookup.Provider lookup(RegistryAccess access) {
        return access;
    }
}
