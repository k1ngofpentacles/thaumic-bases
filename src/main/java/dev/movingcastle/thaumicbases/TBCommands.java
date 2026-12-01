package dev.movingcastle.thaumicbases;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTAttachments;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.brigadier.context.CommandContext;
import com.leclowndu93150.thaumaturge.content.casters.CasterManager;
import com.leclowndu93150.thaumaturge.content.research.ResearchGrants;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletCastGate;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletStance;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.ukulele.UkuleleGraftCast;
import dev.movingcastle.thaumicbases.ukulele.UkuleleStance;
import dev.movingcastle.thaumicbases.bracelet.BraceletCasting;
import dev.movingcastle.thaumicbases.registry.TBItems;
import dev.movingcastle.thaumicbases.ukulele.UkuleleVariant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * QA scaffolding (op level 2): {@code /thaumicbases qa ukulele <instant|channel|press|release|stop>}. {@code instant} and {@code channel} kit the
 * player for the ukulele graft (ukulele off hand with 300 vis, an iron bracelet with a song focus in the main hand, an iron bracelet whose focus is a
 * bolt (instant) or a beam (channel) in the Curios bracelet slot), grant all research (the graft plan needs the parts' research) and start playing
 * (not restarted when already playing from the off hand); {@code press} and {@code release} are the real cast key path, and {@code press} first
 * logs ({@code [tb qa ukulele]}) and replies with why a press would be refused. <b>The client must hold use</b> (the harness {@code use_hold}),
 * or its own client drops a play the server started.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class TBCommands {
    private static final String NS = ThaumicBases.MODID;
    private static final String TT = "thaumaturge";

    private TBCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(NS).requires(s -> s.hasPermission(2))
                .then(Commands.literal("qa")
                        .then(Commands.literal("ukulele")
                                .then(Commands.literal("instant").executes(c -> kit(c, false)))
                                .then(Commands.literal("channel").executes(c -> kit(c, true)))
                                .then(Commands.literal("press").executes(c -> press(c, true)))
                                .then(Commands.literal("release").executes(c -> press(c, false)))
                                .then(Commands.literal("stop").executes(TBCommands::stop)))));
    }

    private static SpellNode node(String ns, String part, SpellNode... children) {
        return new SpellNode(ResourceKey.create(SpellPart.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath(ns, part)),
                Optional.<ResourceKey<IAspect>>empty(), new LinkedHashMap<>(), List.of(children));
    }

    private static ItemStack focus(CastStyle style, SpellNode... children) {
        ItemStack focus = new ItemStack(TTItems.FOCUS_3.get());
        Spells.setSpell(focus, new Spell(style, new SpellNode(Spell.ORIGIN, Optional.empty(), Map.of(), List.of(children))));
        return focus;
    }

    private static ItemStack bracelet(ItemStack focus) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, "iron_bracelet")));
        WandVisHelper.fill(stack);
        ((CastingBracelet) stack.getItem()).socketFocus(stack, focus);
        return stack;
    }

    private static int kit(CommandContext<CommandSourceStack> c, boolean channel) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ItemStack uke = new ItemStack(TBItems.UKULELE.get());
        RechargeAccess.addVis(uke, UkuleleVariant.CAPACITY);
        ItemStack head = channel
                ? bracelet(focus(CastStyle.CHANNELED, node(TT, "beam", node(TT, "fire"))))
                : bracelet(focus(CastStyle.INSTANT, node(TT, "bolt", node(TT, "fire"))));
        var slot = CuriosApi.getCuriosInventory(p).flatMap(inv -> inv.getStacksHandler("bracelet"));
        if (slot.isEmpty()) {
            c.getSource().sendFailure(Component.literal("No Curios bracelet slot."));
            return 0;
        }
        slot.get().getStacks().setStackInSlot(0, head);
        // every research: the graft plan analyses its parts against the player's research
        ResearchGrants.grantAll(p);
        boolean playing = UkuleleStance.isPlaying(p) && p.getUsedItemHand() == InteractionHand.OFF_HAND;
        if (!playing) {
            p.stopUsingItem();
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, bracelet(focus(CastStyle.INSTANT, node(NS, "song_electric"))));
        p.setItemInHand(InteractionHand.OFF_HAND, uke);
        if (!playing) {
            p.startUsingItem(InteractionHand.OFF_HAND);
        }
        p.setData(TTAttachments.CASTER_COOLDOWN, 0L);
        c.getSource().sendSuccess(() -> Component.literal("Ukulele graft kit (" + (channel ? "channel" : "instant") + "), playing."), false);
        return 1;
    }

    private static int press(CommandContext<CommandSourceStack> c, boolean press) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (press) {
            p.setData(TTAttachments.CASTER_COOLDOWN, 0L);
            p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
            String why = explain(p);
            ThaumicBases.LOG.info("[tb qa ukulele] press: {}", why);
            UkuleleGraftCast.logNextSend = true;
            BraceletCasting.press(p);
            if (why.startsWith("REFUSED")) {
                c.getSource().sendFailure(Component.literal(why));
                return 0;
            }
            c.getSource().sendSuccess(() -> Component.literal(why), false);
        } else {
            BraceletCasting.release(p);
        }
        return 1;
    }

    /** The checks {@code BraceletCasting.press} makes, in order: "ok ..." or "REFUSED: why". */
    private static String explain(ServerPlayer p) {
        ItemStack bracelet = BraceletCasting.caster(p);
        if (!(bracelet.getItem() instanceof CastingBracelet item)) {
            return "REFUSED: no caster bracelet (" + bracelet + ")";
        }
        ItemStack focus = item.socketedFocus(bracelet);
        if (!FocusItems.isFocus(focus)) {
            return "REFUSED: caster bracelet has no focus";
        }
        boolean plain = BraceletCasting.mainHandStance(p);
        BraceletStance stance = plain ? BraceletApi.stanceOf(p) : null;
        if (stance != null && !stance.allow(p, focus)) {
            return "REFUSED: stance.allow is false";
        }
        for (BraceletCastGate gate : BraceletApi.gates()) {
            if (!gate.allow(p, bracelet, focus, plain)) {
                return "REFUSED: cast gate " + gate.getClass().getName();
            }
        }
        if (CasterManager.isOnCooldown(p)) {
            return "REFUSED: caster on cooldown";
        }
        if (!UkuleleStance.isPlaying(p)) {
            return "REFUSED: not playing (isUsingItem=" + p.isUsingItem() + ", use=" + p.getUseItem() + ")";
        }
        if (UkuleleGraftCast.active(p)) {
            return "REFUSED: a channel is already active";
        }
        Component plan = UkuleleGraftCast.explain(p, focus);
        if (plan != null) {
            return "REFUSED: plan: " + plan.getString();
        }
        return "ok: planned, casting (plain=" + plain + ", stance=" + (stance != null) + ")";
    }

    private static int stop(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        c.getSource().getPlayerOrException().stopUsingItem();
        return 1;
    }
}
