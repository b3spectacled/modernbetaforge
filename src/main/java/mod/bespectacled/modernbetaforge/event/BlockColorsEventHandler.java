package mod.bespectacled.modernbetaforge.event;

import javax.annotation.Nullable;

import mod.bespectacled.modernbetaforge.client.color.BetaColorSampler;
import mod.bespectacled.modernbetaforge.config.ModernBetaConfig;
import mod.bespectacled.modernbetaforge.world.biome.ModernBetaBiome;
import mod.bespectacled.modernbetaforge.world.biome.ModernBetaBiomeColors;
import mod.bespectacled.modernbetaforge.world.biome.biomes.beta.BiomeBeta;
import mod.bespectacled.modernbetaforge.world.chunk.ClimateChunkCacheAccess;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockDoublePlant.EnumBlockHalf;
import net.minecraft.block.BlockDoublePlant.EnumPlantType;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.color.IBlockColor;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ColorizerFoliage;
import net.minecraft.world.ColorizerGrass;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeColorHelper;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class BlockColorsEventHandler {
    @SubscribeEvent
    public void onColorHandlerEventBlock(ColorHandlerEvent.Block event) {
        event.getBlockColors().registerBlockColorHandler(new BlockColorGrass(), Blocks.GRASS);
        event.getBlockColors().registerBlockColorHandler(new BlockColorDoublePlant(), Blocks.DOUBLE_PLANT);
        event.getBlockColors().registerBlockColorHandler(new BlockColorLeaves(), Blocks.LEAVES);
        event.getBlockColors().registerBlockColorHandler(new BlockColorLeaves2(), Blocks.LEAVES2, Blocks.VINE);
        event.getBlockColors().registerBlockColorHandler(new BlockColorTallGrass(), Blocks.TALLGRASS);
        event.getBlockColors().registerBlockColorHandler(new BlockColorReeds(), Blocks.REEDS);
    }
    
    private static boolean isAccessible(@Nullable IBlockAccess blockAccess, @Nullable BlockPos blockPos) {
        return blockAccess != null && blockPos != null;
    }
    
    private static boolean isClimateChunkCache(@Nullable IBlockAccess blockAccess, @Nullable BlockPos blockPos) {
        return isAccessible(blockAccess, blockPos) &&
            BetaColorSampler.INSTANCE.receivedClimateInfo() &&
            blockAccess.getBiome(blockPos) instanceof BiomeBeta &&
            blockAccess instanceof ClimateChunkCacheAccess;
    }
    
    private static class BlockColorGrass implements IBlockColor {
        @Override
        public int colorMultiplier(IBlockState blockState, @Nullable IBlockAccess blockAccess, @Nullable BlockPos blockPos, int tintNdx) {
            if (isAccessible(blockAccess, blockPos)) {
                if (isClimateChunkCache(blockAccess, blockPos)) {
                    return ((ClimateChunkCacheAccess)blockAccess).getGrassColor(blockPos);
                }
                
                return BiomeColorHelper.getGrassColorAtPos(blockAccess, blockPos);
            }
            
            return ColorizerGrass.getGrassColor(0.5, 1.0);
        }
    }
    
    private static class BlockColorDoublePlant implements IBlockColor {
        @Override
        public int colorMultiplier(IBlockState blockState, @Nullable IBlockAccess blockAccess, @Nullable BlockPos blockPos, int tintNdx) {
            EnumPlantType plantType = (EnumPlantType)blockState.getValue(BlockDoublePlant.VARIANT);
            
            if (blockAccess != null && blockPos != null && (plantType == EnumPlantType.GRASS || plantType == EnumPlantType.FERN)) {
                EnumBlockHalf blockHalf = blockState.getValue(BlockDoublePlant.HALF);
                BlockPos plantPos = blockHalf == EnumBlockHalf.UPPER ? blockPos.down() : blockPos;
                
                if (isClimateChunkCache(blockAccess, blockPos)) {
                    return ((ClimateChunkCacheAccess)blockAccess).getGrassColor(plantPos);
                }
                
                return BiomeColorHelper.getGrassColorAtPos(blockAccess, plantPos);
            }
            
            return -1;
        }
    }
    
    private static class BlockColorLeaves implements IBlockColor {
        @Override
        public int colorMultiplier(IBlockState blockState, IBlockAccess blockAccess, BlockPos blockPos, int tintIndex) {
            BlockPlanks.EnumType planksType = (BlockPlanks.EnumType)blockState.getValue(BlockOldLeaf.VARIANT);

            if (planksType == BlockPlanks.EnumType.SPRUCE) {
                return ColorizerFoliage.getFoliageColorPine();
            } else if (planksType == BlockPlanks.EnumType.BIRCH) {
                return ColorizerFoliage.getFoliageColorBirch();
            } else if (isAccessible(blockAccess, blockPos)) {
                if (isClimateChunkCache(blockAccess, blockPos)) {
                    return ((ClimateChunkCacheAccess)blockAccess).getFoliageColor(blockPos);
                }
                
                return BiomeColorHelper.getFoliageColorAtPos(blockAccess, blockPos);
            }
            
            return ColorizerFoliage.getFoliageColorBasic();
        }
    }
    
    private static class BlockColorLeaves2 implements IBlockColor {
        public int colorMultiplier(IBlockState blockState, @Nullable IBlockAccess blockAccess, @Nullable BlockPos blockPos, int tintIndex) {
            if (isAccessible(blockAccess, blockPos)) {
                if (isClimateChunkCache(blockAccess, blockPos)) {
                    return ((ClimateChunkCacheAccess)blockAccess).getFoliageColor(blockPos);
                }
                
                return BiomeColorHelper.getFoliageColorAtPos(blockAccess, blockPos);
            }
            
            return ColorizerFoliage.getFoliageColorBasic();
        }
    }
    
    private static class BlockColorTallGrass implements IBlockColor {
        @Override
        public int colorMultiplier(IBlockState blockState, @Nullable IBlockAccess blockAccess, @Nullable BlockPos blockPos, int tintNdx) {
            if (isAccessible(blockAccess, blockPos)) {
                Biome biome = blockAccess.getBiome(blockPos);
                
                if (isClimateChunkCache(blockAccess, blockPos)) {
                    return ((ClimateChunkCacheAccess)blockAccess).getTallGrassColor(blockPos);
                }
                
                if (biome instanceof BiomeBeta && BetaColorSampler.INSTANCE.canSampleBiomeColor()) {
                    return BetaColorSampler.INSTANCE.getTallGrassColor(blockPos);
                }
                
                return BiomeColorHelper.getGrassColorAtPos(blockAccess, blockPos);
            }
            
            return (blockState.<BlockTallGrass.EnumType>getValue(BlockTallGrass.TYPE) == BlockTallGrass.EnumType.DEAD_BUSH) ?
                ModernBetaBiomeColors.WHITE :
                ColorizerGrass.getGrassColor(0.5, 1.0);
        }
    }
    
    private static class BlockColorReeds implements IBlockColor {
        @Override
        public int colorMultiplier(IBlockState blockState, @Nullable IBlockAccess blockAccess, @Nullable BlockPos blockPos, int tintNdx) {
            if (isAccessible(blockAccess, blockPos)) {
                if (blockAccess.getBiome(blockPos) instanceof ModernBetaBiome && ModernBetaConfig.visualOptions.useOldSugarCaneColor) {
                    return ModernBetaBiomeColors.WHITE;
                }
                
                return BiomeColorHelper.getGrassColorAtPos(blockAccess, blockPos);
            }
            
            return -1;
        }
    }
}
