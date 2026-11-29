package dev.movingcastle.thaumicbases.registry;

import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Thauminite's tool tier, armour material and wand cap (B3). Numbers are 1.3's ({@code TBItems.java:48-67}): tool material
 * (harvest level 3, 974 uses, speed 7.0, damage 2.8, enchantability 15), armour {@code ATHAUMINITE} (durability factor 27,
 * defence 3/8/6/3, enchantability 17), cap {@code TBItems.java:205-206}.
 */
public final class TBMaterials {
    public static final TagKey<Item> INGOTS = TagKey.create(Registries.ITEM, ThaumicBases.cid("ingots/thauminite"));
    public static final int TOOL_DURABILITY = 974;
    public static final int ARMOR_DURABILITY_FACTOR = 27;

    /** Diamond harvest level (the 1.7.10 level 3). */
    public static final Tier TOOL = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, TOOL_DURABILITY, 7.0F, 2.8F, 15,
            () -> Ingredient.of(INGOTS));

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ThaumicBases.MODID);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ARMOR = ARMOR_MATERIALS.register("thauminite", () -> new ArmorMaterial(
            Map.of(ArmorItem.Type.BOOTS, 3, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.HELMET, 3),
            17, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(INGOTS),
            List.of(new ArmorMaterial.Layer(ThaumicBases.id("thauminite"))), 1.0F, 0.0F));

    /**
     * B7: the bloody robes' material ({@code TBItems.java:50}, "TBBLOODY": durability factor 21, defence 2/6/5/2, enchantability 21), repaired with
     * bloody fabric. F4: worn look is the host robe's texture recoloured red (first layer, ours) under the host's own trim layer (second, by reference).
     */
    public static final int BLOODY_DURABILITY_FACTOR = 21;
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BLOODY = ARMOR_MATERIALS.register("bloody", () -> new ArmorMaterial(
            Map.of(ArmorItem.Type.BOOTS, 2, ArmorItem.Type.LEGGINGS, 5, ArmorItem.Type.CHESTPLATE, 6, ArmorItem.Type.HELMET, 2),
            21, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(TBItems.BLOODY_FABRIC.get()),
            List.of(new ArmorMaterial.Layer(ThaumicBases.id("bloody"), "", false),
                    new ArmorMaterial.Layer(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumaturge", "robes"), "_over", false)),
            0.0F, 0.0F));

    /** Vis discount per piece (percent): helmet 5, chestplate 2, leggings 3, boots 1 ({@code ItemThauminiteArmor}). */
    public static int visDiscount(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 5;
            case CHESTPLATE -> 2;
            case LEGGINGS -> 3;
            case BOOTS -> 1;
            default -> 0;
        };
    }

    public static final DeferredRegister<WandCap> CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, ThaumicBases.MODID);
    /** 0.85 cost modifier, craft cost 6 (the host's thaumium cap is 0.9 and 6; this one is better, as in the original). */
    public static final DeferredHolder<WandCap, WandCap> CAP = CAPS.register("thauminite", () -> new WandCap(0.85F, List.of(), 0.0F, 6,
            ThaumicBases.id("textures/models/wand_cap_thauminite.png")));

    /** B4, decision D1 A: brass between gold (1.0, 3) and thaumium (0.9, 6), as Thaumcraft 5 ranks it. Cost 0.95 on every aspect, craft cost 4. */
    public static final DeferredHolder<WandCap, WandCap> CAP_BRASS = CAPS.register("brass", () -> new WandCap(0.95F, List.of(), 0.0F, 4,
            ThaumicBases.id("textures/models/wand_cap_brass.png")));

    public static Holder<ArmorMaterial> armor() {
        return ARMOR;
    }

    private TBMaterials() {
    }
}
