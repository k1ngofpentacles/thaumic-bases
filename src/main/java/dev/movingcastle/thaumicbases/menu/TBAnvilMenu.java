package dev.movingcastle.thaumicbases.menu;

import dev.movingcastle.thaumicbases.block.TBAnvilBlock;
import dev.movingcastle.thaumicbases.registry.TBMenus;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * The anvil menu of the Thaumium and Void Anvils (D6, D7). It is vanilla's {@link AnvilMenu} (so the rename packet and everything that knows the
 * vanilla menu still work) with three changes of {@link #createResult()} and {@link #onTake}: the "too expensive" cutoff is {@link TBAnvilBlock.Kind#cap}
 * (60) instead of 40 (none for the void anvil), the repair penalty of the item is never raised, and the void anvil charges a flat 7 levels per job
 * ({@code ContainerThaumicAnvil}, {@code ContainerVoidAnvil}, 1.3.1710.4). Wear on the block uses {@link TBAnvilBlock#worn} and the kind's break chance.
 *
 * <p>Vanilla fixes {@code MenuType.ANVIL} in {@link AnvilMenu}'s constructor and hard-codes the cutoff of 40 in {@code createResult} and in
 * {@code AnvilScreen}, so this class overrides {@link #getType()} (the type the server tells the client to open) and the client uses
 * {@link dev.movingcastle.thaumicbases.client.TBAnvilScreen}. The vanilla item name field is private, so the menu keeps its own copy.
 */
public class TBAnvilMenu extends AnvilMenu {
    private final TBAnvilBlock.Kind kind;
    @Nullable
    private String name;

    public TBAnvilMenu(int id, Inventory inventory, ContainerLevelAccess access, TBAnvilBlock.Kind kind) {
        super(id, inventory, access);
        this.kind = kind;
    }

    public TBAnvilBlock.Kind kind() {
        return kind;
    }

    @Override
    public MenuType<?> getType() {
        return TBMenus.TYPES.get(kind).get();
    }

    @Override
    protected boolean isValidBlock(BlockState state) {
        return state.getBlock() instanceof TBAnvilBlock anvil && anvil.kind == kind;
    }

    /** The break chance of one use given vanilla's (0.04 for the thaumium anvil, 0.192 for the void one at vanilla's 0.12). */
    public static float breakChance(TBAnvilBlock.Kind kind, float vanilla) {
        return vanilla * kind.breakScale;
    }

    @Override
    public boolean setItemName(String requested) {
        String filtered = StringUtil.filterText(requested);
        if (filtered.length() <= MAX_NAME_LENGTH) {
            this.name = filtered;
        }
        return super.setItemName(requested);
    }

    @Override
    protected void onTake(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
            player.giveExperienceLevels(-getCost());
        }
        float breakChance = breakChance(kind, CommonHooks.onAnvilRepair(player, stack, inputSlots.getItem(0), inputSlots.getItem(1)));
        inputSlots.setItem(0, ItemStack.EMPTY);
        if (repairItemCountCost > 0) {
            ItemStack right = inputSlots.getItem(1);
            if (!right.isEmpty() && right.getCount() > repairItemCountCost) {
                right.shrink(repairItemCountCost);
                inputSlots.setItem(1, right);
            } else {
                inputSlots.setItem(1, ItemStack.EMPTY);
            }
        } else {
            inputSlots.setItem(1, ItemStack.EMPTY);
        }
        setMaximumCost(0);
        access.execute((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (!player.getAbilities().instabuild && state.getBlock() instanceof TBAnvilBlock anvil && player.getRandom().nextFloat() < breakChance) {
                BlockState worn = anvil.worn(state);
                if (worn == null) {
                    level.removeBlock(pos, false);
                    level.levelEvent(1029, pos, 0);
                } else {
                    level.setBlock(pos, worn, 2);
                    level.levelEvent(1030, pos, 0);
                }
            } else {
                level.levelEvent(1030, pos, 0);
            }
        });
    }

    @Override
    public void createResult() {
        ItemStack left = inputSlots.getItem(0);
        setMaximumCost(1);
        int extra = 0;
        long penalty = 0L;
        int renameCost = 0;
        if (!left.isEmpty()) {
            if (!CommonHooks.onAnvilChange(this, left, inputSlots.getItem(1), resultSlots, name, penalty, player)) {
                return;
            }
        }
        if (left.isEmpty() || !EnchantmentHelper.canStoreEnchantments(left)) {
            resultSlots.setItem(0, ItemStack.EMPTY);
            setMaximumCost(0);
            return;
        }
        ItemStack result = left.copy();
        ItemStack right = inputSlots.getItem(1);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(result));
        penalty += (long) left.getOrDefault(DataComponents.REPAIR_COST, 0) + (long) right.getOrDefault(DataComponents.REPAIR_COST, 0);
        repairItemCountCost = 0;
        boolean book = false;
        if (!right.isEmpty()) {
            book = right.has(DataComponents.STORED_ENCHANTMENTS);
            if (result.isDamageableItem() && result.getItem().isValidRepairItem(left, right)) {
                int step = Math.min(result.getDamageValue(), result.getMaxDamage() / 4);
                if (step <= 0) {
                    resultSlots.setItem(0, ItemStack.EMPTY);
                    setMaximumCost(0);
                    return;
                }
                int used;
                for (used = 0; step > 0 && used < right.getCount(); used++) {
                    result.setDamageValue(result.getDamageValue() - step);
                    extra++;
                    step = Math.min(result.getDamageValue(), result.getMaxDamage() / 4);
                }
                repairItemCountCost = used;
            } else {
                if (!book && (!result.is(right.getItem()) || !result.isDamageableItem())) {
                    resultSlots.setItem(0, ItemStack.EMPTY);
                    setMaximumCost(0);
                    return;
                }
                if (result.isDamageableItem() && !book) {
                    int leftLeft = left.getMaxDamage() - left.getDamageValue();
                    int rightLeft = right.getMaxDamage() - right.getDamageValue();
                    int bonus = rightLeft + result.getMaxDamage() * 12 / 100;
                    int newDamage = result.getMaxDamage() - (leftLeft + bonus);
                    if (newDamage < 0) {
                        newDamage = 0;
                    }
                    if (newDamage < result.getDamageValue()) {
                        result.setDamageValue(newDamage);
                        extra += 2;
                    }
                }
                ItemEnchantments incoming = EnchantmentHelper.getEnchantmentsForCrafting(right);
                boolean anyApplied = false;
                boolean anyRefused = false;
                for (Entry<Holder<Enchantment>> entry : incoming.entrySet()) {
                    Holder<Enchantment> holder = entry.getKey();
                    int have = enchantments.getLevel(holder);
                    int level = entry.getIntValue();
                    level = have == level ? level + 1 : Math.max(level, have);
                    Enchantment enchantment = holder.value();
                    boolean fits = left.supportsEnchantment(holder);
                    if (player.getAbilities().instabuild) {
                        fits = true;
                    }
                    for (Holder<Enchantment> other : enchantments.keySet()) {
                        if (!other.equals(holder) && !Enchantment.areCompatible(holder, other)) {
                            fits = false;
                            extra++;
                        }
                    }
                    if (!fits) {
                        anyRefused = true;
                    } else {
                        anyApplied = true;
                        if (level > enchantment.getMaxLevel()) {
                            level = enchantment.getMaxLevel();
                        }
                        enchantments.set(holder, level);
                        int weight = enchantment.getAnvilCost();
                        if (book) {
                            weight = Math.max(1, weight / 2);
                        }
                        extra += weight * level;
                    }
                }
                if (anyRefused && !anyApplied) {
                    resultSlots.setItem(0, ItemStack.EMPTY);
                    setMaximumCost(0);
                    return;
                }
            }
        }
        if (name != null && !StringUtil.isBlank(name)) {
            if (!name.equals(left.getHoverName().getString())) {
                renameCost = 1;
                extra += renameCost;
                result.set(DataComponents.CUSTOM_NAME, Component.literal(name));
            }
        } else if (left.has(DataComponents.CUSTOM_NAME)) {
            renameCost = 1;
            extra += renameCost;
            result.remove(DataComponents.CUSTOM_NAME);
        }
        if (book && !result.isBookEnchantable(right)) {
            result = ItemStack.EMPTY;
        }
        boolean refused = extra < 0;   // the void anvil and a stack of enchantable items
        int cost = (int) Mth.clamp(penalty + (long) Math.max(extra, 0), 0L, 2147483647L);
        setMaximumCost(cost);
        if (extra <= 0) {
            result = ItemStack.EMPTY;
        }
        if (kind.cap > 0) {
            if (renameCost == extra && renameCost > 0 && getCost() >= kind.cap) {
                setMaximumCost(kind.cap - 1);   // an exact rename never prices itself out, as vanilla's 39
            }
            if (getCost() >= kind.cap && !player.getAbilities().instabuild) {
                result = ItemStack.EMPTY;
            }
        } else if (refused) {
            result = ItemStack.EMPTY;
        }
        if (kind.flatCost > 0) {
            setMaximumCost(result.isEmpty() ? 0 : kind.flatCost);
        }
        if (!result.isEmpty()) {
            // the repair penalty of the item is never raised here (the original computed it and never stored it): the copy keeps its own
            EnchantmentHelper.setEnchantments(result, enchantments.toImmutable());
        }
        resultSlots.setItem(0, result);
        broadcastChanges();
    }
}
