package dev.movingcastle.thaumicbases.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;

/**
 * Thaumic Bases' crystal clusters (1.8.9 {@code ItemShardCluster}, one item and eight metas there, eight items here). Right-clicking
 * breaks one in hand and adds aura at the player. Thaumaturge's aura is one vis pool and one flux pool per chunk, so the original's
 * primal kind only decides the colour and the recipe; the amounts are the original's summed: a primal cluster 8 vis, the mixed one
 * 2 of each of six primals = 12, the tainted one six rolls of 0-9 vis and, per nonzero roll, 1-3 flux.
 */
public final class CrystalClusterItem extends Item {
    /** Vis a primal cluster adds (the original's 8 of its primal). */
    public static final int PRIMAL_VIS = 8;
    /** Vis the mixed cluster adds (the original's 2 of each of the six primals). */
    public static final int MIXED_VIS = 12;

    /** The eight kinds, in the original's order, with the host aspect that colours each (vitium for the tainted one). */
    public enum Kind {
        FIRE("fire", 0xFF5A01), WATER("water", 0x3CA6FC), EARTH("earth", 0x56C000), AIR("air", 0xFFFF7E),
        ORDER("order", 0xD5D4EC), ENTROPY("entropy", 0x404040), MIXED("mixed", 0xFFFFFF), TAINTED("tainted", 0x800080);

        public final String id;
        /** RGB of the tint ({@code thaumaturge:aspect/*} colours; the mixed cluster fades through the others on the client). */
        public final int color;

        Kind(String id, int color) {
            this.id = id;
            this.color = color;
        }

        public String itemPath() {
            return this.id + "_crystal_cluster";
        }
    }

    private final Kind kind;

    public CrystalClusterItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            apply(server, player.blockPosition(), server.getRandom(), this.kind);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F,
                    0.9F + server.getRandom().nextFloat() * 0.2F);
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** The aura change of one cluster of this kind at a position (testable; the item calls it). */
    public static void apply(ServerLevel level, BlockPos pos, RandomSource random, Kind kind) {
        switch (kind) {
            case MIXED -> AuraHelper.addVis(level, pos, MIXED_VIS);
            case TAINTED -> {
                int vis = 0;
                for (int i = 0; i < 6; i++) {
                    int roll = random.nextInt(10);
                    if (roll > 0) {
                        vis += roll;
                        AuraHelper.polluteAura(level, pos, 1 + random.nextInt(3), true);
                    }
                }
                if (vis > 0) {
                    AuraHelper.addVis(level, pos, vis);
                }
            }
            default -> AuraHelper.addVis(level, pos, PRIMAL_VIS);
        }
    }
}
