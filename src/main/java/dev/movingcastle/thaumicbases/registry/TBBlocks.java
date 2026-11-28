package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.block.TobaccoCropBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks. */
public final class TBBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicBases.MODID);

    /** The tobacco crop: hardness 0, grass sound, random ticks; no item (the seeds plant it). */
    public static final DeferredBlock<TobaccoCropBlock> TOBACCO = BLOCKS.register("tobacco",
            () -> new TobaccoCropBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks()
                    .instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));

    /** B3: the thauminite block (the original's iron material: hardness 5, resistance 6, needs an iron tool). */
    public static final DeferredBlock<Block> THAUMINITE_BLOCK = BLOCKS.register("thauminite_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(5.0F, 6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));

    private TBBlocks() {
    }
}
