package dev.movingcastle.thaumicbases.enchantment;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionJobRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.SimpleRecipeSerializer;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTRecipeTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Infusion enchanting with real (registry) enchantments. Thaumaturge's own {@code infusion_enchantment} recipes only
 * apply its fixed set of infusion enchantments, so the five enchantments of Thaumic Bases use this
 * recipe, which reports Thaumaturge's infusion-enchantment recipe type: the infusion matrix, JEI and the research
 * pages all find it there. Costs scale with the next level and with the number of other enchantments, as
 * Thaumaturge's do, and each extra enchantment adds a chance of warping the item.
 * <p>Adapted from our Forbidden Magic adapter's {@code TtEnchantInfusion} (MIT, same author): Bases does not depend on it, so it carries its own copy.
 */
public final class TBEnchantInfusion implements InfusionJobRecipe {
    private static final float OTHER_ENCHANT_COST_STEP = 0.33F;

    public static final MapCodec<TBEnchantInfusion> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceKey.codec(Registries.ENCHANTMENT).fieldOf("enchantment").forGetter(r -> r.enchantment),
            Ingredient.CODEC.listOf(1, 64).fieldOf("components").forGetter(r -> r.components),
            AspectList.NON_EMPTY_CODEC.fieldOf("aspects").forGetter(r -> r.aspects),
            Ingredient.CODEC.fieldOf("display_catalyst").forGetter(r -> r.displayCatalyst),
            Codec.intRange(0, 100).optionalFieldOf("instability", 4).forGetter(r -> r.instability),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.research)
    ).apply(i, TBEnchantInfusion::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TBEnchantInfusion> STREAM_CODEC = StreamCodec.composite(
            ResourceKey.streamCodec(Registries.ENCHANTMENT), r -> r.enchantment,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.components,
            AspectList.STREAM_CODEC, r -> r.aspects,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.displayCatalyst,
            ByteBufCodecs.VAR_INT, r -> r.instability,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), r -> r.research,
            TBEnchantInfusion::new);

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "thaumicbases");
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TBEnchantInfusion>> SERIALIZER =
            SERIALIZERS.register("infusion_enchantment", () -> new SimpleRecipeSerializer<>(MAP_CODEC, STREAM_CODEC));

    private final ResourceKey<Enchantment> enchantment;
    private final List<Ingredient> components;
    private final AspectList aspects;
    private final Ingredient displayCatalyst;
    private final int instability;
    private final Optional<ResearchGate> research;

    public TBEnchantInfusion(ResourceKey<Enchantment> enchantment, List<Ingredient> components, AspectList aspects, Ingredient displayCatalyst,
            int instability, Optional<ResearchGate> research) {
        this.enchantment = enchantment;
        this.components = List.copyOf(components);
        this.aspects = aspects;
        this.displayCatalyst = displayCatalyst;
        this.instability = instability;
        this.research = research;
    }

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }

    private static int levelOf(ItemStack stack, ResourceKey<Enchantment> key) {
        ItemEnchantments enchantments = stack.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(key)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    private static int otherEnchantments(ItemStack stack, ResourceKey<Enchantment> key) {
        ItemEnchantments enchantments = stack.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        int others = 0;
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (!holder.is(key)) {
                others++;
            }
        }
        return others;
    }

    @Override
    public boolean matches(InfusionInput input, Level level) {
        ItemStack catalyst = input.catalyst();
        Optional<Holder.Reference<Enchantment>> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(this.enchantment);
        if (catalyst.isEmpty() || holder.isEmpty()) {
            return false;
        }
        Enchantment value = holder.get().value();
        int current = levelOf(catalyst, this.enchantment);
        if (current >= value.getMaxLevel() || !catalyst.supportsEnchantment(holder.get())) {
            return false;
        }
        if (current == 0) {
            ItemEnchantments existing = catalyst.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            if (!EnchantmentHelper.isEnchantmentCompatible(existing.keySet(), holder.get())) {
                return false;
            }
        }
        return this.matchComponents(input.components()) != null;
    }

    @Override
    public AspectList jobEssentia(InfusionInput input) {
        ItemStack catalyst = input.catalyst();
        float modifier = (levelOf(catalyst, this.enchantment) + 1) + otherEnchantments(catalyst, this.enchantment) * OTHER_ENCHANT_COST_STEP;
        AspectList out = AspectList.EMPTY;
        for (AspectInstance instance : this.aspects.entries()) {
            int amount = (int) (instance.amount() * modifier);
            if (amount > 0) {
                out = out.add(instance.aspect(), amount);
            }
        }
        return out;
    }

    @Override
    public ItemStack jobResult(InfusionInput input, RandomSource random, HolderLookup.Provider registries) {
        ItemStack out = input.catalyst().copyWithCount(1);
        Holder.Reference<Enchantment> holder = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(this.enchantment);
        int others = otherEnchantments(out, this.enchantment);
        if (random.nextInt(10) < others) {
            out.set(TTDataComponents.STACK_WARP.get(), out.getOrDefault(TTDataComponents.STACK_WARP.get(), 0) + 1);
        }
        out.enchant(holder, levelOf(out, this.enchantment) + 1);
        return out;
    }

    @Override
    public boolean exactResult() {
        return false;
    }

    @Override
    public ItemStack assemble(InfusionInput input, HolderLookup.Provider registries) {
        return this.jobResult(input, RandomSource.create(0L), registries);
    }

    @Override
    public Ingredient catalyst() {
        return this.displayCatalyst;
    }

    @Override
    public List<Ingredient> components() {
        return this.components;
    }

    @Override
    public AspectList aspects() {
        return this.aspects;
    }

    @Override
    public int instability() {
        return this.instability;
    }

    /** The display stack: the first catalyst option. Enchanting it would need registries, which this call lacks. */
    @Override
    public ItemStack resultItem() {
        return Arrays.stream(this.displayCatalyst.getItems()).findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY);
    }

    @Override
    public Optional<ResearchGate> researchGate() {
        return this.research;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<TBEnchantInfusion> getSerializer() {
        return SERIALIZER.get();
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public RecipeType<?> getType() {
        return (RecipeType) TTRecipeTypes.INFUSION_ENCHANTMENT.get();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }
}
