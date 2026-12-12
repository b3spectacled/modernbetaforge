package mod.bespectacled.modernbetaforge.compat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.Level;

import mod.bespectacled.modernbetaforge.ModernBeta;
import mod.bespectacled.modernbetaforge.compat.bettermineshafts.CompatBetterMineshafts;
import mod.bespectacled.modernbetaforge.compat.biomesoplenty.CompatBiomesOPlenty;
import mod.bespectacled.modernbetaforge.compat.buildcraft.CompatBuildCraftEnergy;
import mod.bespectacled.modernbetaforge.compat.cubicchunks.CompatCubicChunks;
import mod.bespectacled.modernbetaforge.compat.defiledlands.CompatDefiledLands;
import mod.bespectacled.modernbetaforge.compat.depthsupdate.CompatDepthsUpdate;
import mod.bespectacled.modernbetaforge.compat.dynamictrees.CompatDynamicTrees;
import mod.bespectacled.modernbetaforge.compat.futuremc.CompatFutureMC;
import mod.bespectacled.modernbetaforge.compat.galacticraft.CompatGalacticraft;
import mod.bespectacled.modernbetaforge.compat.nether_api.CompatNetherAPI;
import mod.bespectacled.modernbetaforge.compat.oe.CompatOE;
import mod.bespectacled.modernbetaforge.compat.simpledimensions.CompatSimpleDimensions;
import mod.bespectacled.modernbetaforge.compat.thaumcraft.CompatThaumcraft;
import mod.bespectacled.modernbetaforge.compat.tropicraft.CompatTropicraft;
import mod.bespectacled.modernbetaforge.world.setting.ModernBetaGeneratorSettings;
import net.minecraftforge.fml.common.Loader;

public class ModCompat {
    public static final Map<String, Compat> LOADED_COMPATS = new LinkedHashMap<>();
    public static final HeightManager HEIGHT_MANAGER = new HeightManager();
    public static final NetherManager NETHER_MANAGER = new NetherManager();
    
    public static void loadCompat() {
        if (!Loader.isModLoaded("mixinbooter")) {
            ModernBeta.log(Level.WARN, "MixinBooter was not found or an alternate mixin loader was installed..");
        }
        
        loadCompat(new CompatBiomesOPlenty());
        loadCompat(new CompatGalacticraft());
        loadCompat(new CompatNetherAPI());
        loadCompat(new CompatDynamicTrees());
        loadCompat(new CompatBuildCraftEnergy());
        loadCompat(new CompatThaumcraft());
        loadCompat(new CompatBetterMineshafts());
        loadCompat(new CompatFutureMC());
        loadCompat(new CompatOE());
        loadCompat(new CompatDepthsUpdate());
        loadCompat(new CompatCubicChunks());
        loadCompat(new CompatTropicraft());
        loadCompat(new CompatDefiledLands());
    }
    
    public static void preLoadCompat() { }
    
    public static void postLoadCompat() {
        loadCompat(new CompatSimpleDimensions());
    }
    
    public static boolean isCompatLoaded(String modId) {
        return LOADED_COMPATS.containsKey(modId);
    }
    
    public static void loadCompat(Compat compat) {
        String modId = compat.getModId();
        
        if (Loader.isModLoaded(modId)) {
            try {
                ModernBeta.log(Level.INFO, String.format("Found mod '%s'..", modId));
                compat.load();
                HEIGHT_MANAGER.checkCompat(compat);
                NETHER_MANAGER.checkCompat(compat);
                LOADED_COMPATS.put(modId, compat);
                
            } catch (Exception e) {
                ModernBeta.log(Level.ERROR, String.format("Couldn't load compat for mod '%s'!", modId));
                ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
            }
        }
    }

    @SuppressWarnings("deprecation")
    public static class HeightManager {
        private Compat compat;
        private HeightCompat heightCompat;
        private int numHeightMods;
        private boolean warned;
        private boolean forceVanilla;
        
        private HeightManager() { }
        
        public boolean extendsHeight() {
            return this.numHeightMods == 1 && this.heightCompat.extendHeight() && !this.forceVanilla;
        }
        
        public int getMinHeight() {
            int height = this.heightCompat != null && !this.forceVanilla ? this.heightCompat.getMinHeight() : ModernBetaGeneratorSettings.MIN_FLOOR;
            
            return Math.max(height, ModernBetaGeneratorSettings.MIN_MIN_HEIGHT);
        }
        
        public int getMaxHeight() {
            int height = this.heightCompat != null && !this.forceVanilla ?  this.heightCompat.getMaxHeight() : ModernBetaGeneratorSettings.MAX_HEIGHT;
            
            return Math.min(height, ModernBetaGeneratorSettings.MAX_MAX_HEIGHT);
        }
        
        public String getModId() {
            return this.compat.getModId();
        }
        
        public String getModRecommendedVersion() {
            return this.compat.getRecommendedModVersion();
        }
        
        public String getModTooltip() {
            return this.compat.getModTooltip();
        }
        
        public void setForceVanilla(boolean forceVanilla) {
            this.forceVanilla = forceVanilla;
        }
        
        private void checkCompat(Compat compat) {
            if (compat instanceof HeightCompat) {
                this.compat = compat;
                this.heightCompat = (HeightCompat)compat;
                this.numHeightMods++;
            }
            
            if (this.numHeightMods > 1 && !this.warned) {
                ModernBeta.log(Level.WARN, "More than one height extension mod is installed. Related generator settings will be disabled.");
                this.warned = true;
            }
        }
    }
    
    public static class NetherManager {
        private List<String> incompatibleModIds;
        private boolean isCompatible;
        
        private NetherManager() { 
            this.incompatibleModIds = new ArrayList<>();
            this.isCompatible = true;
        }
        
        public boolean isCompatible() {
            return this.isCompatible;
        }
        
        public List<String> getIncompatibleModIds() {
            return new ArrayList<>(this.incompatibleModIds);
        }
        
        private void checkCompat(Compat compat) {
            if (compat instanceof NetherCompat && !((NetherCompat)compat).isCompatible()) {
                this.isCompatible = false;
                this.incompatibleModIds.add(compat.getModId());
            }
        }
    }
} 
