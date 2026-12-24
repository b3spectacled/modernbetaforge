package mod.bespectacled.modernbetaforge.compat.simpledimensions;

import java.io.IOException;
import java.lang.reflect.Field;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.Level;

import lumien.simpledimensions.client.gui.GuiCreateDimension;
import mod.bespectacled.modernbetaforge.ModernBeta;
import mod.bespectacled.modernbetaforge.client.gui.screen.GuiScreenCustomizeWorld;
import mod.bespectacled.modernbetaforge.compat.ModCompat;
import mod.bespectacled.modernbetaforge.compat.cubicchunks.CompatCubicChunks;
import mod.bespectacled.modernbetaforge.world.WorldTypeManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class SimpleDimensionsGuiCreateDimension extends GuiCreateDimension {
    private static Field worldSeedField;
    
    private int selectedIndex;
    
    public SimpleDimensionsGuiCreateDimension(Gui gui) {
        super(gui);
    }
    
    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
    }
    
    public String getWorldSeed() {
        try {
            if (worldSeedField == null) {
                worldSeedField = getSimpleDimensionSeedField();
            }
            
            if (worldSeedField != null) {
                worldSeedField.setAccessible(true);
                return (String)worldSeedField.get((GuiCreateDimension)this);
            }
        } catch (Exception e) {
            ModernBeta.log(Level.ERROR, "Couldn't access Simple Dimensions' world seed field!");
            ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
        }
        
        return "";
    }
    
    public String getGeneratorSettings() {
        return this.chunkProviderSettingsJson;
    }
    
    public void setWorldSeed(String worldSeed) {
        try {
            if (worldSeedField == null) {
                worldSeedField = getSimpleDimensionSeedField();
            }
            
            if (worldSeedField != null) {
                worldSeedField.setAccessible(true);
                worldSeedField.set((GuiCreateDimension)this, worldSeed);
            }
        } catch (Exception e) {
            ModernBeta.log(Level.ERROR, "Couldn't access Simple Dimensions' world seed field!");
            ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
        }
    }
    
    public void setGeneratorSettings(String generatorSettings) {
        this.chunkProviderSettingsJson = generatorSettings;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        super.actionPerformed(button);
        
        if (button.enabled) {
            if (button.id == 5) {
                ++this.selectedIndex;

                if (this.selectedIndex >= WorldType.WORLD_TYPES.length) {
                    this.selectedIndex = 0;
                }

                while (!this.canCreateDebugWorld()) {
                    ++this.selectedIndex;

                    if (this.selectedIndex >= WorldType.WORLD_TYPES.length) {
                        this.selectedIndex = 0;
                    }
                }
            } else if (button.id == 8 && WorldType.WORLD_TYPES[this.selectedIndex] == WorldTypeManager.INSTANCE.getWorldType()) {
                // Force vanilla height limits for Cubic Chunks
                ModCompat.HEIGHT_MANAGER.setForceVanilla(ModCompat.isCompatLoaded(CompatCubicChunks.MOD_ID));
                mc.displayGuiScreen(new GuiScreenCustomizeWorld(this, this.chunkProviderSettingsJson, () -> ModCompat.HEIGHT_MANAGER.setForceVanilla(false)));
            }
        }
    }
    
    private boolean canCreateDebugWorld() {
        WorldType worldtype = WorldType.WORLD_TYPES[this.selectedIndex];
        
        return worldtype != null && worldtype.canBeCreated() ?
            (worldtype == WorldType.DEBUG_ALL_BLOCK_STATES ? isShiftKeyDown() : true) :
            false;
    }

    private static Field getSimpleDimensionSeedField() {
        Field[] fields = GuiCreateDimension.class.getDeclaredFields();
        
        for (Field field : fields) {
            String name = field.getName();
            
            if (name.equals("worldSeed") || name.equals("field_146329_I")) {
                return field;
            }
        }
        
        return null;
    }
    
}
