package dev.movingcastle.thaumicbases.ukulele;

import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;
import com.leclowndu93150.thaumaturge.content.effect.Effects;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumicbases.registry.TBAttachments;
import dev.movingcastle.thaumicbases.registry.TBDataComponents;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The nine ukuleles' effects (1.8.9 {@code ItemUkulele.onUsingTick}, lines 104-454), one pure static method each taking the level, the
 * player and the playing stack so tests can call them. {@link #run} is the per-tick dispatcher. Every payment is
 * {@link RechargeAccess#spendVis}; with too little vis nothing happens (the original needed every primal above zero).
 */
public final class UkuleleEffects {
    /** Colour of the electric ukulele's arcs (the original's 0.2, 0.5, 1.0). */
    private static final int ARC_COLOR = 0x3380FF;
    /** Chance per tick of a decorative arc to a random point (the original's 0.1, there drawn on the client). */
    private static final double RANDOM_ARC_CHANCE = 0.1D;

    private UkuleleEffects() {
    }

    /** The tick dispatcher: {@code remaining} is the use ticks left (counting down, as the original's {@code count}). */
    public static void run(ServerLevel level, Player player, ItemStack stack, UkuleleVariant variant, int remaining) {
        if (variant.interval <= 0 || RechargeAccess.storedVis(stack) <= 0 || remaining % variant.interval != 0) {
            return;
        }
        switch (variant) {
            case KNOWLEDGE -> knowledge(level, player, stack);
            case CALMING -> calming(level, player, stack);
            case ELECTRIC -> electric(level, player, stack);
            case RESISTANCE -> resistance(level, player, stack);
            case BUFFING -> buffing(level, player, stack);
            case CONFUSION -> confusion(level, player, stack);
            case GROWTH -> growth(level, player, stack);
            case LOVE -> love(level, player, stack);
            default -> {
            }
        }
    }

    /**
     * Whether a mob's strum phrase runs this variant's effect. Knowledge (experience for players) and resistance (health held across
     * ticks in the stack) only make sense for a player and are skipped; SIMPLE has none.
     */
    public static boolean mobRuns(UkuleleVariant variant) {
        return switch (variant) {
            case CALMING, ELECTRIC, BUFFING, CONFUSION, GROWTH, LOVE -> true;
            default -> false;
        };
    }

    /**
     * The mob form of one strum: the variant's effect once, as if its interval had come, around the mob. Payment is the caller's (a flat
     * {@code variant.cost} per song from the mob's budget), so the cores are handed a payer that always agrees.
     */
    public static void runOnce(ServerLevel level, LivingEntity mob, UkuleleVariant variant) {
        BooleanSupplier free = () -> true;
        switch (variant) {
            case CALMING -> calmingCore(level, mob, free);
            case ELECTRIC -> electricCore(level, mob, free);
            case BUFFING -> buffingCore(level, mob, free);
            case CONFUSION -> confusionCore(level, mob, free);
            case GROWTH -> growthCore(level, mob, free);
            case LOVE -> loveCore(level, mob, free);
            default -> {
            }
        }
    }

    private static DamageSource attackBy(ServerLevel level, LivingEntity user) {
        return user instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(user);
    }

    private static AABB around(LivingEntity player, double horizontal, double vertical) {
        Vec3 p = player.position();
        return new AABB(p.x - horizontal, p.y - vertical, p.z - horizontal, p.x + horizontal, p.y + vertical, p.z + horizontal);
    }

    private static boolean pay(ItemStack stack, UkuleleVariant variant) {
        return RechargeAccess.spendVis(stack, variant.cost);
    }

    /** Raises a mob effect to at least {@code ticks}, or lengthens the one present by {@code ticks} (the original's reflective +N). */
    private static void giveOrExtend(LivingEntity target, Holder<MobEffect> effect, int ticks) {
        MobEffectInstance present = target.getEffect(effect);
        if (present == null) {
            target.addEffect(new MobEffectInstance(effect, ticks, 0, true, false));
        } else {
            target.addEffect(new MobEffectInstance(effect, present.getDuration() + ticks, present.getAmplifier(), true, false));
        }
    }

    // ------------------------------------------------------------------ knowledge (every 80 ticks)

    /** Each player within 8 (the player always, others half the time) gets 1-3 experience; one payment per orb, orbs at the player. */
    public static void knowledge(ServerLevel level, Player player, ItemStack stack) {
        for (Player p : level.getEntitiesOfClass(Player.class, around(player, 8.0D, 8.0D))) {
            boolean add = p == player || level.random.nextBoolean();
            if (add) {
                int amount = level.random.nextInt(3) + 1;
                if (pay(stack, UkuleleVariant.KNOWLEDGE)) {
                    ExperienceOrb.award(level, player.position(), amount);
                }
            }
        }
    }

    // ------------------------------------------------------------------ calming (every 20 ticks)

    /** Each player within 4: warp ward for 200 ticks, or 120 ticks longer when it is already on; one payment per player. */
    public static void calming(ServerLevel level, Player player, ItemStack stack) {
        calmingCore(level, player, () -> pay(stack, UkuleleVariant.CALMING));
    }

    /**
     * Who a calming or buffing song reaches within 4: for a player, every player (the original); for a mob, its own side only (user,
     * 2026-12-01): mobs, never players, hostile with hostile and the rest with the rest, the caster included.
     */
    private static List<? extends LivingEntity> sideOf(ServerLevel level, LivingEntity user) {
        if (user instanceof Player) {
            return level.getEntitiesOfClass(Player.class, around(user, 4.0D, 4.0D));
        }
        boolean hostile = user instanceof Enemy;
        return level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, around(user, 4.0D, 4.0D), e -> (e instanceof Enemy) == hostile);
    }

    private static void calmingCore(ServerLevel level, LivingEntity user, BooleanSupplier pay) {
        for (LivingEntity p : sideOf(level, user)) {
            if (pay.getAsBoolean()) {
                MobEffectInstance present = p.getEffect(TTMobEffects.WARP_WARD);
                if (present == null) {
                    p.addEffect(new MobEffectInstance(TTMobEffects.WARP_WARD, 200, 0, true, false));
                } else {
                    p.addEffect(new MobEffectInstance(TTMobEffects.WARP_WARD, present.getDuration() + 120, present.getAmplifier(), true, false));
                }
            }
        }
    }

    // ------------------------------------------------------------------ electric (every tick)

    /** The first living entity on the look line within 16 that is not in its hurt flash takes 6 damage, an arc and the jacobs sound. */
    public static void electric(ServerLevel level, Player player, ItemStack stack) {
        electricCore(level, player, () -> pay(stack, UkuleleVariant.ELECTRIC));
    }

    private static void electricCore(ServerLevel level, LivingEntity player, BooleanSupplier pay) {
        RandomSource random = level.random;
        if (random.nextDouble() <= RANDOM_ARC_CHANCE) {
            Vec3 to = player.position().add((random.nextDouble() - random.nextDouble()) * 16.0D, (random.nextDouble() - random.nextDouble()) * 16.0D,
                    (random.nextDouble() - random.nextDouble()) * 16.0D);
            Effects.arcBolt(level, player.position().add(0.0D, 0.5D, 0.0D)).to(to).color(ARC_COLOR).send();
        }
        Vec3 look = player.getLookAngle();
        for (int i = 1; i <= 16; i++) {
            double x = look.x * i + player.getX();
            double y = look.y * i + player.getY() + player.getEyeHeight();
            double z = look.z * i + player.getZ();
            AABB box = new AABB(x - 0.5D, y - 0.5D, z - 0.5D, x + 0.5D, y + 0.5D, z + 0.5D);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (e != player && e.isAlive() && e.hurtTime <= 0) {
                    if (pay.getAsBoolean()) {
                        e.hurt(attackBy(level, player), 6.0F);
                        Vec3 target = e.position().add(0.0D, e.getBbHeight() / 2.0D, 0.0D);
                        Effects.arcBolt(level, player.position().add(0.0D, 0.5D, 0.0D)).to(target).color(ARC_COLOR).send();
                        level.playSound(null, player.getX(), player.getY(), player.getZ(), TTSounds.JACOBS.get(), SoundSource.PLAYERS, 1.0F,
                                random.nextFloat() * 2.0F);
                        level.playSound(null, e.getX(), e.getY(), e.getZ(), TTSounds.JACOBS.get(), SoundSource.PLAYERS, 1.0F, random.nextFloat() * 2.0F);
                    }
                    return;   // the original stops at the first entity found, paid or not
                }
            }
        }
    }

    // ------------------------------------------------------------------ resistance (every 10 ticks)

    /**
     * The player's health is pinned at what it was when playing began: with a stored value, a payment sets health back to it, whether it
     * fell or rose (the original's code let it rise; the user chose the research text). The first call stores it.
     */
    public static void resistance(ServerLevel level, Player player, ItemStack stack) {
        Float frozen = stack.get(TBDataComponents.FROZEN_HEALTH.get());
        if (frozen == null) {
            stack.set(TBDataComponents.FROZEN_HEALTH.get(), player.getHealth());
        } else if (pay(stack, UkuleleVariant.RESISTANCE)) {
            // user deviation (2026-11-28, follow the research text): pinned both ways, a heal never raises the held value
            if (player.getHealth() != frozen) {
                player.setHealth(frozen);
            }
        }
    }

    /** Playing stopped: the held health is forgotten. */
    public static void releaseResistance(ItemStack stack) {
        stack.remove(TBDataComponents.FROZEN_HEALTH.get());
    }

    // ------------------------------------------------------------------ buffing (every 100 ticks)

    /** Each player within 4 gets strength, speed, haste, night vision, water breathing and regeneration for 600 ticks (+600 if present). */
    public static void buffing(ServerLevel level, Player player, ItemStack stack) {
        buffingCore(level, player, () -> pay(stack, UkuleleVariant.BUFFING));
    }

    private static void buffingCore(ServerLevel level, LivingEntity user, BooleanSupplier pay) {
        List<Holder<MobEffect>> effects = List.of(MobEffects.DAMAGE_BOOST, MobEffects.MOVEMENT_SPEED, MobEffects.DIG_SPEED, MobEffects.NIGHT_VISION,
                MobEffects.WATER_BREATHING, MobEffects.REGENERATION);
        for (LivingEntity p : sideOf(level, user)) {
            if (pay.getAsBoolean()) {
                for (Holder<MobEffect> effect : effects) {
                    giveOrExtend(p, effect, 600);
                }
            }
        }
    }

    // ------------------------------------------------------------------ confusion (every 20 ticks)

    /**
     * The first entity on the look line within 8: an animal is hurt for 0 damage, a monster takes a random creature within 16 (6
     * vertically) as its attacker, a player gets blindness and nausea for 100 ticks. One payment, spent on the first entity found.
     */
    public static void confusion(ServerLevel level, Player player, ItemStack stack) {
        confusionCore(level, player, () -> pay(stack, UkuleleVariant.CONFUSION));
    }

    private static void confusionCore(ServerLevel level, LivingEntity player, BooleanSupplier pay) {
        Vec3 look = player.getLookAngle();
        for (int i = 1; i <= 8; i++) {
            double x = look.x * i + player.getX();
            double y = look.y * i + player.getY() + player.getEyeHeight();
            double z = look.z * i + player.getZ();
            AABB box = new AABB(x - 0.5D, y - 0.5D, z - 0.5D, x + 0.5D, y + 0.5D, z + 0.5D);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (e != player && e.isAlive()) {
                    if (pay.getAsBoolean()) {
                        if (e instanceof Animal animal) {
                            animal.hurt(attackBy(level, player), 0.0F);
                        }
                        if (e instanceof Enemy) {
                            AABB near = new AABB(e.getX() - 16.0D, e.getY() - 6.0D, e.getZ() - 16.0D, e.getX() + 16.0D, e.getY() + 6.0D, e.getZ() + 16.0D);
                            List<LivingEntity> others = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, near));
                            others.remove(player);
                            others.remove(e);
                            if (!others.isEmpty()) {
                                LivingEntity other = others.get(level.random.nextInt(others.size()));
                                e.setLastHurtByMob(other);
                                e.setLastHurtMob(other);
                            }
                        }
                        if (e instanceof Player) {
                            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, true, false));
                            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, true, false));
                        }
                    }
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ growth (every 10 ticks)

    /** Random-ticks the plants found by 64 tries within 6 blocks of the player at the player's height; one payment for the whole pulse. */
    public static void growth(ServerLevel level, Player player, ItemStack stack) {
        growthCore(level, player, () -> pay(stack, UkuleleVariant.GROWTH));
    }

    private static void growthCore(ServerLevel level, LivingEntity player, BooleanSupplier pay) {
        if (!pay.getAsBoolean()) {
            return;
        }
        RandomSource random = level.random;
        for (int i = 0; i < 64; i++) {
            int dx = Mth.floor(player.getX() + (random.nextDouble() - random.nextDouble()) * 6.0D);
            int dy = Mth.floor(player.getY());
            int dz = Mth.floor(player.getZ() + (random.nextDouble() - random.nextDouble()) * 6.0D);
            BlockPos pos = new BlockPos(dx, dy, dz);
            BlockState state = level.getBlockState(pos);
            if (isPlant(state.getBlock())) {
                state.randomTick(level, pos, random);
            }
        }
    }

    /** The original's {@code IPlantable} (gone in 1.21): bushes (crops, saplings, flowers, stems, grass), sugar cane and cactus. */
    public static boolean isPlant(Block block) {
        return block instanceof BushBlock || block instanceof SugarCaneBlock || block instanceof CactusBlock;
    }

    // ------------------------------------------------------------------ love (every 10 ticks)

    /** One random animal within 16 (4 vertically) that is not in love falls in love with the player; one payment per pulse. */
    public static void love(ServerLevel level, Player player, ItemStack stack) {
        loveCore(level, player, () -> pay(stack, UkuleleVariant.LOVE));
    }

    private static void loveCore(ServerLevel level, LivingEntity player, BooleanSupplier pay) {
        if (!pay.getAsBoolean()) {
            return;
        }
        List<Animal> animals = new ArrayList<>(level.getEntitiesOfClass(Animal.class, around(player, 16.0D, 4.0D)));
        animals.removeIf(a -> a.isInLove() || !a.isAlive());
        if (!animals.isEmpty()) {
            animals.get(level.random.nextInt(animals.size())).setInLove(player instanceof Player p ? p : null);
        }
    }

    // ================================================================== targeted cores (U-1: the song spell parts)
    // Each acts on the target a spell delivery hands over, not on the player's surroundings; no vis is paid here (the spell pays). A target
    // of the wrong kind is a no-op.

    /** The electric song's damage per arc, flat; power adds arcs, not damage (user card 2, decisions 27bc917). */
    public static final float ELECTRIC_DAMAGE = 6.0F;
    /** PROVISIONAL(song-numbers): one step of the resistance part's {@code duration} setting, in ticks. */
    public static final int RESISTANCE_STEP_TICKS = 40;

    /** A player hit gains 1-3 experience (orbs at the player). */
    public static void knowledgeAt(ServerLevel level, @Nullable LivingEntity caster, Entity target) {
        if (target instanceof Player player) {
            ExperienceOrb.award(level, player.position(), level.random.nextInt(3) + 1);
        }
    }

    /** A player hit gets the warp ward for 200 ticks, or 120 ticks longer when already warded. */
    public static void calmingAt(ServerLevel level, @Nullable LivingEntity caster, Entity target) {
        if (target instanceof Player p) {
            MobEffectInstance present = p.getEffect(TTMobEffects.WARP_WARD);
            int ticks = present == null ? 200 : present.getDuration() + 120;
            p.addEffect(new MobEffectInstance(TTMobEffects.WARP_WARD, ticks, present == null ? 0 : present.getAmplifier(), true, false));
        }
    }

    /**
     * The struck living target takes a bolt of {@link #ELECTRIC_DAMAGE} (an arc from the caster, or from above the target) and the jacobs sound. Each further
     * potency level ({@link UkuleleChain#arcs}) sends one more arc from the last creature hit to the nearest unhit hostile within
     * {@link UkuleleChain#ELECTRIC_CHAIN_RANGE}, also for {@link #ELECTRIC_DAMAGE}; with none left it strikes the last creature again for half if that is
     * hostile, else the remaining arcs fizzle (user card 2, 2026-12-03). The immunity window is cleared only for a repeat hit within the cast, as {@code ConcentratedTaintItem.slay} does.
     */
    public static void electricAt(ServerLevel level, @Nullable LivingEntity caster, Entity target, float power) {
        if (!(target instanceof LivingEntity first) || !first.isAlive() || first == caster) {
            return;
        }
        RandomSource random = level.random;
        net.minecraft.world.damagesource.DamageSource source =
                caster instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().magic();
        Set<Integer> hit = new HashSet<>();
        LivingEntity last = first;
        Vec3 from = null;
        for (int arc = 0, arcs = UkuleleChain.arcs(power); arc < arcs; arc++) {
            LivingEntity victim = first;
            float damage = ELECTRIC_DAMAGE;
            if (arc > 0) {
                List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, last.getBoundingBox().inflate(UkuleleChain.ELECTRIC_CHAIN_RANGE),
                        LivingEntity::isAlive);
                victim = UkuleleChain.next(near, last, hit, caster);
                if (victim == null) {
                    if (!(last instanceof Enemy) || !last.isAlive()) {
                        break;
                    }
                    victim = last;
                    damage = ELECTRIC_DAMAGE * UkuleleChain.REPEAT_FACTOR;
                }
            }
            if (hit.contains(victim.getId())) {
                victim.invulnerableTime = 0;   // only this cast's own repeat hit skips the i-frames; a first hit keeps vanilla's
            }
            victim.hurt(source, damage);
            hit.add(victim.getId());
            Vec3 end = victim.position().add(0.0D, victim.getBbHeight() / 2.0D, 0.0D);
            if (arc == 0) {
                from = caster != null ? caster.position().add(0.0D, 0.5D, 0.0D) : end.add(0.0D, 2.0D, 0.0D);
                Effects.arcBolt(level, from).to(end).color(ARC_COLOR).send();
                level.playSound(null, from.x, from.y, from.z, TTSounds.JACOBS.get(), SoundSource.PLAYERS, 1.0F, random.nextFloat() * 2.0F);
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), TTSounds.JACOBS.get(), SoundSource.PLAYERS, 1.0F, random.nextFloat() * 2.0F);
            } else {
                Effects.arcBolt(level, last.position().add(0.0D, last.getBbHeight() / 2.0D, 0.0D)).to(end).color(ARC_COLOR).send();
            }
            last = victim;
        }
    }

    /** Pins a living target's health at its current value for {@code ticks} (neither drops nor rises); enforced by {@code HealthPin}. */
    public static void resistanceAt(ServerLevel level, @Nullable LivingEntity caster, Entity target, int ticks) {
        if (target instanceof LivingEntity living && living.isAlive()) {
            living.setData(TBAttachments.HEALTH_PIN.get(), new HealthPin(level.getGameTime() + ticks, living.getHealth()));
        }
    }

    /** A player hit gets strength, speed, haste, night vision, water breathing and regeneration for 600 ticks (+600 if present). */
    public static void buffingAt(ServerLevel level, @Nullable LivingEntity caster, Entity target) {
        if (target instanceof Player p) {
            for (Holder<MobEffect> effect : List.of(MobEffects.DAMAGE_BOOST, MobEffects.MOVEMENT_SPEED, MobEffects.DIG_SPEED, MobEffects.NIGHT_VISION,
                    MobEffects.WATER_BREATHING, MobEffects.REGENERATION)) {
                giveOrExtend(p, effect, 600);
            }
        }
    }

    /** An animal is hurt for 0; a monster takes a random creature within 16 (6 vertically) as its attacker; a player is blinded and nauseated 100 ticks. */
    public static void confusionAt(ServerLevel level, @Nullable LivingEntity caster, Entity target) {
        if (!(target instanceof LivingEntity e) || !e.isAlive() || e == caster) {
            return;
        }
        if (e instanceof Animal animal) {
            animal.hurt(caster instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().magic(), 0.0F);
        }
        if (e instanceof Enemy) {
            AABB near = new AABB(e.getX() - 16.0D, e.getY() - 6.0D, e.getZ() - 16.0D, e.getX() + 16.0D, e.getY() + 6.0D, e.getZ() + 16.0D);
            List<LivingEntity> others = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, near));
            others.remove(caster);
            others.remove(e);
            if (!others.isEmpty()) {
                LivingEntity other = others.get(level.random.nextInt(others.size()));
                e.setLastHurtByMob(other);
                e.setLastHurtMob(other);
            }
        }
        if (e instanceof Player) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, true, false));
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, true, false));
        }
    }

    /** 64 random-tick tries on plants within 6 blocks of {@code point}, at the point's height (an entity hit gives its position). */
    public static void growthAt(ServerLevel level, Vec3 point) {
        RandomSource random = level.random;
        for (int i = 0; i < 64; i++) {
            int dx = Mth.floor(point.x + (random.nextDouble() - random.nextDouble()) * 6.0D);
            int dy = Mth.floor(point.y);
            int dz = Mth.floor(point.z + (random.nextDouble() - random.nextDouble()) * 6.0D);
            BlockPos pos = new BlockPos(dx, dy, dz);
            BlockState state = level.getBlockState(pos);
            if (isPlant(state.getBlock())) {
                state.randomTick(level, pos, random);
            }
        }
    }

    /**
     * An animal hit falls in love (with the caster when a player); any other target: the nearest animal within 4 of {@code point} that is not in love
     * falls in love. Reading of the design table, "an animal hit falls in love (else the nearest within 4 of the point)".
     */
    public static void loveAt(ServerLevel level, @Nullable LivingEntity caster, Entity target, Vec3 point) {
        Player lover = caster instanceof Player p ? p : null;
        if (target instanceof Animal animal) {
            if (animal.isAlive() && !animal.isInLove()) {
                animal.setInLove(lover);
            }
            return;
        }
        AABB box = new AABB(point.x - 4.0D, point.y - 4.0D, point.z - 4.0D, point.x + 4.0D, point.y + 4.0D, point.z + 4.0D);
        Animal best = null;
        double bestDist = 16.0D;
        for (Animal a : level.getEntitiesOfClass(Animal.class, box)) {
            double d = a.position().distanceToSqr(point);
            if (a.isAlive() && !a.isInLove() && d <= bestDist) {
                best = a;
                bestDist = d;
            }
        }
        if (best != null) {
            best.setInLove(lover);
        }
    }

    /** Dispatches the variant's targeted core ({@code point} is the delivery's hit point; SIMPLE does nothing). */
    public static void applyAt(ServerLevel level, UkuleleVariant variant, @Nullable LivingEntity caster, @Nullable Entity target, Vec3 point,
            float power, int resistanceTicks) {
        switch (variant) {
            case KNOWLEDGE -> knowledgeAt(level, caster, target);
            case CALMING -> calmingAt(level, caster, target);
            case ELECTRIC -> electricAt(level, caster, target, power);
            case RESISTANCE -> resistanceAt(level, caster, target, resistanceTicks);
            case BUFFING -> buffingAt(level, caster, target);
            case CONFUSION -> confusionAt(level, caster, target);
            case GROWTH -> growthAt(level, point);
            case LOVE -> loveAt(level, caster, target, point);
            default -> {
            }
        }
    }
}
