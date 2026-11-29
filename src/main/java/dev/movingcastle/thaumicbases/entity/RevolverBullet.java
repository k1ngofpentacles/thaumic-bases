package dev.movingcastle.thaumicbases.entity;

import com.leclowndu93150.thaumaturge.content.particle.SparkleParticleOptions;
import dev.movingcastle.thaumicbases.revolver.BulletTrace;
import dev.movingcastle.thaumicbases.revolver.RevolverDamage;
import dev.movingcastle.thaumicbases.revolver.RevolverUpgrade;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The revolver's bullet (the original's {@code EntityRevolverBullet}, an {@code EntityThrowable}): invisible, 4.5 blocks a tick times 1.09 per Speed level,
 * the original's 0.99 drag (0.8 in water) and gravity 0.01, gone at age 200. It flies the way the original did, in one sweep a tick through
 * {@link BulletTrace} (shatters glass, stops at stone, strikes the first creature, goes on with Piercing). Primal has no entity: see
 * {@link BulletTrace#primal}. It keeps its upgrades, so the damage is the revolver's as it was when it left the barrel.
 */
public class RevolverBullet extends Projectile {
    /** The original's {@code EntityThrowable} gravity for this bullet. */
    public static final double GRAVITY = 0.01D;
    public static final double DRAG = 0.99D;
    public static final double WATER_DRAG = 0.8D;
    public static final int MAX_AGE = 200;
    /** The trail on the client: the host's sparkle particle (the original used Thaumcraft's sparkle type 4). PROVISIONAL(look): the chief or part B may recolour it. */
    private static final int TRAIL_COLOUR = 0xFFE9B8;

    private Map<RevolverUpgrade, Integer> upgrades = new EnumMap<>(RevolverUpgrade.class);
    /** Creatures this bullet has struck already (Piercing keeps going; none is struck twice). */
    private final Set<Integer> struck = new HashSet<>();

    public RevolverBullet(EntityType<? extends RevolverBullet> type, Level level) {
        super(type, level);
    }

    /** A bullet leaving {@code shooter}'s eye along its look, with the revolver's upgrades. */
    public RevolverBullet(Level level, LivingEntity shooter, Map<RevolverUpgrade, Integer> upgrades) {
        super(dev.movingcastle.thaumicbases.registry.TBEntities.REVOLVER_BULLET.get(), level);
        this.upgrades = new EnumMap<>(RevolverUpgrade.class);
        this.upgrades.putAll(upgrades);
        this.setOwner(shooter);
        this.setPos(shooter.getX(), shooter.getEyeY() - 0.1D, shooter.getZ());
        Vec3 look = shooter.getLookAngle();
        this.shoot(look.x, look.y, look.z, (float) RevolverDamage.speed(this.upgrades), 1.0F);
    }

    public Map<RevolverUpgrade, Integer> upgrades() {
        return this.upgrades;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 delta = this.getDeltaMovement();
        Vec3 from = this.position();
        Vec3 to = from.add(delta);
        if (this.level() instanceof ServerLevel level) {
            if (this.tickCount >= MAX_AGE || !(this.getOwner() instanceof LivingEntity shooter)) {
                this.discard();
                return;
            }
            BulletTrace.Outcome outcome = BulletTrace.sweep(level, this, shooter, this.upgrades, from, to, false, this.struck);
            if (outcome.died()) {
                this.discard();
                return;
            }
        } else {
            this.trail(from, delta);
        }
        this.setPos(to);
        double drag = this.isInWater() ? WATER_DRAG : DRAG;
        this.setDeltaMovement(delta.scale(drag).add(0.0D, -GRAVITY, 0.0D));
    }

    /** Two sparkles a tick, one at the bullet and one a little behind it (the original's pair). */
    private void trail(Vec3 at, Vec3 delta) {
        SparkleParticleOptions sparkle = new SparkleParticleOptions(0xFF000000 | TRAIL_COLOUR, 0.4F, 0, 0.9F, 0.0F, 6, false);
        this.level().addParticle(sparkle, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
        this.level().addParticle(sparkle, at.x - delta.x / 20.0D, at.y - delta.y / 20.0D, at.z - delta.z / 20.0D, 0.0D, 0.0D, 0.0D);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        CompoundTag up = new CompoundTag();
        for (Map.Entry<RevolverUpgrade, Integer> e : this.upgrades.entrySet()) {
            up.putInt(e.getKey().id, e.getValue());
        }
        tag.put("upgrades", up);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.upgrades = new EnumMap<>(RevolverUpgrade.class);
        CompoundTag up = tag.getCompound("upgrades");
        for (String key : up.getAllKeys()) {
            RevolverUpgrade u = RevolverUpgrade.byId(key);
            if (u != null && up.contains(key, Tag.TAG_INT)) {
                this.upgrades.put(u, up.getInt(key));
            }
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return false;
    }
}
