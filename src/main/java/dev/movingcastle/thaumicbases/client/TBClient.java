package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.item.CrystalClusterItem;
import dev.movingcastle.thaumicbases.registry.TBItems;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/** Client-only registration: the bracelet cast key, its HUD and radial, and the wrist layer for both player models. */
@EventBusSubscriber(modid = ThaumicBases.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TBClient {
    private TBClient() {
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(BraceletInput.CAST);
    }

    /** B7: the Thaumium and Void Anvils' screens (vanilla's texture, the kind's own "too expensive" level). */
    @SubscribeEvent
    public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        for (net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.inventory.MenuType<?>,
                net.minecraft.world.inventory.MenuType<dev.movingcastle.thaumicbases.menu.TBAnvilMenu>> type
                : dev.movingcastle.thaumicbases.registry.TBMenus.TYPES.values()) {
            event.<net.minecraft.world.inventory.AnvilMenu, TBAnvilScreen>register(type.get(), TBAnvilScreen::new);
        }
        event.register(dev.movingcastle.thaumicbases.registry.TBMenus.REVOLVER.get(), RevolverScreen::new);
        event.register(dev.movingcastle.thaumicbases.registry.TBMenus.OVERCHANTER.get(), OverchanterScreen::new);
    }

    /** B9 part B: the revolver's item renderer (the OBJ, its barrel and pulse). */
    @SubscribeEvent
    public static void revolverExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        event.registerItem(new RevolverRenderer.Extensions(), TBItems.REVOLVER.get());
    }

    /** B9: the revolver's bullet draws nothing (the original's {@code RenderBullet}); its trail is particles. */
    @SubscribeEvent
    public static void entityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(dev.movingcastle.thaumicbases.registry.TBEntities.REVOLVER_BULLET.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerBlockEntityRenderer(dev.movingcastle.thaumicbases.registry.TBBlockEntities.OVERCHANTER.get(), OverchanterRenderer::new);
        event.registerBlockEntityRenderer(dev.movingcastle.thaumicbases.registry.TBBlockEntities.NODE_MANIPULATOR.get(), NodeManipulatorRenderer::new);
        event.registerBlockEntityRenderer(dev.movingcastle.thaumicbases.registry.TBBlockEntities.NODE_LINKER.get(), LinkerRenderer::new);
        event.registerBlockEntityRenderer(dev.movingcastle.thaumicbases.registry.TBBlockEntities.AURA_LINKER.get(), LinkerRenderer::new);
    }

    @SubscribeEvent
    public static void guiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ThaumicBases.id("bracelet_hud"), new BraceletHud());
        event.registerAboveAll(ThaumicBases.id("bracelet_radial"), new BraceletRadial());
    }

    /** Tint of the host's gold cap icon that makes it brass (B4: the same item type as the host's, referenced and tinted). */
    public static final int BRASS_TINT = 0xD8CFA0;

    /** Crystal clusters: one grey sprite tinted with the aspect colour; the mixed one fades through the six primals and vitium. */
    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 0 ? 0xFF000000 | BRASS_TINT : -1, TBItems.WAND_CAP_BRASS.get());
        for (CrystalClusterItem.Kind kind : CrystalClusterItem.Kind.values()) {
            if (kind == CrystalClusterItem.Kind.MIXED) {
                event.register((stack, tint) -> tint == 0 ? 0xFF000000 | mixedColor(System.currentTimeMillis()) : -1, TBItems.CLUSTERS.get(kind).get());
            } else {
                event.register((stack, tint) -> tint == 0 ? 0xFF000000 | kind.color : -1, TBItems.CLUSTERS.get(kind).get());
            }
        }
    }

    /** {@code ItemShardCluster.getColorFromItemStack} (meta 6): each second the next of fire, water, earth, air, order, entropy, flux, blended over it. */
    public static int mixedColor(long millis) {
        int[] colors = {CrystalClusterItem.Kind.FIRE.color, CrystalClusterItem.Kind.WATER.color, CrystalClusterItem.Kind.EARTH.color,
                CrystalClusterItem.Kind.AIR.color, CrystalClusterItem.Kind.ORDER.color, CrystalClusterItem.Kind.ENTROPY.color,
                CrystalClusterItem.Kind.TAINTED.color};
        int index = (int) (millis / 1000L % 7L);
        int previous = index == 0 ? 6 : index - 1;
        double blend = (millis / 10L % 100L) / 100.0D;
        int now = colors[index];
        int before = colors[previous];
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double c = ((now >> shift) & 0xFF) / 255.0D;
            double p = ((before >> shift) & 0xFF) / 255.0D;
            out |= ((int) ((p * (1.0D - blend) + c * blend) * 255.0D)) << shift;
        }
        return out;
    }

    /** Bracelets on the wrists, held or worn ({@link BraceletArmLayer}), for both player models. */
    @SubscribeEvent
    public static void playerLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new BraceletArmLayer(renderer));
                renderer.addLayer(new UkuleleBodyLayer(renderer));
                renderer.addLayer(new ScytheBodyLayer(renderer));
            }
        }
    }

    private static net.minecraft.world.item.Item[] ukuleles() {
        return TBItems.UKULELES.values().stream().map(net.neoforged.neoforge.registries.DeferredItem::get)
                .toArray(net.minecraft.world.item.Item[]::new);
    }

    /** A ukulele being played puts both arms in the playing pose ({@link UkuleleArmPose}), for every player this client draws. */
    @SubscribeEvent
    public static void ukuleleExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        event.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(net.minecraft.world.entity.LivingEntity entity,
                    net.minecraft.world.InteractionHand hand, net.minecraft.world.item.ItemStack stack) {
                return entity.isUsingItem() && entity.getUsedItemHand() == hand ? UkuleleArmPose.PLAY.getValue() : null;
            }
        }, ukuleles());
        event.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(net.minecraft.world.entity.LivingEntity entity,
                    net.minecraft.world.InteractionHand hand, net.minecraft.world.item.ItemStack stack) {
                return ScytheArmPose.HOLD.getValue();
            }

            /** First person: the resting view, moved by the reaping stroke ({@link ScytheFirstPerson}) in place of the game's swing. */
            @Override
            public boolean applyForgeHandTransform(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.player.LocalPlayer player,
                    net.minecraft.world.entity.HumanoidArm arm, net.minecraft.world.item.ItemStack stack, float partialTick, float equipProcess,
                    float swingProcess) {
                ScytheFirstPerson.transform(poseStack, player, arm, equipProcess);
                return true;
            }
        }, TBItems.HEROBRINES_SCYTHE.get());
    }

    /**
     * Item property {@code thaumicbases:playing}: 1 for the ukulele its holder is playing. The item models switch on it to a copy with
     * no size in the hand, because {@link UkuleleBodyLayer} draws the played instrument across the chest.
     */
    @SubscribeEvent
    public static void ukuleleProperty(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (net.minecraft.world.item.Item item : ukuleles()) {
                net.minecraft.client.renderer.item.ItemProperties.register(item, ThaumicBases.id("playing"),
                        (net.minecraft.client.renderer.item.ClampedItemPropertyFunction) (stack, level, entity, seed) ->
                                entity != null && entity.isUsingItem() && entity.getItemInHand(entity.getUsedItemHand()) == stack ? 1.0F : 0.0F);
            }
            // thaumicbases:carried: 1 for the scythe ScytheBodyLayer is about to draw on its holder (the copy in the hand is hidden)
            net.minecraft.client.renderer.item.ItemProperties.register(TBItems.HEROBRINES_SCYTHE.get(), ThaumicBases.id("carried"),
                    (net.minecraft.client.renderer.item.ClampedItemPropertyFunction) (stack, level, entity, seed) ->
                            entity != null && entity == ScytheArmPose.carried ? 1.0F : 0.0F);
        });
    }
}
