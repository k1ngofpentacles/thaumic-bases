package dev.movingcastle.thaumicbases.revolver;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionJobRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.SimpleRecipeSerializer;
import com.leclowndu93150.thaumaturge.registry.TTRecipeTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumicbases.item.RevolverItem;
import dev.movingcastle.thaumicbases.registry.TBItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * One upgrade of the revolver as an infusion ({@code RevolverInfusionRecipe}, Thaumic Bases 1.3.1710.4; design section 4), a job recipe the host's
 * infusion matrix runs: it matches a revolver in the centre when the next level is within the upgrade's maximum and no upgrade it owns conflicts, and
 * the output is the same stack with the level one higher. Like {@link dev.movingcastle.thaumicbases.enchantment.TBEnchantInfusion} it reports the host's
 * infusion-enchantment recipe type, so the matrix, JEI and the research pages find it. The research gate is the host's ({@code researchGate()}).
 * <ul>
 * <li>Aspect cost: the recipe's aspects times {@code 2^current level} (user, H1b: the original's code doubles it per level; its text said +1x).
 * <li>Instability: the recipe's (already on the host's scale) plus, for a revolver that has the upgrade at level L above zero, the upgrade's TC4
 * instability per level times L put through the same /2.5 rule ({@link #hostInstability}). Both through {@code instab()}, the lane's reading.
 * </ul>
 */
public final class RevolverUpgradeRecipe implements InfusionJobRecipe {
    public static final MapCodec<RevolverUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RevolverUpgrade.CODEC.fieldOf("upgrade").forGetter(r -> r.upgrade),
            Ingredient.CODEC.listOf(1, 64).fieldOf("components").forGetter(r -> r.components),
            AspectList.NON_EMPTY_CODEC.fieldOf("aspects").forGetter(r -> r.aspects),
            Ingredient.CODEC.fieldOf("display_catalyst").forGetter(r -> r.displayCatalyst),
            Codec.intRange(0, 100).optionalFieldOf("instability", 1).forGetter(r -> r.instability),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.research)
    ).apply(i, RevolverUpgradeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, RevolverUpgradeRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.map(RevolverUpgrade::byId, u -> u.id), r -> r.upgrade,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.components,
            AspectList.STREAM_CODEC, r -> r.aspects,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.displayCatalyst,
            ByteBufCodecs.VAR_INT, r -> r.instability,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), r -> r.research,
            RevolverUpgradeRecipe::new);

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "thaumicbases");
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RevolverUpgradeRecipe>> SERIALIZER =
            SERIALIZERS.register("revolver_upgrade", () -> new SimpleRecipeSerializer<>(MAP_CODEC, STREAM_CODEC));

    private final RevolverUpgrade upgrade;
    private final List<Ingredient> components;
    private final AspectList aspects;
    private final Ingredient displayCatalyst;
    private final int instability;
    private final Optional<ResearchGate> research;

    public RevolverUpgradeRecipe(RevolverUpgrade upgrade, List<Ingredient> components, AspectList aspects, Ingredient displayCatalyst, int instability,
            Optional<ResearchGate> research) {
        this.upgrade = upgrade;
        this.components = List.copyOf(components);
        this.aspects = aspects;
        this.displayCatalyst = displayCatalyst;
        this.instability = instability;
        this.research = research;
    }

    public RevolverUpgrade upgrade() {
        return this.upgrade;
    }

    /** The host-scale instability of the level already on the revolver: 0 for none, else {@code max(1, min(6, round(perLevel * level / 2.5)))}. */
    public static int hostInstability(RevolverUpgrade upgrade, int currentLevel) {
        if (currentLevel <= 0) {
            return 0;
        }
        return Math.max(1, Math.min(6, Math.round(upgrade.instabilityPerLevel * currentLevel / 2.5F)));
    }

    private int currentLevel(InfusionInput input) {
        return Revolvers.level(input.catalyst(), this.upgrade);
    }

    @Override
    public boolean matches(InfusionInput input, Level level) {
        ItemStack catalyst = input.catalyst();
        if (!(catalyst.getItem() instanceof RevolverItem)) {
            return false;
        }
        int current = this.currentLevel(input);
        if (current >= this.upgrade.maxLevel || Revolvers.conflict(catalyst, this.upgrade) != null) {
            return false;
        }
        return this.matchComponents(input.components()) != null;
    }

    @Override
    public AspectList jobEssentia(InfusionInput input) {
        int factor = 1 << Math.min(this.currentLevel(input), 16);
        AspectList out = AspectList.EMPTY;
        for (AspectInstance instance : this.aspects.entries()) {
            out = out.add(instance.aspect(), instance.amount() * factor);
        }
        return out;
    }

    @Override
    public int jobInstability(InfusionInput input) {
        return this.instability + hostInstability(this.upgrade, this.currentLevel(input));
    }

    @Override
    public ItemStack jobResult(InfusionInput input, RandomSource random, HolderLookup.Provider registries) {
        ItemStack out = input.catalyst().copyWithCount(1);
        Revolvers.setLevel(out, this.upgrade, Revolvers.level(out, this.upgrade) + 1);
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

    /** The display stack: a revolver with this upgrade at level 1. */
    @Override
    public ItemStack resultItem() {
        ItemStack stack = new ItemStack(TBItems.REVOLVER.get());
        Revolvers.setLevel(stack, this.upgrade, 1);
        return stack;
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
    public RecipeSerializer<RevolverUpgradeRecipe> getSerializer() {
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
