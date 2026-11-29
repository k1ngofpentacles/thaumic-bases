package dev.movingcastle.thaumicbases.revolver;

import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.Tags;

/**
 * The revolver's damage (pure, for the tests): 14, the "start" multipliers of every upgrade, then the "end" ones (Primal's x2), as the original's
 * {@code modifyDamage_start} and {@code modifyDamage_end}. All the multipliers commute, so the upgrades are applied in the enum's order.
 * The original used {@code Math.pow((double) 1.1F, level)}; the same float constants are kept so the numbers match to the last digit.
 */
public final class RevolverDamage {
    public static final float BASE_DAMAGE = 14.0F;
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, ThaumicBases.id("revolver"));
    /** Silver: undead, Witchery's demons, vampires and werewolves (H2); the tag lists the Witchery entries as optional. */
    public static final TagKey<EntityType<?>> SILVER_TARGETS = TagKey.create(Registries.ENTITY_TYPE, ThaumicBases.id("revolver_silver_targets"));
    public static final TagKey<EntityType<?>> ARTHROPODS = TagKey.create(Registries.ENTITY_TYPE,
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("sensitive_to_bane_of_arthropods"));
    public static final TagKey<EntityType<?>> ELDRITCH_TARGETS = TagKey.create(Registries.ENTITY_TYPE, ThaumicBases.id("eldritch_bane_targets"));

    private RevolverDamage() {
    }

    /**
     * Silver's targets. The single hook for the Witchery werewolf <em>players</em> (design section 8): the lane extends this body once it has
     * the transformation attachment; mobs are in the tag.
     */
    public static boolean isSilverTarget(LivingEntity target) {
        return target.getType().is(SILVER_TARGETS)
                || target instanceof Player player && dev.movingcastle.thaumicbases.compat.witchery.WitcheryWerewolves.isWerewolf(player);
    }

    public static boolean isArthropod(LivingEntity target) {
        return target.getType().is(ARTHROPODS);
    }

    public static boolean isEldritch(LivingEntity target) {
        return target.getType().is(ELDRITCH_TARGETS);
    }

    /** A boss: the {@code c:bosses} tag (the original: {@code IBossDisplayData}). */
    public static boolean isBoss(LivingEntity target) {
        return target.getType().is(Tags.EntityTypes.BOSSES);
    }

    public static boolean isTainted(LivingEntity target) {
        return MobTraits.isTainted(target);
    }

    private static float grow(float damage, float factor, int level) {
        return (float) ((double) damage * Math.pow(factor, level));
    }

    /** The damage one bullet deals to {@code target} with these upgrades. */
    public static float damage(Map<RevolverUpgrade, Integer> upgrades, LivingEntity target) {
        float damage = BASE_DAMAGE;
        for (RevolverUpgrade u : RevolverUpgrade.values()) {
            int level = upgrades.getOrDefault(u, 0);
            if (level <= 0) {
                continue;
            }
            switch (u) {
                case POWER -> damage = grow(damage, 1.1F, level);
                case SILVER -> {
                    if (isSilverTarget(target)) {
                        damage = grow(damage, 1.2F, level);
                    }
                }
                case BANE_OF_ARTHROPODS -> {
                    if (isArthropod(target)) {
                        damage = grow(damage, 1.2F, level);
                    }
                }
                case BANE_OF_ELDRITCH -> {
                    if (isEldritch(target)) {
                        damage = grow(damage, 1.2F, level);
                    }
                }
                case DUELING -> {
                    if (target instanceof Player) {
                        damage = grow(damage, 1.2F, level);
                    }
                }
                case ELDRITCH -> damage = isBoss(target) ? grow(damage, 1.3F, level) : damage / 1.2F;
                case PIERCING -> damage = damage * 1.1F;
                case TAINTED -> damage = isTainted(target) ? damage / 1.6F : grow(damage, 1.2F, level);
                default -> {
                }
            }
        }
        if (upgrades.getOrDefault(RevolverUpgrade.PRIMAL, 0) > 0) {
            damage *= 2.0F;
        }
        return damage;
    }

    /** Bullet speed in blocks per tick: 4.5 (the original's x3 on the throwable's 1.5) times 1.09 per Speed level. */
    public static double speed(Map<RevolverUpgrade, Integer> upgrades) {
        return 4.5D * Math.pow(1.09F, upgrades.getOrDefault(RevolverUpgrade.SPEED, 0));
    }
}
