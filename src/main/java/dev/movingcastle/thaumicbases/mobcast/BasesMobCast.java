package dev.movingcastle.thaumicbases.mobcast;

import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import dev.movingcastle.castlelib.mobcast.CastKits;
import dev.movingcastle.castlelib.mobcast.Loadout;
import dev.movingcastle.thaumicbases.bracelet.BraceletCasting;
import dev.movingcastle.thaumicbases.item.UkuleleItem;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/**
 * Thaumic Bases B1: shared parts of the mob entry points (Castle Lib move types {@code thaumicbases:bracelet}, {@code offhand}, {@code dual}).
 * The tuning numbers live here only.
 */
public final class BasesMobCast {
    /** PROVISIONAL(b1-telegraph): telegraph lengths in ticks. */
    public static final int DUAL_TELEGRAPH_TICKS = 10;
    /** PROVISIONAL(b1-telegraph) */
    public static final int OFFHAND_TELEGRAPH_TICKS = 6;
    /** PROVISIONAL(b1-telegraph) */
    public static final int BRACELET_TELEGRAPH_TICKS = 4;
    /** PROVISIONAL(b1-telegraph) */
    public static final int UKULELE_TELEGRAPH_TICKS = 20;

    private BasesMobCast() {
    }

    /** The mob's casting items: the kit's loadout first, then its own hands, then the bracelet it wears. */
    public record Items(ItemStack main, ItemStack off, ItemStack bracelet, ItemStack instrument) {
    }

    public static Items itemsOf(Mob mob) {
        Loadout loadout = CastKits.loadout(mob);
        ItemStack main = pick(loadout.main(), mob.getMainHandItem());
        ItemStack off = pick(loadout.off(), mob.getOffhandItem());
        ItemStack bracelet = pick(loadout.bracelet(), BraceletCasting.worn(mob));
        ItemStack instrument = pick(loadout.instrument(), mob.getMainHandItem().getItem() instanceof UkuleleItem ? mob.getMainHandItem() : mob.getOffhandItem().getItem() instanceof UkuleleItem ? mob.getOffhandItem() : ItemStack.EMPTY);
        return new Items(main, off, bracelet, instrument);
    }

    private static ItemStack pick(Optional<ItemStack> kit, ItemStack fallback) {
        return kit.filter(stack -> !stack.isEmpty()).orElse(fallback);
    }

    /** What a price in vis costs the budget: {@code ceil(vis * 100 - 1e-4)}, as Castle Lib's own cast (never negative). */
    public static int centivis(float vis) {
        return Math.max(0, (int) Math.ceil(vis * 100.0F - 1.0E-4F));
    }

    /** One host cast at the target's eyes, with no checks, vis or cooldown (the budget was paid by the caller). */
    public static void cast(Mob mob, ItemStack focus, Spell spell, LivingEntity target, float power) {
        Spells.cast(mob, focus, spell, List.of(SpellTarget.originTowards(mob, target.getEyePosition())), power);
    }
}
