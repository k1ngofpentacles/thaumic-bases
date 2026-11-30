package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.infusion.EssentiaSources;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumicbases.block.TBOverchanterBlock;
import dev.movingcastle.thaumicbases.machine.Overchanting;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Overchanting Table ({@code TileOverchanter}, Thaumic Bases 1.3.1710.4). One slot holds an enchanted item. A wand starts the work (J1, one click);
 * while it runs (block state {@code working}, the only time a ticker exists) every {@value #PERIOD} ticks one Praecantatio is drawn from any source within
 * {@value #RANGE} blocks: success counts +1, failure -1 (the counter may go negative, as coded). At {@value #XP_AT} the first player within 6/3/6 with
 * {@value #LEVELS}+ levels takes 8 magic damage and loses {@value #LEVELS} levels; at {@value #NEEDED} (after that) the first not yet overchanted enchantment in
 * tooltip order gains a level ({@link Overchanting}). Taking the item out cancels everything.
 */
public class OverchanterBlockEntity extends BlockEntity {
    public static final int PERIOD = 20;
    public static final int RANGE = 8;
    public static final int XP_AT = 16;
    public static final int NEEDED = 32;
    public static final int LEVELS = 30;
    public static final float DAMAGE = 8.0F;

    public final SimpleContainer container = new SimpleContainer(1) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            itemChanged();
        }
    };
    public int time;
    public boolean xpTaken;
    private int clock;
    private EssentiaSources sources;
    /** Client only: the game time of the last bolt (the renderer re-rolls it every 20 ticks). */
    public long lastBolt = -1;

    public OverchanterBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.OVERCHANTER.get(), pos, state);
    }

    public ItemStack stack() {
        return container.getItem(0);
    }

    public boolean started() {
        return getBlockState().getValue(TBOverchanterBlock.WORKING);
    }

    public boolean canStart() {
        return level != null && !started() && Overchanting.canStart(stack(), level.registryAccess());
    }

    /** {@code onWandRightClick}: starts the work when it can; the sound is the host's craftstart at half volume. */
    public boolean start() {
        if (!canStart()) {
            return false;
        }
        setWorking(true);
        clock = 0;
        level.playSound(null, worldPosition, TTSounds.CRAFTSTART.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        return true;
    }

    private void setWorking(boolean working) {
        if (level != null && started() != working) {
            level.setBlock(worldPosition, getBlockState().setValue(TBOverchanterBlock.WORKING, working), 3);
        }
    }

    private void cancel() {
        time = 0;
        xpTaken = false;
        clock = 0;
        setWorking(false);
    }

    /** The slot changed: an empty slot resets the work (the original's "inventory null" branch); the client is told. */
    private void itemChanged() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            if (stack().isEmpty() && (started() || time != 0 || xpTaken)) {
                cancel();
            }
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public void dropContents() {
        if (level != null) {
            Containers.dropContents(level, worldPosition, container);
        }
    }

    // ---------------------------------------------------------------- the work

    public static void serverTick(Level level, BlockPos pos, BlockState state, OverchanterBlockEntity table) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (table.stack().isEmpty()) {
            table.cancel();
            return;
        }
        if (++table.clock >= PERIOD) {
            table.clock = 0;
            table.work(server);
        }
    }

    /** One 20-tick step: the sound, one Praecantatio from a source in reach (+1) or none (-1), the player's levels at 16, the enchantment at 32. */
    public void work(ServerLevel server) {
        server.playSound(null, worldPosition, TTSounds.INFUSERSTART.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        if (sources == null) {
            sources = new EssentiaSources(worldPosition, RANGE);
        }
        Holder<com.leclowndu93150.thaumaturge.api.aspect.IAspect> praecantatio = Aspects.resolve(server, TTAspects.PRAECANTATIO);
        if (!sources.drain(server, praecantatio, 0)) {
            // the host's source search keeps a failed scan for 200 ticks; the original asked again every step, so ask afresh
            sources.invalidate();
            time--;
            return;
        }
        time++;
        if (time >= XP_AT && !xpTaken) {
            takeLevels(server);
        }
        if (xpTaken && time >= NEEDED) {
            finish(server);
        }
        setChanged();
    }

    private void takeLevels(ServerLevel server) {
        List<Player> players = server.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(6.0, 3.0, 6.0));
        for (Player player : players) {
            if (player.experienceLevel >= LEVELS) {
                player.hurt(server.damageSources().magic(), DAMAGE);
                server.playSound(null, player.blockPosition(), TTSounds.ZAP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                player.giveExperienceLevels(-LEVELS);
                xpTaken = true;
                return;
            }
        }
    }

    private void finish(ServerLevel server) {
        ItemStack stack = stack();
        Holder<Enchantment> next = Overchanting.next(stack, server.registryAccess());
        if (next != null) {
            Overchanting.apply(stack, next);
        }
        cancel();
        server.playSound(null, worldPosition, TTSounds.WAND.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        itemChanged();
    }

    // ---------------------------------------------------------------- save and sync

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("time", time);
        tag.putBoolean("xpTaken", xpTaken);
        if (!stack().isEmpty()) {
            tag.put("item", stack().save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        time = tag.getInt("time");
        xpTaken = tag.getBoolean("xpTaken");
        container.setItem(0, tag.contains("item") ? ItemStack.parseOptional(registries, tag.getCompound("item")) : ItemStack.EMPTY);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
