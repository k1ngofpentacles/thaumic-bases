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
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import dev.movingcastle.thaumicbases.bracelet.BraceletCasting;
import dev.movingcastle.thaumicbases.network.BraceletFxPayload;
import dev.movingcastle.thaumicbases.bracelet.DualGraftCast;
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
                                .then(Commands.literal("stop").executes(TBCommands::stop)))
                        .then(Commands.literal("dual")
                                .then(Commands.literal("channel").executes(c -> dualKit(c, CastStyle.CHANNELED)))
                                .then(Commands.literal("charged").executes(c -> dualKit(c, CastStyle.CHARGED)))
                                .then(Commands.literal("instant").executes(c -> dualKit(c, CastStyle.INSTANT)))
                                .then(Commands.literal("bolt").executes(TBCommands::boltKit))
                                .then(Commands.literal("press").executes(c -> dualPress(c, true)))
                                .then(Commands.literal("release").executes(c -> dualPress(c, false))))
                        .then(Commands.literal("offhand")
                                .then(Commands.literal("look").executes(c -> offhandLook(c, BraceletFxPayload.HOLD)))
                                .then(Commands.literal("burst").executes(c -> offhandLook(c, BraceletFxPayload.BURST)))
                                .then(Commands.literal("release").executes(c -> offhandLook(c, BraceletFxPayload.RELEASE))))));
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

    /**
     * {@code /thaumicbases qa dual channel|charged|instant}: a wand with a channelled, charged or instant focus in the main hand, an iron bracelet
     * with an instant fire tone in the Curios slot, all research, and the server logging each dual-graft phase as {@code [tb qa dual]}.
     * <b>The client must hold use</b> (the harness {@code use_hold}); {@code press} and {@code release} are the real cast key path.
     */
    private static int dualKit(CommandContext<CommandSourceStack> c, CastStyle style) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        var slot = CuriosApi.getCuriosInventory(p).flatMap(inv -> inv.getStacksHandler("bracelet"));
        if (slot.isEmpty()) {
            c.getSource().sendFailure(Component.literal("No Curios bracelet slot."));
            return 0;
        }
        slot.get().getStacks().setStackInSlot(0, bracelet(focus(CastStyle.INSTANT, node(TT, "projectile", node(TT, "fire")))));
        ItemStack wand = ItemWand.create(TTItems.WAND.get(), TTWandParts.CAP_IRON.get(), TTWandParts.STAFF_SILVERWOOD.get(), false);
        WandVisHelper.fill(wand);
        SpellNode aim = style == CastStyle.CHANNELED ? node(TT, "beam", node(TT, "frost")) : node(TT, "bolt", node(TT, "frost"));
        ((ItemWand) wand.getItem()).socketFocus(wand, focus(style, aim));
        ResearchGrants.grantAll(p);
        p.stopUsingItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, wand);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setData(TTAttachments.CASTER_COOLDOWN, 0L);
        BraceletApi.setCooldown(p, 0);
        DualGraftCast.QA_LOG = true;
        c.getSource().sendSuccess(() -> Component.literal("Dual cast kit (" + style + "): hold use, then press the cast key or run qa dual press. Phases log as [tb qa dual]."), false);
        return 1;
    }

    /**
     * {@code /thaumicbases qa dual bolt}: a cast-key bolt beside an idle wand. An iron bracelet with an instant fire bolt in the Curios
     * slot, an idle wand (instant frost bolt) in the off hand, the main hand empty, all research, both cooldowns cleared. Then
     * {@code qa dual press} (the real cast key path) casts the bracelet's bolt; it must start at the raised bracelet hand, not the wand.
     */
    private static int boltKit(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        var slot = CuriosApi.getCuriosInventory(p).flatMap(inv -> inv.getStacksHandler("bracelet"));
        if (slot.isEmpty()) {
            c.getSource().sendFailure(Component.literal("No Curios bracelet slot."));
            return 0;
        }
        slot.get().getStacks().setStackInSlot(0, bracelet(focus(CastStyle.INSTANT, node(TT, "bolt", node(TT, "fire")))));
        ItemStack wand = ItemWand.create(TTItems.WAND.get(), TTWandParts.CAP_IRON.get(), TTWandParts.STAFF_SILVERWOOD.get(), false);
        WandVisHelper.fill(wand);
        ((ItemWand) wand.getItem()).socketFocus(wand, focus(CastStyle.INSTANT, node(TT, "bolt", node(TT, "frost"))));
        ResearchGrants.grantAll(p);
        p.stopUsingItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        p.setData(TTAttachments.CASTER_COOLDOWN, 0L);
        BraceletApi.setCooldown(p, 0);
        c.getSource().sendSuccess(() -> Component.literal("Cast-key bolt kit: bracelet bolt in the Curios slot, idle wand in the off hand. Run qa dual press."), false);
        return 1;
    }

    /**
     * {@code /thaumicbases qa offhand look|burst|release}: the look of a cast through the off-hand wand (0.16.0, OH2) before the cast
     * exists. {@code look} and {@code burst} give the {@code qa dual bolt} kit (worn bracelet bolt, idle wand in the off hand) and send the
     * bracelet fx flagged "through the off-hand wand": a held cast ({@code look}, until {@code release}) or one cast ({@code burst}). Nothing
     * is cast or spent; the real cast sends the same fx.
     */
    private static int offhandLook(CommandContext<CommandSourceStack> c, byte mode) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ItemStack focus = BraceletCasting.curio(p).getItem() instanceof CastingBracelet b ? b.socketedFocus(BraceletCasting.curio(p)) : ItemStack.EMPTY;
        if (mode != BraceletFxPayload.RELEASE) {
            if (boltKit(c) == 0) {
                return 0;
            }
            ItemStack worn = BraceletCasting.curio(p);
            focus = ((CastingBracelet) worn.getItem()).socketedFocus(worn);
            BraceletCasting.fx(p, BraceletFxPayload.PREPARE, focus, false, true);
        }
        BraceletCasting.fx(p, mode, focus, false, true);
        return 1;
    }

    private static int dualPress(CommandContext<CommandSourceStack> c, boolean press) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        DualGraftCast.QA_LOG = true;
        if (press) {
            BraceletCasting.press(p);
        } else {
            BraceletCasting.release(p);
        }
        return 1;
    }

    private static int press(CommandContext<CommandSourceStack> c, boolean press) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (press) {
            BraceletApi.setCooldown(p, 0);   // V's cooldown (U-3 B1)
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
        if (BraceletApi.onCooldown(p)) {
            return "REFUSED: V on cooldown";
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
