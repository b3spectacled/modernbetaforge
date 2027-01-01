package mod.bespectacled.modernbetaforge.client.color;

import java.util.Optional;

import mod.bespectacled.modernbetaforge.api.world.biome.climate.ClimateSampler;
import mod.bespectacled.modernbetaforge.api.world.biome.climate.Clime;
import mod.bespectacled.modernbetaforge.api.world.biome.climate.SkyClimateSampler;
import mod.bespectacled.modernbetaforge.config.ModernBetaConfig;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.ColorizerFoliage;
import net.minecraft.world.ColorizerGrass;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class BetaColorSampler {
    public static final BetaColorSampler INSTANCE = new BetaColorSampler();
    
    private Optional<ClimateSampler> climateSampler;
    private Optional<SkyClimateSampler> skyClimateSampler;
    private int snowLineOffset;
    private boolean receiveClimateInfo;
    
    private BetaColorSampler() {
        this.climateSampler = Optional.empty();
        this.skyClimateSampler = Optional.empty();
        this.snowLineOffset = 64;
    }
    
    public void resetClimateSamplers() {
        this.climateSampler = Optional.empty();
        this.skyClimateSampler = Optional.empty();
        this.receiveClimateInfo = false;
    }
    
    public void setClimateSampler(ClimateSampler climateSampler) {
        this.setClimateSampler(climateSampler, 64);
    }
    
    public void setClimateSampler(ClimateSampler climateSampler, int snowLineOffset) {
        this.climateSampler = Optional.ofNullable(climateSampler);
        this.snowLineOffset = snowLineOffset;
    }
    
    public void setSkyClimateSampler(SkyClimateSampler skyClimateSampler) {
        this.skyClimateSampler = Optional.ofNullable(skyClimateSampler);
    }
    
    public void setReceiveClimateInfo(boolean receiveClimateInfo) {
        this.receiveClimateInfo = receiveClimateInfo;
    }
    
    public int getSkyColor(BlockPos blockPos) {
        float temp = this.skyClimateSampler.isPresent() ?
            (float)this.skyClimateSampler.get().sampleSkyTemp(blockPos.getX(), blockPos.getZ()) :
            0.5f;
        
        return getSkyColor(temp);
    }
    
    public int getGrassColor(BlockPos blockPos) {
        Clime clime = this.climateSampler.isPresent() ?
            this.climateSampler.get().sample(blockPos.getX(), blockPos.getZ()) :
            Clime.DEFAULT;

        return getBiomeColor(clime, blockPos.getY(), this.snowLineOffset, ColorizerGrass::getGrassColor);
    }
    
    public int getFoliageColor(BlockPos blockPos) {
        Clime clime = this.climateSampler.isPresent() ?
            this.climateSampler.get().sample(blockPos.getX(), blockPos.getZ()) :
            Clime.DEFAULT;
        
        return getBiomeColor(clime, blockPos.getY(), this.snowLineOffset, ColorizerFoliage::getFoliageColor);
    }
    
    public int getTallGrassColor(BlockPos blockPos) {
        int x = blockPos.getX();
        int y = blockPos.getY();
        int z = blockPos.getZ();

        long shift = x * 0x2fc20f + z * 0x5d8875 + y;
        shift = shift * shift * 0x285b825L + shift * 11L;
        x = (int) ((long) x + (shift >> 14 & 31L));
        y = (int) ((long) y + (shift >> 19 & 31L));
        z = (int) ((long) z + (shift >> 24 & 31L));
        
        Clime clime = this.climateSampler.isPresent() ?
            this.climateSampler.get().sample(blockPos.getX(), blockPos.getZ()) :
            Clime.DEFAULT;

        return getBiomeColor(clime, blockPos.getY(), this.snowLineOffset, ColorizerGrass::getGrassColor);
    }
    
    public boolean canSampleBiomeColor() {
        return this.receiveClimateInfo || this.climateSampler.isPresent() && this.climateSampler.get().sampleBiomeColor();
    }
    
    public boolean canSampleSkyColor() {
        return this.skyClimateSampler.isPresent() && this.skyClimateSampler.get().sampleSkyColor();
    }
    
    public boolean receivedClimateInfo() {
        return this.receiveClimateInfo;
    }
    
    public static int getSkyColor(float temp) {
        temp /= 3F;
        temp = MathHelper.clamp(temp, -1F, 1F);
        
        return MathHelper.hsvToRGB(0.6222222F - temp * 0.05F, 0.5F + temp * 0.1F, 1.0F);
    }
    
    public static int getBiomeColor(Clime clime, int y, int snowLineOffset, Colorizer colorizer) {
        double temp = MathHelper.clamp(clime.temp() - getTempOffset(y, snowLineOffset), 0.0, 1.0);

        return colorizer.getColor(temp, clime.rain());
    }
    
    private static double getTempOffset(int y, int seaLevel) {
        boolean useHeightTempGradient = ModernBetaConfig.visualOptions.useHeightTempGradient;
        y = Math.max(y, 0);
        
        return useHeightTempGradient ? MathHelper.clamp(1.0 - (seaLevel + 64) / (double)y, 0.0, 0.5) : 0.0;
    }
    
    @FunctionalInterface
    public static interface Colorizer {
        int getColor(double temp, double rain);
    }
}
