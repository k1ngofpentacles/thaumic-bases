package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.client.input.TTKeybinds;
import com.mojang.blaze3d.platform.InputConstants;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.network.BraceletCastPayload;
import dev.movingcastle.thaumicbases.bracelet.BraceletCasting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The bracelet's controls. The cast key (V by default, under the thumb so the fingers stay on WASD) sends its press and
 * release to the server. Thaumaturge's change-focus key opens the bracelet radial ({@link BraceletRadial}) while a
 * bracelet is worn and no wand is held; held wands keep the key.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class BraceletInput {
    public static final KeyMapping CAST = new KeyMapping("key.thaumicbases.bracelet_cast", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.thaumicbases");
    private static boolean castDown;
    private static boolean focusDown;

    private BraceletInput() {
    }

    /** Registers the cast key under {@link #castKeyUseful} (Castle Lib dynamic keybinds, lq-176; the default key stays V). */
    public static void register(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
        dev.movingcastle.castlelib.keys.client.CastleKeys.register(event, CAST, BraceletInput::castKeyUseful);
    }

    /**
     * The cast key's rule (Castle Lib dynamic keybinds, lq-176): true exactly when pressing V would do something for this player.
     * The cases, as the tick below and the server's {@code BraceletCasting.press} take a cast:
     * <ul>
     * <li>a casting bracelet is worn (curio slot or shield slot), {@code BraceletCasting.caster} non-empty;</li>
     * <li>a main-hand stance holds the key (the ukulele, the drum): {@code caster} is then the main-hand item;</li>
     * <li>a host wand with a focus in the off hand casts through V (0.16.0, OH10), with no bracelet worn too.</li>
     * </ul>
     * Cheap: item class checks only; Castle Lib evaluates it at a press and when Controls opens; {@link #tick} also reads it once per client tick (the memoised worn lookup and a hand check).
     */
    public static boolean castKeyUseful(net.minecraft.world.entity.player.Player player) {
        return !BraceletCasting.caster(player).isEmpty() || !BraceletApi.offhandWand(player).isEmpty(); // slot-walk: memo
    }

    /** A bracelet is worn and neither hand holds a wand, so the bracelet owns the focus key. */
    public static boolean braceletOwnsFocusKey(LocalPlayer player) {
        return !(player.getMainHandItem().getItem() instanceof FocusCaster)
                && !(player.getOffhandItem().getItem() instanceof FocusCaster)
                && !BraceletCasting.worn(player).isEmpty(); // slot-walk: memo
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            castDown = false;
            BraceletRadial.close(mc, false);
            return;
        }
        boolean worn = castKeyUseful(player);

        // Cast key: tell the server about each edge. Opening a screen counts as a release.
        boolean cast = worn && mc.screen == null && CAST.isDown();
        while (CAST.consumeClick()) {
            // edges are read from isDown; drain the click queue
        }
        if (cast != castDown) {
            castDown = cast;
            PacketDistributor.sendToServer(new BraceletCastPayload(cast));
        }

        // Focus key. Vanilla's offhand swap shares F by default; Thaumaturge drains it only while a wand is held.
        boolean owns = braceletOwnsFocusKey(player);
        if (owns && mc.screen == null && TTKeybinds.CHANGE_FOCUS.same(mc.options.keySwapOffhand)) {
            while (mc.options.keySwapOffhand.consumeClick()) {
                // swallowed: F belongs to the bracelet radial
            }
        }
        boolean focus = owns && TTKeybinds.CHANGE_FOCUS.isDown();
        if (focus && !focusDown && mc.screen == null) {
            if (player.isShiftKeyDown()) {
                BraceletRadial.remove();
            } else {
                BraceletRadial.open(mc);
            }
        } else if (!focus && focusDown) {
            BraceletRadial.close(mc, true);
        }
        focusDown = focus;
    }

    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Pre event) {
        if (BraceletRadial.isOpen() && Minecraft.getInstance().screen == null) {
            event.setCanceled(true);
            if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT && event.getAction() == GLFW.GLFW_PRESS) {
                BraceletRadial.close(Minecraft.getInstance(), true);
            }
        }
    }
}
