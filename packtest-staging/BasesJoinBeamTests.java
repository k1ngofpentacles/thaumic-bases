package dev.movingcastle.packtest;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellNodeEvent;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTAttachments;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.bracelet.DualGraftCast;
import dev.movingcastle.thaumicbases.registry.TBAttachments;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Thaumic Bases 0.16.7: the grafted channel beam. A graft pulse must run through the host's wand path, so the run's fx carries the
 * wand origin and the channel interval (the host then draws a channel beam from the drawn tip). Observable: the host's
 * {@code SpellFxBatch} fields {@code wandOrigin} and {@code channelInterval}, read by reflection from the graft's own node event.
 * Batch {@code bases_}.
 */
@GameTestHolder(PackTest.MODID)
@PrefixGameTestTemplate(false)
public final class BasesJoinBeamTests {
    private static final String TT = "thaumaturge";

    private BasesJoinBeamTests() {
    }

    private static SpellNode node(String part, SpellNode... children) {
        return new SpellNode(ResourceKey.create(SpellPart.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath(TT, part)),
                Optional.<ResourceKey<IAspect>>empty(), new LinkedHashMap<>(), List.of(children));
    }

    private static ItemStack focus(CastStyle style, SpellNode... children) {
        ItemStack focus = new ItemStack(TTItems.FOCUS_3.get());
        Spells.setSpell(focus, new Spell(style, new SpellNode(Spell.ORIGIN, Optional.empty(), java.util.Map.of(), List.of(children))));
        return focus;
    }

    private static Object field(Object o, String name) throws ReflectiveOperationException {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    @GameTest(batch = "bases_", template = "empty")
    public static void bases_join_graft_casts_through_the_wand_path(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        ServerPlayer p = TestSupport.player(helper, "jb1");
        Vec3 at = helper.absoluteVec(new Vec3(1.5D, 2.0D, 1.5D));
        p.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setData(TTAttachments.CASTER_COOLDOWN, 0L);
        p.setData(TBAttachments.BRACELET_COOLDOWN, 0L);
        TestSupport.grantResearch(p);
        TestSupport.grantAspects(p, 100);
        if (!PlayerResearchAccess.of(p).hasCompleted(DualGraftCast.RESEARCH)) {
            problems.add("no dual_casting research");
        }
        ItemStack tone = focus(CastStyle.INSTANT, node("projectile", node("fire")));
        ItemStack bracelet = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("thaumicbases", "void_bracelet")));
        WandVisHelper.fill(bracelet);
        ((CastingBracelet) bracelet.getItem()).socketFocus(bracelet, tone);
        CuriosApi.getCuriosInventory(p).flatMap(inv -> inv.getStacksHandler("bracelet"))
                .orElseThrow(() -> new GameTestAssertException("no bracelet slot")).getStacks().setStackInSlot(0, bracelet);
        ItemStack wand = TestSupport.fullWand();
        ((FocusCaster) wand.getItem()).socketFocus(wand, focus(CastStyle.CHANNELED, node("bolt", node("frost"))));
        p.setItemInHand(InteractionHand.MAIN_HAND, wand);
        p.startUsingItem(InteractionHand.MAIN_HAND);

        List<String> seen = new ArrayList<>();
        Consumer<SpellNodeEvent> listener = e -> {
            if (e.context().caster() == p && e.context().partKey().location().getPath().equals("fire")) {
                try {
                    Object fx = e.context().fx();
                    Object origin = field(fx, "wandOrigin");
                    int interval = (Integer) field(fx, "channelInterval");
                    seen.add((origin != null) + "/" + interval);
                } catch (ReflectiveOperationException | RuntimeException ex) {
                    seen.add("reflect:" + ex);
                }
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            BraceletApi.press(p);
            ItemStack use = p.getUseItem();
            Spell spell = Spells.spellOf(((FocusCaster) use.getItem()).socketedFocus(use));
            int interval = Spells.analyze(spell, null, p.level().registryAccess(), p).pulseInterval();
            use.getItem().onUseTick(p.level(), p, use, use.getItem().getUseDuration(use, p) - interval);
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
            BraceletApi.release(p);
        }
        if (seen.isEmpty()) {
            problems.add("the graft's tone node did not run");
        }
        for (String s : seen) {
            String[] parts = s.split("/");
            if (!s.startsWith("true/") || parts.length != 2 || Integer.parseInt(parts[1]) <= 0) {
                problems.add("graft run fx (wand origin set / channel interval): " + s);
            }
        }
        TestSupport.done(helper, problems);
    }
}
