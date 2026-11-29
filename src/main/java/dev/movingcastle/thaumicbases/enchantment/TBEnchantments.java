package dev.movingcastle.thaumicbases.enchantment;

import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * The five enchantments of Thaumic Bases (B8): Elder Wisdom, Eldritch Bane, Magic Touched, Tainted and Vaporising. They are datapack
 * enchantments ({@code data/thaumicbases/enchantment}); Eldritch Bane's damage is the data effect {@code minecraft:damage}, the rest is code in
 * {@link TBEnchantmentEffects}.
 */
public final class TBEnchantments {
    public static final ResourceKey<Enchantment> ELDER_KNOWLEDGE = key("elder_knowledge");
    public static final ResourceKey<Enchantment> ELDRITCH_BANE = key("eldritch_bane");
    public static final ResourceKey<Enchantment> MAGIC_TOUCH = key("magic_touch");
    public static final ResourceKey<Enchantment> TAINTED = key("tainted");
    public static final ResourceKey<Enchantment> VAPORISING = key("vaporising");

    private TBEnchantments() {
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, ThaumicBases.id(path));
    }

    /** The level of an enchantment on a stack, 0 when absent. */
    public static int level(ItemStack stack, ResourceKey<Enchantment> key) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (var entry : enchantments.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            if (holder.is(key)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }
}
