package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import dev.movingcastle.thaumicbases.registry.TBMaterials;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

/**
 * Thauminite armour (1.3's {@code ItemThauminiteArmor}): vis discount 5/2/3/1 percent per piece, 11 for the set. The host turns
 * {@link IVisDiscountGear} into its {@code vis_discount} attribute (and shows it in the attribute tooltip).
 */
public final class ThauminiteArmorItem extends ArmorItem implements IVisDiscountGear {
    public ThauminiteArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return TBMaterials.visDiscount(this.getType());
    }
}
