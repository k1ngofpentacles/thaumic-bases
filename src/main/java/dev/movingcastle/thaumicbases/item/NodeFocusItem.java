package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.items.IWarpingGear;
import dev.movingcastle.thaumicbases.node.NodeFocus;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** A Node Manipulator Focus ({@code ItemNodeFoci}): stack size 1, yellow name (the original's {@code §e}), carrying warp 1 (destruction) or 2 (taint). */
public class NodeFocusItem extends Item implements IWarpingGear {
    public final NodeFocus focus;

    public NodeFocusItem(NodeFocus focus, Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.UNCOMMON));
        this.focus = focus;
    }

    @Override
    public int warp(ItemStack stack, LivingEntity holder) {
        return focus.warp;
    }
}
