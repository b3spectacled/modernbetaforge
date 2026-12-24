package mod.bespectacled.modernbetaforge.client.gui.screen;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Random;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.imageio.ImageIO;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.Level;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.google.common.collect.ImmutableMap;
import com.google.common.primitives.Longs;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import mod.bespectacled.modernbetaforge.ModernBeta;
import mod.bespectacled.modernbetaforge.api.registry.ModernBetaRegistries;
import mod.bespectacled.modernbetaforge.api.world.biome.source.BiomeSource;
import mod.bespectacled.modernbetaforge.api.world.chunk.source.ChunkSource;
import mod.bespectacled.modernbetaforge.api.world.chunk.source.FiniteChunkSource;
import mod.bespectacled.modernbetaforge.api.world.chunk.surface.SurfaceBuilder;
import mod.bespectacled.modernbetaforge.client.color.BetaColorSampler;
import mod.bespectacled.modernbetaforge.client.gui.GuiColors;
import mod.bespectacled.modernbetaforge.client.gui.GuiUtil;
import mod.bespectacled.modernbetaforge.client.gui.element.GuiBoundsChecker;
import mod.bespectacled.modernbetaforge.client.gui.modal.GuiModalLocateBiome;
import mod.bespectacled.modernbetaforge.compat.ModCompat;
import mod.bespectacled.modernbetaforge.compat.bettermineshafts.CompatBetterMineshafts;
import mod.bespectacled.modernbetaforge.config.ModernBetaConfig;
import mod.bespectacled.modernbetaforge.util.DrawUtil;
import mod.bespectacled.modernbetaforge.util.ExecutorWrapper;
import mod.bespectacled.modernbetaforge.util.MathUtil;
import mod.bespectacled.modernbetaforge.util.chunk.HeightmapChunk;
import mod.bespectacled.modernbetaforge.world.biome.injector.BiomeInjectionRules;
import mod.bespectacled.modernbetaforge.world.biome.injector.BiomeInjectionRules.BiomeInjectionContext;
import mod.bespectacled.modernbetaforge.world.biome.injector.BiomeInjectionStep;
import mod.bespectacled.modernbetaforge.world.setting.ModernBetaGeneratorSettings;
import mod.bespectacled.modernbetaforge.world.structure.ModernBetaStructures;
import mod.bespectacled.modernbetaforge.world.structure.sim.StructureSim;
import mod.bespectacled.modernbetaforge.world.structure.sim.StructureSimBetterMineshafts;
import mod.bespectacled.modernbetaforge.world.structure.sim.StructureSimMansion;
import mod.bespectacled.modernbetaforge.world.structure.sim.StructureSimMineshaft;
import mod.bespectacled.modernbetaforge.world.structure.sim.StructureSimMonument;
import mod.bespectacled.modernbetaforge.world.structure.sim.StructureSimScatteredFeature;
import mod.bespectacled.modernbetaforge.world.structure.sim.StructureSimStronghold;
import mod.bespectacled.modernbetaforge.world.structure.sim.StructureSimVillage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListButton;
import net.minecraft.client.gui.GuiPageButtonList.GuiResponder;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlider;
import net.minecraft.client.gui.GuiSlider.FormatHelper;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Biomes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiScreenCustomizePreview extends GuiScreen implements GuiResponder, FormatHelper {
    private enum ProgressState {
        NOT_STARTED, STARTED, FAILED, SUCCEEDED, LOADED, CANCELED, CANCELING;
    }
    
    private enum CopyState {
        HOVERING, SEED, USE_SEED, TELEPORT
    }
    
    private static final File SCREENSHOT_DIR = new File(Minecraft.getMinecraft().gameDir, "screenshots");
    private static final String PREFIX = "createWorld.customize.preview.modernbetaforge.";
    private static final Map<ResourceLocation, ResourceLocation> STRUCTURE_ICONS = ImmutableMap.<ResourceLocation, ResourceLocation>builder()
        .put(ModernBetaStructures.VILLAGE, ModernBeta.createRegistryKey("textures/gui/preview/village.png"))
        .put(ModernBetaStructures.STRONGHOLD, ModernBeta.createRegistryKey("textures/gui/preview/stronghold.png"))
        .put(ModernBetaStructures.MINESHAFT, ModernBeta.createRegistryKey("textures/gui/preview/mineshaft.png"))
        .put(ModernBetaStructures.MONUMENT, ModernBeta.createRegistryKey("textures/gui/preview/monument.png"))
        .put(ModernBetaStructures.MANSION, ModernBeta.createRegistryKey("textures/gui/preview/mansion.png"))
        .put(ModernBetaStructures.TEMPLE, ModernBeta.createRegistryKey("textures/gui/preview/temple.png"))
        .build();
    private static final int STRUCTURE_ICON_SIZE = 10;
    private static final int STRUCTURE_NOTE_ROW_LEN = 200;
    
    private static final int MAP_PADDING = 32;
    private static final int MAP_Y_OFFSET = 20;
    private static final int HINT_TEXT_OFFSET = 30;
    private static final int CENTERED_HINT_TEXT_OFFSET = 22;
    private static final int BOX_W_PADDING = 56;
    private static final int BOX_T_PADDING = 8;
    private static final int BOX_B_PADDING = 18;
    private static final int CENTERED_BOX_T_PADDING = 8;
    private static final int CENTERED_BOX_B_PADDING = 8;
    private static final int PROGRESS_BAR_W_PADDING = 10;
    private static final int PROGRESS_TEXT_OFFSET = 14;
    private static final int BUTTON_WIDTH = 120;
    private static final int TEXT_BOX_PADDING = 4;
    
    private static final int GUI_ID_BIOME_COLORS = 0;
    private static final int GUI_ID_ZOOM = 1;
    private static final int GUI_ID_GENERATE = 2;
    private static final int GUI_ID_CANCEL = 3;
    private static final int GUI_ID_STRUCTURES = 4;
    private static final int GUI_ID_SCREENSHOT = 5;
    private static final int GUI_ID_LOCATE_BIOME = 6;
    
    private static final long COPIED_SEED_DISPLAY_TIME = 1000L;
    private static final long GENERATION_DISPLAY_TIME = 5000L;
    
    private final GuiScreenCustomizeWorld parent;
    private final String worldSeed;
    private final ModernBetaGeneratorSettings settings;
    private final ExecutorWrapper executor;
    private final GuiBoundsChecker mapBounds;
    private final GuiBoundsChecker seedFieldBounds;
    private final GuiBoundsChecker useSeedLabelBounds;
    private final GuiBoundsChecker steveBounds;
    private final Map<Long, StructureInfo> structureMap;
    private final Map<Long, GuiBoundsChecker> structureBounds;
    
    protected String title;
    
    private long seed;
    private ChunkSource chunkSource;
    private BiomeSource biomeSource;
    private SurfaceBuilder surfaceBuilder;
    private BiomeInjectionRules injectionRules;
    private Map<ResourceLocation, StructureSim> structureSims;

    private GuiSlider sliderZoom;
    private GuiListButton buttonBiomeBlend;
    private GuiListButton buttonStructures;
    private GuiButton buttonGenerate;
    private GuiButton buttonCancel;
    private GuiButton buttonScreenshot;
    private GuiButton buttonLocateBiome;
    private EmptyListPreset list;
    @SuppressWarnings("unused")
    private ProgressState prevState;
    private ProgressState state;
    private PreviewSettings previewSettings;
    private PreviewSettings selectedPreviewSettings;
    private MapTexture prevMapTexture;
    private MapTexture mapTexture;
    private CopyState copyState;
    private Supplier<String> tpCallback;
    private Biome searchBiome;
    private int searchSteps;
    private float progress;
    private double progressLen;
    private long copiedTime;
    private boolean haltGeneration;
    private long hoveredStructurePos;
    private boolean hoveredStructure;
    private boolean savingScreenshot;
    private float generationTime;
    private long generationDisplayTime;
    private float targetElevation;
    private float elevation;
    private boolean isFocused;
    
    public GuiScreenCustomizePreview(GuiScreenCustomizeWorld parent, String worldSeed, ModernBetaGeneratorSettings settings, PreviewSettings previewSettings) {
        this.title = I18n.format(PREFIX + "title");
        this.parent = parent;
        this.worldSeed = worldSeed;
        this.settings = settings;
        this.executor = new ExecutorWrapper(1, "map_preview");
        this.mapBounds = new GuiBoundsChecker();
        this.seedFieldBounds = new GuiBoundsChecker();
        this.useSeedLabelBounds = new GuiBoundsChecker();
        this.steveBounds = new GuiBoundsChecker();
        this.structureMap = new Long2ObjectOpenHashMap<>();
        this.structureBounds = new Long2ObjectOpenHashMap<>();

        this.seed = parseSeed(worldSeed);
        this.initSources(this.seed, settings);
        
        this.state = ProgressState.NOT_STARTED;
        this.previewSettings = new PreviewSettings(previewSettings);
        this.mapTexture = new MapTexture(this, ModernBeta.createRegistryKey("map_preview"));
        this.searchBiome = Biomes.PLAINS;
        this.searchSteps = 64;
        this.progress = 0.0f;
        this.isFocused = true;
    }
    
    @Override
    public void initGui() {
        this.list = new EmptyListPreset(this);
        
        int zoomNdx = ModernBetaGeneratorSettings.LEVEL_WIDTHS.indexOf(this.previewSettings.zoom);
        
        int minButtonWidth = BUTTON_WIDTH - 20;
        int maxButtonWidth = BUTTON_WIDTH + 80;
        int buttonWidth = GuiUtil.getButtonWidth(BUTTON_WIDTH, minButtonWidth, maxButtonWidth, this.width);
        
        int centerX = this.width / 2;
        int viewportSize = this.getViewportSize();
        int viewportX = this.getViewportX();
        int viewportY = this.getViewportY();
        
        int buttonLocateX = centerX - buttonWidth / 2 - GuiUtil.BUTTON_SPACE - buttonWidth;
        int buttonGenerateX = centerX - buttonWidth / 2;
        int buttonCancelX = centerX + buttonWidth / 2 + GuiUtil.BUTTON_SPACE;
        
        int buttonZoomX = buttonLocateX;
        int buttonBiomeX = buttonGenerateX;
        int buttonStructureX = buttonCancelX;
        
        int buttonR0Y = this.height - 27;
        int buttonR1Y = this.height - 50;
        
        int buttonScreenshotX = viewportX + viewportSize + GuiUtil.BUTTON_SPACE / 2;
        int buttonScreenshotY = viewportY - GuiUtil.BUTTON_SPACE / 2;
        
        this.buttonList.clear();
        this.buttonLocateBiome = this.addButton(new GuiButton(GUI_ID_LOCATE_BIOME, buttonLocateX, buttonR0Y, buttonWidth, 20, I18n.format(PREFIX + "locateBiome")));
        this.buttonGenerate = this.addButton(new GuiButton(GUI_ID_GENERATE, buttonGenerateX, buttonR0Y, buttonWidth, 20, I18n.format(PREFIX + "generate")));
        this.buttonCancel =  this.addButton(new GuiButton(GUI_ID_CANCEL, buttonCancelX, buttonR0Y, buttonWidth, 20, I18n.format("gui.cancel")));
        
        this.sliderZoom = this.addButton(new GuiSlider(this, GUI_ID_ZOOM, buttonZoomX, buttonR1Y, PREFIX + "zoom", 2, ModernBetaGeneratorSettings.LEVEL_WIDTHS.size() - 1, zoomNdx, this));
        this.buttonBiomeBlend = this.addButton(new GuiListButton(this, GUI_ID_BIOME_COLORS, buttonBiomeX, buttonR1Y, I18n.format(PREFIX + "biomeBlend"), true));
        this.buttonStructures = this.addButton(new GuiListButton(this, GUI_ID_STRUCTURES, buttonStructureX, buttonR1Y, I18n.format(PREFIX + "structures"), true));
        
        this.buttonScreenshot = this.addButton(new GuiButton(GUI_ID_SCREENSHOT, buttonScreenshotX, buttonScreenshotY, 20, 20, "\u2399"));

        this.sliderZoom.width = buttonWidth;
        this.buttonBiomeBlend.width = buttonWidth;
        this.buttonStructures.width = buttonWidth;
        this.buttonBiomeBlend.setValue(this.previewSettings.useBiomeBlend);
        this.buttonStructures.setValue(this.previewSettings.useStructures);
        
        this.mapBounds.updateBounds(viewportX, viewportY, viewportSize, viewportSize);
        this.seedFieldBounds.updateBounds(this.getSeedFieldX(), this.getSeedFieldY(), this.getSeedFieldWidth(), this.fontRenderer.FONT_HEIGHT);
        this.useSeedLabelBounds.updateBounds(this.getUseSeedLabelX(), this.getUseSeedLabelY(), this.getUseSeedLabelWidth(), this.fontRenderer.FONT_HEIGHT);
        this.updateButtonValidity();
    }
    
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        
        int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
        int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
        
        this.seedFieldBounds.updateHovered(mouseX, mouseY);
        this.useSeedLabelBounds.updateHovered(mouseX, mouseY);
        this.mapBounds.updateHovered(mouseX, mouseY);
    }
    
    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.list.drawScreen(mouseX, mouseY, partialTicks);
        super.drawScreen(mouseX, mouseY, partialTicks);
        
        this.drawCenteredString(this.fontRenderer, this.title, this.width / 2, 14, GuiColors.RGB_WHITE);
        
        if (System.currentTimeMillis() - this.copiedTime > COPIED_SEED_DISPLAY_TIME) {
            this.copyState = CopyState.HOVERING;
        }
        
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        int viewportSize = this.getViewportSize();
        int viewportX = this.getViewportX();
        int viewportY = this.getViewportY();

        int boxL = centerX - BOX_W_PADDING;
        int boxR = centerX + BOX_W_PADDING;
        int boxT = centerY - HINT_TEXT_OFFSET - BOX_T_PADDING;
        int boxB = centerY - PROGRESS_TEXT_OFFSET + BOX_B_PADDING;
        
        int centeredBoxL;
        int centeredBoxR;
        int centeredBoxT = centerY - CENTERED_HINT_TEXT_OFFSET - CENTERED_BOX_T_PADDING;
        int centeredBoxB = centerY - CENTERED_HINT_TEXT_OFFSET + this.fontRenderer.FONT_HEIGHT + CENTERED_BOX_B_PADDING;
        
        int progressHeight = centerY - PROGRESS_TEXT_OFFSET;
        int progressBarLen = boxR - boxL - PROGRESS_BAR_W_PADDING * 2;

        double progressLen = progressBarLen * this.progress;
        progressLen = MathHelper.clampedLerp(this.progressLen, progressLen, partialTicks * 0.25);
        progressLen = MathHelper.clamp(progressLen, 0.0, progressBarLen);
        this.progressLen = progressLen;
        
        int progressBarL = boxL + PROGRESS_BAR_W_PADDING;
        double progressBarR = progressBarL + progressLen;
        int progressBarT = progressHeight - 2;
        int progressBarB = progressHeight + 10;
        int progressBarMaxR = progressBarL + progressBarLen;
        
        drawRect(viewportX, viewportY, viewportX + viewportSize, viewportY + viewportSize, GuiColors.ARGB_TRANS_GREY_050_000);
        this.drawHorizontalLine(viewportX - 1, viewportX + viewportSize, viewportY - 1, GuiColors.ARGB_GREY_224);
        this.drawHorizontalLine(viewportX - 1, viewportX + viewportSize, viewportY + viewportSize, GuiColors.ARGB_GREY_160);
        this.drawVerticalLine(viewportX - 1, viewportY - 1, viewportY + viewportSize, GuiColors.ARGB_GREY_224);
        this.drawVerticalLine(viewportX + viewportSize, viewportY - 1, viewportY + viewportSize, GuiColors.ARGB_GREY_160);
        
        String text;
        int textLen;
        
        switch(this.state) {
            case SUCCEEDED:
                this.mapTexture.loadMapTexture();
                this.buttonScreenshot.enabled = true;
                this.updateState(ProgressState.LOADED);
                // Allow cascading into LOADED case for smooth transition
        
            case LOADED:
                this.prevMapTexture.lerpAlpha(partialTicks, 0.5f, 0.0f);
                if (this.mapTexture.mapAlpha < 1.0f) {
                    this.prevMapTexture.drawMapTexture(viewportX, viewportY, viewportSize);
                    this.mapTexture.lerpAlpha(partialTicks, 0.5f, 1.0f);
                }
                
                this.mapTexture.drawMapTexture(viewportX, viewportY, viewportSize);
                this.drawCardinalDirections(viewportX, viewportY, viewportSize);
                this.drawStructureIcons(viewportX, viewportY, viewportSize, partialTicks);
                this.drawScreenshotTooltip(viewportX, viewportY, viewportSize, mouseX, mouseY);
                this.drawGenerationTime(viewportX, viewportY, viewportSize, partialTicks);
                break;
                
            case STARTED:
                this.drawPreviousTerrainMap(viewportX, viewportY, viewportSize, partialTicks);
                this.drawProgressBox(boxL, boxR, boxT, boxB);
                this.drawCenteredString(this.fontRenderer, I18n.format(PREFIX + "progress"), centerX, centerY - HINT_TEXT_OFFSET, GuiColors.RGB_WHITE);
                
                if (this.chunkSource instanceof FiniteChunkSource && !((FiniteChunkSource)this.chunkSource).hasPregenerated()) {
                    String levelProgressText = ((FiniteChunkSource)this.chunkSource).getPhase();
                    
                    if (levelProgressText != null) {
                        this.drawCenteredString(this.fontRenderer, levelProgressText + "..", centerX, progressHeight, GuiColors.RGB_WHITE);
                    }
                } else {
                    GuiUtil.drawRect(progressBarL, progressBarT, progressBarR, progressBarB, GuiColors.ARGB_TRANS_GREEN);
                    
                    GuiUtil.drawRect(progressBarL, progressBarT, progressBarL + 1, progressBarB, GuiColors.ARGB_TRANS_WHITE_120);
                    GuiUtil.drawRect(progressBarL, progressBarT, progressBarR, progressBarT + 1, GuiColors.ARGB_TRANS_WHITE_120);
                    GuiUtil.drawRect(progressBarR, progressBarT, progressBarR - 1, progressBarB, GuiColors.ARGB_TRANS_GREY_050_000);
                    GuiUtil.drawRect(progressBarL, progressBarB, progressBarR, progressBarB - 1, GuiColors.ARGB_TRANS_GREY_050_000);
                    
                    this.drawHorizontalLine(progressBarL - 2, progressBarMaxR + 1, progressBarT - 2, GuiColors.ARGB_GREY_224);
                    this.drawHorizontalLine(progressBarL - 2, progressBarMaxR + 1, progressBarB + 1, GuiColors.ARGB_GREY_160);
                    this.drawVerticalLine(progressBarL - 2, progressBarB + 1, progressBarT - 2, GuiColors.ARGB_GREY_224);
                    this.drawVerticalLine(progressBarMaxR + 1, progressBarB + 1, progressBarT - 2, GuiColors.ARGB_GREY_160);
                    
                    this.drawCenteredString(this.fontRenderer, String.format("%d%%", (int)(this.progress * 100.0)), centerX, progressHeight, GuiColors.RGB_WHITE);
                }
                break;
                
            case FAILED:
                text = I18n.format(PREFIX + "failure");
                textLen = this.fontRenderer.getStringWidth(text);
                centeredBoxL = centerX - textLen / 2 - 8;
                centeredBoxR = centerX + textLen / 2 + 8;
                
                this.drawCenteredString(this.fontRenderer, text, centerX, centerY - CENTERED_HINT_TEXT_OFFSET, GuiColors.RGB_LIGHT_RED);
                break;
            
            case CANCELING:
                text = I18n.format(PREFIX + "canceling");
                textLen = this.fontRenderer.getStringWidth(text);
                centeredBoxL = centerX - textLen / 2 - 8;
                centeredBoxR = centerX + textLen / 2 + 8;
                
                this.drawPreviousTerrainMap(viewportX, viewportY, viewportSize, partialTicks);
                this.drawProgressBox(centeredBoxL, centeredBoxR, centeredBoxT, centeredBoxB);
                this.drawCenteredString(this.fontRenderer, text, centerX, centerY - CENTERED_HINT_TEXT_OFFSET, GuiColors.RGB_WHITE);
                break;
                
            case CANCELED:
                this.drawPreviousTerrainMap(viewportX, viewportY, viewportSize, partialTicks);
                break;
                
            default:
                text = I18n.format(PREFIX + "hint");
                this.drawCenteredString(this.fontRenderer, text, centerX, centerY - CENTERED_HINT_TEXT_OFFSET, GuiColors.RGB_WHITE);
        }
        
        if (ModernBetaConfig.guiOptions.displayPreviewElevationBar) {
            this.drawElevationBar(viewportX, viewportY, viewportSize, mouseX, mouseY, partialTicks);
        }
        
        this.drawSeedText(mouseX, mouseY);
        this.drawMapTooltip(viewportSize, mouseX, mouseY);

        if (this.buttonStructures.isMouseOver() && this.copyState == CopyState.HOVERING && this.buttonStructures.enabled) {
            String structureNote = I18n.format(PREFIX + "structuresNote");
            this.drawHoveringText(this.fontRenderer.listFormattedStringToWidth(structureNote, STRUCTURE_NOTE_ROW_LEN), mouseX, mouseY);
        }
    }
    
    @Override
    public void updateScreen() {
        super.updateScreen();
        
        if (this.state == ProgressState.CANCELED) {
            this.exit();
        }
    }
    
    @Override
    public String getText(int id, String entryString, float entryValue) {
        if (id == GUI_ID_ZOOM) {
            return String.format(
                "%s: %d %s",
                entryString,
                ModernBetaGeneratorSettings.LEVEL_WIDTHS.get((int)entryValue),
                I18n.format(PREFIX + "blocks")
            );
        }
        
        return String.format("%d", (int)entryValue);
    }

    @Override
    public void setEntryValue(int id, boolean value) { 
        if (id == GUI_ID_BIOME_COLORS) {
            this.previewSettings.useBiomeBlend = value;        
        } else if (id == GUI_ID_STRUCTURES) {
            this.previewSettings.useStructures = value;
        }
        
        this.updateButtonValidity();
    }

    @Override
    public void setEntryValue(int id, float value) {
        if (id == GUI_ID_ZOOM) {
            this.previewSettings.zoom = ModernBetaGeneratorSettings.LEVEL_WIDTHS.get((int)value);
        }
        
        this.updateButtonValidity();
    }

    @Override
    public void setEntryValue(int id, String value) { }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE && this.state == ProgressState.STARTED) {
            return;
        }
        
        super.keyTyped(typedChar, keyCode);
    }
    
    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            if (this.seedFieldBounds.isHovered()) {
                GuiScreen.setClipboardString(this.getFormattedSeed());
                ModernBeta.log(Level.DEBUG, I18n.format(PREFIX + "copiedSeed"));

                this.copyState = CopyState.SEED;
                this.copiedTime = System.currentTimeMillis();
                
            } else if (this.useSeedLabelBounds.isHovered()) {
                this.parent.setWorldSeed(this.getFormattedSeed());
                ModernBeta.log(Level.DEBUG, I18n.format(PREFIX + "copiedUseSeed"));
                
                this.copyState = CopyState.USE_SEED;
                this.copiedTime = System.currentTimeMillis();
                
            } else if (this.mapBounds.isHovered() && this.state == ProgressState.LOADED) {
                if (this.tpCallback != null) {
                    GuiScreen.setClipboardString(this.tpCallback.get());
                }
                ModernBeta.log(Level.DEBUG, I18n.format(PREFIX + "copiedTp"));
                
                this.copyState = CopyState.TELEPORT;
                this.copiedTime = System.currentTimeMillis();
                
            }
        }
        
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void actionPerformed(GuiButton guiButton) throws IOException {
        switch (guiButton.id) {
            case GUI_ID_GENERATE:
                this.createTerrainMap();
                break;
            case GUI_ID_CANCEL:
                this.haltGeneration = true;
                if (this.chunkSource instanceof FiniteChunkSource) {
                    ((FiniteChunkSource)this.chunkSource).haltGeneration();
                }
                
                this.updateState(this.state != ProgressState.STARTED ? ProgressState.CANCELED : ProgressState.CANCELING);
                break;
            case GUI_ID_SCREENSHOT:
                if (this.state != ProgressState.LOADED) {
                    break;
                }

                this.savingScreenshot = true;
                this.executor.queueRunnable(() -> {
                    try {
                        int zoom = this.selectedPreviewSettings.zoom;
                        String screenshotPath = String.format("%s_%d.png", this.getFormattedSeed(), zoom);
                        File screenshotFile = new File(SCREENSHOT_DIR, screenshotPath);
                        screenshotFile = screenshotFile.getCanonicalFile();
                        
                        ImageIO.write(this.mapTexture.getMapImage(), "png", screenshotFile);
                        ModernBeta.log(Level.DEBUG, String.format("Saved preview screenshot to %s..", screenshotFile));
                        
                        this.savingScreenshot = false;
                        this.updateButtonValidity();
                    } catch (IOException e) {
                        ModernBeta.log(Level.ERROR, "Couldn't save preview image!");
                        ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
                    }
                });

                break;
            case GUI_ID_LOCATE_BIOME:
                Consumer<GuiModalLocateBiome> onCancel = modal -> {
                    this.searchBiome = modal.getBiome();
                    this.searchSteps = modal.getSteps();
                    this.isFocused = true;
                };
                this.isFocused = false;
                this.mc.displayGuiScreen(new GuiModalLocateBiome(
                    this,
                    I18n.format(PREFIX + "locateBiome"),
                    modal -> this.isFocused = true,
                    onCancel,
                    this::sampleInjectedBiome,
                    this.searchBiome,
                    this.searchSteps
                ));
                break;
        }

        this.updateButtonValidity();
    }
    
    private int getViewportSize() {
        return Math.min(this.list.height, this.list.width) - EmptyListPreset.LIST_PADDING_TOP - EmptyListPreset.LIST_PADDING_BOTTOM - MAP_PADDING;
    }
    
    private int getViewportX() {
        return this.width / 2 - this.getViewportSize() / 2;
    }
    
    private int getViewportY() {
        return this.height / 2 - this.getViewportSize() / 2 - MAP_Y_OFFSET;
    }
    
    private void updateState(ProgressState state) {
        this.prevState = this.state;
        this.state = state;
    }
    
    private void createTerrainMap() {
        long time = System.currentTimeMillis();
        BufferedImage previousMap = this.mapTexture.mapImage;
        boolean sameBiomeBlend = this.selectedPreviewSettings != null &&
            this.previewSettings.useBiomeBlend == this.selectedPreviewSettings.useBiomeBlend;
        
        this.progressLen = 0.0;
        this.progress = 0.0f;
        this.setTargetElevation(this.chunkSource.getSeaLevel());
        this.elevation = this.targetElevation;
        this.selectedPreviewSettings = new PreviewSettings(this.previewSettings);
        this.haltGeneration = false;
        this.updateState(ProgressState.STARTED);
        this.updateButtonValidity();
        this.unloadMapTexture(this.prevMapTexture);
        
        this.prevMapTexture = new MapTexture(this, this.mapTexture.mapIdentifier, this.mapTexture.mapImage, this.mapTexture.mapTexture, 1.0f);
        this.mapTexture = new MapTexture(this, ModernBeta.createRegistryKey("map_preview_" + new Random().nextLong()));

        if (this.worldSeed.isEmpty()) {
            this.seed = new Random().nextLong();
            this.initSources(this.seed, this.settings);
            this.seedFieldBounds.updateBounds(this.getSeedFieldX(), this.getSeedFieldY(), this.getSeedFieldWidth(), this.fontRenderer.FONT_HEIGHT);
            this.useSeedLabelBounds.updateBounds(this.getUseSeedLabelX(), this.getUseSeedLabelY(), this.getUseSeedLabelWidth(), this.fontRenderer.FONT_HEIGHT);
        }
        
        Runnable runnable = () -> {
            try {
                ModernBeta.log(Level.DEBUG, String.format("Drawing terrain map of size %s", this.previewSettings.zoom));

                // Make sure to reset climate samplers if world was previously loaded.
                BetaColorSampler.INSTANCE.resetClimateSamplers();
                
                BufferedImage newMapImage = DrawUtil.createTerrainMap(
                    this.chunkSource,
                    this.biomeSource,
                    this.surfaceBuilder,
                    this.injectionRules,
                    this.previewSettings.zoom,
                    this.previewSettings.useBiomeBlend,
                    progress -> this.progress = progress,
                    () -> this.haltGeneration,
                    !this.worldSeed.isEmpty() && previousMap != null && sameBiomeBlend ? previousMap : null
                );

                if (newMapImage == null) {
                    ModernBeta.log(Level.DEBUG, "Terrain map drawing was canceled!");
                    this.mapTexture.loadMapImage(this.prevMapTexture.mapImage);
                    this.updateState(ProgressState.CANCELED);
                } else {
                    this.generationTime = (System.currentTimeMillis() - time) / 1000f;
                    ModernBeta.log(Level.DEBUG, String.format("Finished drawing terrain map in %2.3fs!", this.generationTime));
                    
                    // Takes additional time so process after capturing generation time.
                    this.mapTexture.loadMapImage(newMapImage);
                    this.sampleStructures();

                    // Set display timer once everything is done.
                    this.generationDisplayTime = System.currentTimeMillis();
                    
                    // Check if cancellation occurred at the same time as map preview generation completed,
                    // and prevent the race condition.
                    this.updateState(this.state == ProgressState.CANCELING ? ProgressState.CANCELED : ProgressState.SUCCEEDED);
                }
                
            } catch (Exception e) {
                ModernBeta.log(Level.ERROR, "Failed to draw terrain map!");
                ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
                this.updateState(ProgressState.FAILED);
                
            } finally {
                this.updateButtonValidity();
                
            }
        };
        
        this.executor.queueRunnable(runnable);
    }
    
    private void drawSeedText(int mouseX, int mouseY) {
        String seedPrefix = this.worldSeed.isEmpty() ? "Random " : "";
        String seedLabel = String.format("%s%s: ", seedPrefix, I18n.format(PREFIX + "seed"));
        String seedField = this.getFormattedSeed();
        String useSeedLabel = this.getFormattedUseSeedLabel();
        
        int seedTextLen = this.fontRenderer.getStringWidth(seedLabel + seedField + useSeedLabel);
        int seedFieldLen = this.getSeedFieldWidth();
        int seedFieldX = this.getSeedFieldX();
        int seedFieldHeight = this.getSeedFieldY();
        int useSeedLabelX = this.getUseSeedLabelX();
        int useSeedLableY = this.getUseSeedLabelY();
        
        boolean clicked = System.currentTimeMillis() - this.copiedTime < 100L;
        int seedColor = this.seedFieldBounds.isHovered() ?
            clicked ? GuiColors.RGB_GREY_160 : GuiColors.RGB_LIGHT_YELLOW :
            GuiColors.RGB_WHITE;
        int useSeedColor = this.useSeedLabelBounds.isHovered() ?
            clicked ? GuiColors.RGB_GREY_160 : GuiColors.RGB_LIGHT_YELLOW :
            GuiColors.RGB_WHITE;
        
        this.drawString(this.fontRenderer, seedLabel, this.width / 2 - seedTextLen / 2, seedFieldHeight, GuiColors.RGB_WHITE);
        this.drawString(this.fontRenderer, seedField, seedFieldX, seedFieldHeight, seedColor);
        this.drawString(this.fontRenderer, useSeedLabel, useSeedLabelX, useSeedLableY, useSeedColor);
        
        int seedUnderlineShadow = MathUtil.convertRGBtoARGB(4144959);
        int seedUnderline = MathUtil.convertRGBtoARGB(seedColor);
        
        if (!seedField.isEmpty()) {
            this.drawHorizontalLine(seedFieldX + 1, seedFieldX + seedFieldLen, seedFieldHeight + this.fontRenderer.FONT_HEIGHT + 1, seedUnderlineShadow);
            this.drawHorizontalLine(seedFieldX, seedFieldX + seedFieldLen - 1, seedFieldHeight + this.fontRenderer.FONT_HEIGHT, seedUnderline);
        }
        
        if (this.seedFieldBounds.isHovered() && this.copyState == CopyState.HOVERING) {
            this.drawHoveringText(I18n.format(PREFIX + "copySeed"), mouseX, mouseY);
        }
        
        if (this.useSeedLabelBounds.isHovered() && this.copyState == CopyState.HOVERING) {
            this.drawHoveringText(I18n.format(PREFIX + "copyUseSeed"), mouseX, mouseY);
        }
        
        switch (this.copyState) {
            case SEED:
                this.drawHoveringText(I18n.format(PREFIX + "copiedSeed"), mouseX, mouseY);
                break;
            case USE_SEED:
                this.drawHoveringText(I18n.format(PREFIX + "copiedUseSeed"), mouseX, mouseY);
                break;
            case TELEPORT:
                this.drawHoveringText(I18n.format(PREFIX + "copiedTp"), mouseX, mouseY);
                break;
            default:
        }
    }

    private void drawCardinalDirections(int viewportX, int viewportY, int viewportSize) {
        int fontHeight = this.fontRenderer.FONT_HEIGHT;
        int centerV = viewportSize / 2;
        
        int NW = this.fontRenderer.getStringWidth("N");
        int SW = this.fontRenderer.getStringWidth("S");
        int EW = this.fontRenderer.getStringWidth("E");
        int WW = this.fontRenderer.getStringWidth("W");
        
        int nX = viewportX + centerV + NW / 2;
        int nY = viewportY + 2;
        int sX = viewportX + centerV + SW / 2;
        int sY = viewportY + viewportSize - fontHeight;
        
        int eX = viewportX + viewportSize - EW;
        int eY = viewportY + centerV - fontHeight / 2;
        int wX = viewportX + WW;
        int wY = eY;

        this.parent.drawCenteredString(this.parent.mc.fontRenderer, "N", nX, nY, GuiColors.RGB_LIGHT_YELLOW);
        this.parent.drawCenteredString(this.parent.mc.fontRenderer, "S", sX, sY, GuiColors.RGB_LIGHT_YELLOW);
        this.parent.drawCenteredString(this.parent.mc.fontRenderer, "E", eX, eY, GuiColors.RGB_LIGHT_YELLOW);
        this.parent.drawCenteredString(this.parent.mc.fontRenderer, "W", wX, wY, GuiColors.RGB_LIGHT_YELLOW);
    }
    
    private void drawStructureIcons(int viewportX, int viewportY, int viewportSize, float partialTicks) {
        int chunkWidth = this.selectedPreviewSettings.zoom >> 4;
        int chunkLength = this.selectedPreviewSettings.zoom >> 4;
        
        int offsetChunkX = chunkWidth / 2;
        int offsetChunkZ = chunkLength / 2;
        
        List<ChunkPos> structurePositions = new ArrayList<>();
        ChunkPos hoveredPosition = null;
        
        for (int chunkX = -offsetChunkX; chunkX <= offsetChunkX; ++chunkX) {
            for (int chunkZ = -offsetChunkZ; chunkZ <= offsetChunkZ; ++chunkZ) {
                long chunkPos = ChunkPos.asLong(chunkX, chunkZ);
                
                if (this.structureMap.containsKey(chunkPos)) {
                    if (this.hoveredStructure && this.hoveredStructurePos == chunkPos) {
                        hoveredPosition = new ChunkPos(chunkX, chunkZ);
                    } else {
                        structurePositions.add(new ChunkPos(chunkX, chunkZ));
                    }
                    
                }
            }
        }
        
        if (hoveredPosition != null) {
            structurePositions.add(hoveredPosition);
        }
        
        for (int i = 0; i < structurePositions.size(); ++i) {
            ChunkPos position = structurePositions.get(i);
            int chunkX = position.x;
            int chunkZ = position.z;
            long chunkPos = ChunkPos.asLong(chunkX, chunkZ);
            
            GuiBoundsChecker bounds = this.structureBounds.get(chunkPos);
            StructureInfo info = this.structureMap.get(chunkPos);
            
            ResourceLocation structure = info.structure;
            float progress = info.iconProgress;
            float alpha = info.iconAlpha;
            
            float iconSize = STRUCTURE_ICON_SIZE;
            float iconOffset = iconSize / 2.0f;
            
            float progressTarget = this.hoveredStructurePos == chunkPos ? 2.0f : 1.0f;
            float alphaTarget = !this.previewSettings.useStructures ? 0.0f : 1.0f;
            
            progress = MathUtil.clampedLerp(progress, progressTarget, partialTicks);
            alpha = MathUtil.clampedLerp(alpha, alphaTarget, partialTicks);
            
            info.iconProgress = progress;
            info.iconAlpha = alpha;
            
            iconSize = iconSize * progress;
            iconOffset = iconOffset * progress;
            
            int x = chunkX << 4;
            int z = chunkZ << 4;
            
            float structX = x + this.selectedPreviewSettings.zoom / 2f;
            float structY = z + this.selectedPreviewSettings.zoom / 2f;
            
            structX /= this.selectedPreviewSettings.zoom;
            structY /= this.selectedPreviewSettings.zoom;
            
            structX *= viewportSize;
            structY *= viewportSize;
            
            structX += viewportX;
            structY += viewportY;
            
            float textureL = structX - iconOffset;
            float textureR = structX - iconOffset + iconSize;
            float textureT = structY - iconOffset;
            float textureB = structY - iconOffset + iconSize;
            
            bounds.updateBounds((int)textureL, (int)textureT, (int)iconSize, (int)iconSize);

            GlStateManager.color(1.0F, 1.0F, 1.0F, info.iconAlpha);
            this.parent.mc.getTextureManager().bindTexture(STRUCTURE_ICONS.get(structure));
            GlStateManager.enableBlend();
            
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder bufferBuilder = tessellator.getBuffer();
            bufferBuilder.begin(7, DefaultVertexFormats.POSITION_TEX);
            bufferBuilder.pos(textureL, textureB, 0.0).tex(0.0, 1.0).endVertex();
            bufferBuilder.pos(textureR, textureB, 0.0).tex(1.0, 1.0).endVertex();
            bufferBuilder.pos(textureR, textureT, 0.0).tex(1.0, 0.0).endVertex();
            bufferBuilder.pos(textureL, textureT, 0.0).tex(0.0, 0.0).endVertex();
            tessellator.draw();
            
            GlStateManager.disableBlend();
        }
    }
    
    private void drawProgressBox(int boxL, int boxR, int boxT, int boxB) {
        if (this.prevMapTexture != null && this.prevMapTexture.mapTexture != null) {
            drawRect(boxL, boxT, boxR, boxB, GuiColors.ARGB_TRANS_GREY_200_000);
        }
    }
    
    private void drawPreviousTerrainMap(int viewportX, int viewportY, int viewportSize, float partialTicks) {
        if (this.prevMapTexture != null && this.prevMapTexture.mapTexture != null) {
            this.prevMapTexture.drawMapTexture(viewportX, viewportY, viewportSize);
            this.drawCardinalDirections(viewportX, viewportY, viewportSize);
        }
    }

    private void drawScreenshotTooltip(int viewportX, int viewportY, int viewportSize, int mouseX, int mouseY) {
        if (this.buttonScreenshot.visible && this.buttonScreenshot.isMouseOver() && this.isFocused) {
            String text = I18n.format(PREFIX + "screenshot");
            int textWidth = this.fontRenderer.getStringWidth(text);
            
            int paddingX = TEXT_BOX_PADDING;
            int paddingY = TEXT_BOX_PADDING;
            
            int rectL = viewportX + viewportSize - textWidth - paddingX * 2;
            int rectT = viewportY;
            int rectR = rectL + textWidth + paddingX * 2;
            int rectB = rectT + this.fontRenderer.FONT_HEIGHT + paddingY * 2;
            
            int textX = rectL + paddingX;
            int textY = rectT + paddingY + 1;
            
            drawRect(rectL, rectT, rectR, rectB, GuiColors.ARGB_TRANS_GREY_200_000);
            this.fontRenderer.drawStringWithShadow(text, textX, textY, GuiColors.RGB_WHITE);
        }
    }
    
    private void drawMapTooltip(int viewportSize, int mouseX, int mouseY) {
        this.hoveredStructure = false;
        this.hoveredStructurePos = Long.MIN_VALUE;
        this.setTargetElevation(this.chunkSource.getSeaLevel());
        
        if (this.state == ProgressState.LOADED && this.mapBounds.inBounds(mouseX, mouseY) && this.isFocused) {
            int x = (int)(this.mapBounds.getRelativeX(mouseX) / (float)viewportSize * this.selectedPreviewSettings.zoom);
            int y = (int)(this.mapBounds.getRelativeY(mouseY) / (float)viewportSize * this.selectedPreviewSettings.zoom);

            x -= this.selectedPreviewSettings.zoom / 2f;
            y -= this.selectedPreviewSettings.zoom / 2f;
            
            int height = this.chunkSource.getHeight(x, y, HeightmapChunk.Type.SURFACE);
            Biome biome = this.sampleInjectedBiome(x, y);
            
            String coordinateText = String.format("%d, %d, %d", x, height, y);
            String biomeText = biome.getBiomeName();
            
            for (Entry<Long, GuiBoundsChecker> entry : this.structureBounds.entrySet()) {
                if (entry.getValue().inBounds(mouseX, mouseY)) {
                    this.hoveredStructure = true;
                    this.hoveredStructurePos = entry.getKey();
                }
            }
            
            int tpX = x;
            int tpZ = y;
            int tpHeight = height < this.chunkSource.getSeaLevel() ? this.chunkSource.getSeaLevel() : height + 1;
            this.tpCallback = () -> String.format("/tp %d %d %d", tpX, tpHeight, tpZ);
            
            if (this.copyState == CopyState.HOVERING) {
                List<String> tooltips = new ArrayList<>();
                tooltips.add(coordinateText);
                tooltips.add(biomeText);
                
                if (this.hoveredStructure && this.previewSettings.useStructures) {
                    String structure = this.structureMap.get(this.hoveredStructurePos).structure.getPath().toLowerCase();
                    structure = structure.substring(0, 1).toUpperCase() + structure.substring(1);
                    
                    tooltips.add(structure);
                }

                this.drawHoveringText(tooltips, mouseX, mouseY);
            }
            
            this.setTargetElevation(height);
        }
    }

    private void drawElevationBar(int viewportX, int viewportY, int viewportSize, int mouseX, int mouseY, float partialTicks) {
        int worldHeight = this.chunkSource.getWorldHeight();
        int worldFloor = this.chunkSource.getWorldFloor();
        int seaLevel = MathHelper.clamp(this.chunkSource.getSeaLevel(), worldFloor, worldHeight);
        int absWorldHeight = worldHeight - worldFloor;
        int absSeaLevel = seaLevel - worldFloor;
        float absElevation = this.elevation - worldFloor;
        
        int barW = this.fontRenderer.getStringWidth("00") - 1;
        int barL = viewportX - barW - GuiUtil.BUTTON_SPACE;
        int barR = barL + barW;
        int barT = viewportY + this.fontRenderer.FONT_HEIGHT;
        int barB = viewportY + viewportSize + 1 - (seaLevel > worldFloor ? this.fontRenderer.FONT_HEIGHT : 0);
        int barH = barB - barT;
        
        float seaLevelP = absSeaLevel / (float)absWorldHeight;
        int seaLevelL = barL;
        int seaLevelR = barR;
        int seaLevelT = barB - (int)(barH * seaLevelP) - 1;
        int seaLevelB = seaLevelT + 1;
        
        // Use 2.0f instead of 1.8f (actual height) for better rounding
        float steveH = (2.0f / (float)absWorldHeight) * barH;
        int steveR = barL - 3;
        int steveL = steveR - 5;
        float steveB = seaLevelB;
        float steveT = steveB - steveH;
        
        // Draw sea level bar
        GuiUtil.drawRect(seaLevelL + 1, seaLevelT + 1, seaLevelR + 1, seaLevelB + 1, GuiColors.ARGB_TRANS_GREY_200_064);
        GuiUtil.drawRect(seaLevelL, seaLevelT, seaLevelR, seaLevelB, GuiColors.ARGB_GREY_160);

        GuiUtil.drawRect(seaLevelL, seaLevelT, seaLevelL + 1, seaLevelB, GuiColors.ARGB_TRANS_WHITE_120);
        GuiUtil.drawRect(seaLevelR, seaLevelT, seaLevelR - 1, seaLevelB, GuiColors.ARGB_TRANS_GREY_050_000);
        
        // Draw Steve reference
        GuiUtil.drawRect(steveL + 1, steveT + 1, steveR + 1, steveB + 1, GuiColors.ARGB_TRANS_GREY_200_064);
        GuiUtil.drawRect(steveL, steveT, steveR, steveB, GuiColors.ARGB_STEVE);
        
        GuiUtil.drawRect(steveL, steveT, steveL + 1, steveB, GuiColors.ARGB_TRANS_WHITE_120);
        GuiUtil.drawRect(steveL, steveT, steveR, steveT + 1, GuiColors.ARGB_TRANS_WHITE_120);
        GuiUtil.drawRect(steveR, steveT, steveR - 1, steveB, GuiColors.ARGB_TRANS_GREY_050_000);
        GuiUtil.drawRect(steveL, steveB, steveR, steveB - 1, GuiColors.ARGB_TRANS_GREY_050_000);
        
        this.steveBounds.updateBounds(steveL, (int)steveT, steveR - steveL, (int)Math.ceil(steveH));
        
        if (this.isFocused && this.steveBounds.inBounds(mouseX, mouseY)) {
            // Hover highlight
            GuiUtil.drawRect(steveL, steveT, steveR, steveB, GuiColors.ARGB_TRANS_WHITE_160);
            
            String playerText = I18n.format(PREFIX + "playerHeight") + " (1.8m)";
            int textW = GuiUtil.getButtonWidth(80, 60, 80, this.width);
            
            List<String> playerTextList = this.fontRenderer.listFormattedStringToWidth(playerText, textW);
            int maxTextWidth = playerTextList.stream().mapToInt(s -> this.fontRenderer.getStringWidth(s)).max().orElse(0);
            
            int fontHeight = this.fontRenderer.FONT_HEIGHT;
            int textPadding = 2;
            int textSpacing = 2;
            
            int textX = steveL - maxTextWidth - textPadding - 2;
            int textY = (int)steveB - (fontHeight + textSpacing - 1) * playerTextList.size() - textPadding;
            
            int textBoxL = textX - textPadding - 1;
            int textBoxR = textX + maxTextWidth + textPadding;
            int textBoxT = textY - textPadding - 1;
            int textBoxB = textY + (fontHeight + textSpacing - 1) * playerTextList.size() + textPadding;
            
            GuiUtil.drawRect(textBoxL, textBoxT, textBoxR, textBoxB, GuiColors.ARGB_TRANS_GREY_200_000);
            for (String text : playerTextList) {
                this.fontRenderer.drawStringWithShadow(text, textX, textY, GuiColors.RGB_WHITE);
                textY += this.fontRenderer.FONT_HEIGHT + textSpacing;
            }
        }
        
        String elevationText = String.format("%d", (int)this.targetElevation);
        int elevationTextX = barR - this.fontRenderer.getStringWidth(elevationText) + 1;
        int elevationTextY = seaLevelT - this.fontRenderer.FONT_HEIGHT;
        
        if (this.state == ProgressState.LOADED) {
            this.elevation = MathUtil.clampedLerp(this.elevation, this.targetElevation, partialTicks * 0.5f);
            float elevationP;
            int elevationT;
            int elevationB;
            
            if (Math.abs(this.elevation - seaLevel) > 1.0f) {
                int barColor;
                
                if (this.elevation > seaLevel) {
                    elevationP = (absElevation - absSeaLevel) / (float)(absWorldHeight - absSeaLevel);
                    elevationT = seaLevelT + (int)((barT - seaLevelT) * elevationP);
                    elevationB = seaLevelT - 1;
                    elevationTextY = elevationT - this.fontRenderer.FONT_HEIGHT;
                    barColor = GuiColors.ARGB_GRASS;
                    
                } else {
                    elevationP = Math.abs((absElevation - absSeaLevel) / (float)absSeaLevel);
                    elevationT = seaLevelB + 1;
                    elevationB = seaLevelB + (int)((barB - seaLevelB) * elevationP);
                    elevationTextY = elevationB + 2;
                    barColor = GuiColors.ARGB_WATER_LIGHT;
                    
                }
                
                GuiUtil.drawRect(barL + 1, elevationT + 1, barR + 1, elevationB + 1, GuiColors.ARGB_TRANS_GREY_200_064);
                GuiUtil.drawRect(barL, elevationT, barR, elevationB, barColor);
                
                GuiUtil.drawRect(barL, elevationT, barL + 1, elevationB, GuiColors.ARGB_TRANS_WHITE_120);
                GuiUtil.drawRect(barL, elevationT, barR, elevationT + 1, GuiColors.ARGB_TRANS_WHITE_120);
                GuiUtil.drawRect(barR, elevationT, barR - 1, elevationB, GuiColors.ARGB_TRANS_GREY_050_000);
                GuiUtil.drawRect(barL, elevationB, barR, elevationB - 1, GuiColors.ARGB_TRANS_GREY_050_000);
            }
        }

        this.drawString(this.fontRenderer, elevationText, elevationTextX, elevationTextY, GuiColors.RGB_WHITE);
    }

    private void drawGenerationTime(int viewportX, int viewportY, int viewportSize, float partialTicks) {
        long elapsed = System.currentTimeMillis() - this.generationDisplayTime;
        
        if (elapsed > GENERATION_DISPLAY_TIME || !ModernBetaConfig.debugOptions.displayPreviewGenerationInfo) {
            return;
        }
    
        int chunkWidth = this.selectedPreviewSettings.zoom >> 4;
        float generationTimePerChunk = this.generationTime / (chunkWidth * chunkWidth);
        generationTimePerChunk *= 1000f;
        
        String text0 = String.format("%s %.3fs", I18n.format(PREFIX + "generationTime.info0"), this.generationTime);
        String text1 = String.format("%.3fms/%s", generationTimePerChunk, I18n.format(PREFIX + "generationTime.info1"));
        
        int text0Width = this.fontRenderer.getStringWidth(text0);
        int text1Width = this.fontRenderer.getStringWidth(text1);
        
        int textWidth = Math.max(text0Width, text1Width);
        
        int paddingX = TEXT_BOX_PADDING;
        int paddingY = TEXT_BOX_PADDING;
        
        int rectL = viewportX;
        int rectT = viewportY + viewportSize - this.fontRenderer.FONT_HEIGHT * 2 - paddingY * 2 - 3;
        int rectR = rectL + textWidth + paddingX * 2;
        int rectB = rectT + this.fontRenderer.FONT_HEIGHT * 2 + paddingY * 2 + 3;
        
        int textX = rectL + paddingX;
        int textY0 = rectT + paddingY + 1;
        int textY1 = textY0 + this.fontRenderer.FONT_HEIGHT + 3;
    
        drawRect(rectL, rectT, rectR, rectB, GuiColors.ARGB_TRANS_GREY_200_000);
        this.drawString(this.fontRenderer, text0, textX, textY0, GuiColors.RGB_WHITE);
        this.drawString(this.fontRenderer, text1, textX, textY1, GuiColors.RGB_WHITE);
    }

    private void unloadMapTexture(MapTexture mapTexture) {
        if (mapTexture != null) {
            mapTexture.unloadAll();
        }
    }
    
    private void exit() {
        this.executor.shutdown();
        this.unloadMapTexture(this.mapTexture);
        this.unloadMapTexture(this.prevMapTexture);
        this.parent.setPreviewSettings(this.previewSettings);
        this.mc.displayGuiScreen(this.parent);
    }
    
    private void updateButtonValidity() {
        boolean notCanceled = this.state != ProgressState.CANCELING && this.state != ProgressState.CANCELED;
        boolean previewIdle = this.state != ProgressState.STARTED && notCanceled;

        this.sliderZoom.enabled = previewIdle && this.isFocused;
        this.buttonBiomeBlend.enabled = previewIdle && this.isFocused;
        this.buttonStructures.enabled = previewIdle && this.isFocused;
        this.buttonGenerate.enabled = previewIdle && (!this.previewSettings.equals(this.selectedPreviewSettings) || this.worldSeed.isEmpty()) && this.isFocused;
        this.buttonCancel.enabled = notCanceled && this.isFocused;
        this.buttonScreenshot.enabled = !this.savingScreenshot && this.state == ProgressState.LOADED && this.isFocused;
        this.buttonLocateBiome.enabled = previewIdle && (!this.worldSeed.isEmpty() || this.seed != 0L) && this.isFocused;
    }
    
    private void initSources(long seed, ModernBetaGeneratorSettings settings) {
        this.biomeSource = ModernBetaRegistries.BIOME_SOURCE.get(settings.biomeSource).apply(seed, settings);
        this.chunkSource = ModernBetaRegistries.CHUNK_SOURCE.get(settings.chunkSource).apply(seed, settings, this.biomeSource);
        this.surfaceBuilder = ModernBetaRegistries.SURFACE_BUILDER.get(settings.surfaceBuilder).apply(this.chunkSource, settings);
        this.injectionRules = this.chunkSource.createBiomeInjectionRules(this.biomeSource).build();
        
        this.structureSims = new Object2ObjectLinkedOpenHashMap<>();
        if (this.settings.useVillages)
            this.structureSims.put(ModernBetaStructures.VILLAGE, new StructureSimVillage(seed));
        if (this.settings.useStrongholds)
            this.structureSims.put(ModernBetaStructures.STRONGHOLD, new StructureSimStronghold(this.chunkSource));
        if (this.settings.useMineShafts)
            this.structureSims.put(ModernBetaStructures.MINESHAFT, ModCompat.isCompatLoaded(CompatBetterMineshafts.MOD_ID) ? new StructureSimBetterMineshafts(seed) : new StructureSimMineshaft(seed));
        if (this.settings.useMonuments)
            this.structureSims.put(ModernBetaStructures.MONUMENT, new StructureSimMonument(seed));
        if (this.settings.useMansions)
            this.structureSims.put(ModernBetaStructures.MANSION, new StructureSimMansion(seed));
        if (this.settings.useTemples)
            this.structureSims.put(ModernBetaStructures.TEMPLE, new StructureSimScatteredFeature(seed));
    }
    
    private String getFormattedSeed() {
        return this.worldSeed.isEmpty() ? this.state == ProgressState.NOT_STARTED ? "" : new Long(this.seed).toString() : this.worldSeed; 
    }
    
    private int getSeedFieldX() {
        String seedPrefix = this.worldSeed.isEmpty() ? "Random " : "";
        String seedLabel = String.format("%s%s: ", seedPrefix, I18n.format(PREFIX + "seed"));
        String seedField = this.getFormattedSeed();
        String useSeedLabel = this.getFormattedUseSeedLabel();
        
        int seedTextLen = this.fontRenderer.getStringWidth(seedLabel + seedField + useSeedLabel);
        int seedFieldLen = this.getSeedFieldWidth();
        int useSeedLabelLen = this.getUseSeedLabelWidth();
        
        return this.width / 2 + seedTextLen / 2 - seedFieldLen - useSeedLabelLen;
    }
    
    private int getSeedFieldY() {
        int viewportSize = this.getViewportSize();
        int fieldY = this.height / 2 + viewportSize / 2;
        fieldY -= MAP_Y_OFFSET / 2;
        
        return fieldY;
    }
    
    private int getSeedFieldWidth() {
        return this.fontRenderer.getStringWidth(this.getFormattedSeed());
    }
    
    private String getFormattedUseSeedLabel() {
        return !this.worldSeed.isEmpty() || this.state == ProgressState.NOT_STARTED ? "" : String.format("[%s]", I18n.format(PREFIX + "useSeed"));
    }
    
    private int getUseSeedLabelX() {
        return this.getSeedFieldX() + this.getSeedFieldWidth() + this.fontRenderer.getStringWidth(" ");
    }
    
    private int getUseSeedLabelY() {
        return this.getSeedFieldY();
    }
    
    private int getUseSeedLabelWidth() {
        return this.fontRenderer.getStringWidth(this.getFormattedUseSeedLabel());
    }
    
    private void sampleStructures() {
        this.structureMap.clear();
        this.structureBounds.clear();
        
        int centerChunkX = 0;
        int centerChunkZ = 0;
        
        int chunkWidth = this.selectedPreviewSettings.zoom >> 4;
        int chunkLength = this.selectedPreviewSettings.zoom >> 4;
        
        int offsetChunkX = chunkWidth / 2;
        int offsetChunkZ = chunkLength / 2;
        
        for (int localChunkX = 0; localChunkX < chunkWidth; ++localChunkX) {
            int chunkX = localChunkX - offsetChunkX + centerChunkX;
            
            for (int localChunkZ = 0; localChunkZ < chunkLength; ++localChunkZ) {
                int chunkZ = localChunkZ - offsetChunkZ + centerChunkZ;
                
                for (Entry<ResourceLocation, StructureSim> entry : this.structureSims.entrySet()) {
                    // Match behavior for stronghold gen as in ModernBetaBiomeProvider
                    BiFunction<Integer, Integer, Biome> biomeFunc = entry.getKey().equals(ModernBetaStructures.STRONGHOLD) ?
                        this.biomeSource::getBiome :
                        this::sampleInjectedBiome;
                    
                    entry.getValue().generatePositions(chunkX, chunkZ, biomeFunc);
                    this.sampleStructure(chunkX, chunkZ, entry);
                }
            }
        }
    }
    
    private void setTargetElevation(int height) {
        this.targetElevation = MathHelper.clamp(height, this.chunkSource.getWorldFloor(), this.chunkSource.getWorldHeight());
    }
    
    private void sampleStructure(int chunkX, int chunkZ, Entry<ResourceLocation, StructureSim> entry) {
        int range = entry.getValue().getRange();
        
        for (int structureChunkX = chunkX - range; structureChunkX <= chunkX + range; structureChunkX++) {
            for (int structureChunkZ = chunkZ - range; structureChunkZ <= chunkZ + range; structureChunkZ++) {
                if (entry.getValue().canGenerate(structureChunkX, structureChunkZ)) {
                    if (this.chunkSource.skipChunk(structureChunkX, structureChunkZ)) {
                        continue;
                    }
                    
                    this.structureMap.put(ChunkPos.asLong(structureChunkX, structureChunkZ), new StructureInfo(entry.getKey()));
                    this.structureBounds.put(ChunkPos.asLong(structureChunkX, structureChunkZ), new GuiBoundsChecker());
                    
                    return;
                }
            }
        }
    }
    
    private Biome sampleInjectedBiome(int x, int z) { 
        Biome biome = this.biomeSource.getBiome(x, z);
        BiomeInjectionContext context = DrawUtil.createInjectionContext(this.chunkSource, this.surfaceBuilder, x, z, biome);
        
        Biome injectedBiome = this.injectionRules.test(context, x, z, BiomeInjectionStep.PRE_SURFACE);
        biome = injectedBiome != null ? injectedBiome : biome;
        context.setBiome(biome);
        
        injectedBiome = this.injectionRules.test(context, x, z, BiomeInjectionStep.CUSTOM);
        biome = injectedBiome != null ? injectedBiome : biome;
        context.setBiome(biome);
        
        injectedBiome = this.injectionRules.test(context, x, z, BiomeInjectionStep.POST_SURFACE);
        biome = injectedBiome != null ? injectedBiome : biome;
        
        return biome;
    }
    
    private static long parseSeed(String seedString) {
        long seed = 0L;
        
        if (!seedString.isEmpty()) {
            try {
                seed = Longs.tryParse(seedString);
            } catch (Exception e) {
                seed = seedString.hashCode();
            }
        }
        
        return seed;
    }

    @SideOnly(Side.CLIENT)
    public static class EmptyListPreset extends GuiSlot {
        private static final int LIST_PADDING_TOP = 32;
        private static final int LIST_PADDING_BOTTOM = 54;
        
        public EmptyListPreset(GuiScreen parent, int paddingTop, int paddingBottom) {
            super(parent.mc, parent.width, parent.height, paddingTop, parent.height - paddingBottom, 1);
        }
        
        public EmptyListPreset(GuiScreen parent) {
            this(parent, LIST_PADDING_TOP, LIST_PADDING_BOTTOM);
        }

        @Override
        protected int getSize() {
            return 1;
        }

        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY) { }

        @Override
        protected boolean isSelected(int slotIndex) {
            return false;
        }

        @Override
        protected void drawBackground() { }

        @Override
        protected void drawSlot(int slotIndex, int xPos, int yPos, int heightIn, int mouseXIn, int mouseYIn, float partialTicks) { }
        
    }
    
    @SideOnly(Side.CLIENT)
    public static class MapTexture {
        private final GuiScreen parent;
        private final ResourceLocation mapIdentifier;
        private BufferedImage mapImage;
        private DynamicTexture mapTexture;
        private float mapAlpha;
        
        public MapTexture(GuiScreen parent, ResourceLocation mapIdentifier) {
            this(parent, mapIdentifier, null, null, 0.0f);
        }
        
        public MapTexture(GuiScreen parent, ResourceLocation mapIdentifier, BufferedImage mapImage, DynamicTexture mapTexture, float mapAlpha) {
            this.parent = parent;
            this.mapIdentifier = mapIdentifier;
            this.mapImage = mapImage;
            this.mapTexture = mapTexture;
            this.mapAlpha = mapAlpha;
        }
        
        public ResourceLocation getMapIdentifier() {
            return this.mapIdentifier;
        }
        
        public BufferedImage getMapImage() {
            return this.mapImage;
        }
        
        public DynamicTexture getMapTexture() {
            return this.mapTexture;
        }
        
        public float getMapAlpha() {
            return this.mapAlpha;
        }
        
        public void loadMapImage(BufferedImage mapImage) {
            this.mapImage = mapImage;
        }
        
        public void loadMapTexture() {
            int mapWidth = this.mapImage.getWidth();
            int mapHeight = this.mapImage.getHeight();
            
            this.mapTexture = new DynamicTexture(mapWidth, mapHeight);
            this.parent.mc.getTextureManager().loadTexture(this.mapIdentifier, this.mapTexture);

            this.mapImage.getRGB(0, 0, mapWidth, mapHeight, this.mapTexture.getTextureData(), 0, mapWidth);
            this.mapTexture.updateDynamicTexture();
        }
        
        public void unloadMapImage() {
            this.mapImage = null;
        }
        
        public void unloadMapTexture() {
            this.parent.mc.getTextureManager().deleteTexture(this.mapIdentifier);
            this.mapTexture = null;
        }
        
        public void unloadAll() {
            this.unloadMapImage();
            this.unloadMapTexture();
        }
        
        public void drawMapTexture(int viewportX, int viewportY, int viewportSize) {
            this.drawMapTexture(viewportX, viewportY, viewportSize, viewportSize);
        }
        
        public void drawMapTexture(int viewportX, int viewportY, int viewportSizeX, int viewportSizeY) {
            if (this.mapTexture != null) {
                GlStateManager.color(1.0F, 1.0F, 1.0F, this.mapAlpha);
                this.parent.mc.getTextureManager().bindTexture(this.mapIdentifier);
                GlStateManager.enableBlend();
                Gui.drawModalRectWithCustomSizedTexture(
                    viewportX,
                    viewportY,
                    0.0f,
                    0.0f,
                    viewportSizeX,
                    viewportSizeY,
                    viewportSizeX,
                    viewportSizeY
                );
                GlStateManager.disableBlend();
            }
        }
        
        public void lerpAlpha(float partialTicks, float scale, float target) {
            this.mapAlpha = MathUtil.lerp(partialTicks * scale, this.mapAlpha, target);
        }
    }
    
    @SideOnly(Side.CLIENT)
    private static class StructureInfo {
        private final ResourceLocation structure;
        private float iconProgress;
        private float iconAlpha;
        
        public StructureInfo(ResourceLocation structure) {
            this.structure = structure;
            this.iconProgress = 1.0f;
            this.iconAlpha = 0.0f;
        }
    }
    
    @SideOnly(Side.CLIENT)
    static class PreviewSettings {
        private int zoom;
        private boolean useBiomeBlend;
        private boolean useStructures;
        
        public PreviewSettings() {
            this(512, true, false);
        }
        
        public PreviewSettings(PreviewSettings previewSettings) {
            this(previewSettings.zoom, previewSettings.useBiomeBlend, previewSettings.useStructures);
        }
        
        public PreviewSettings(int zoom, boolean useBiomeBlend, boolean useStructures) {
            this.zoom = zoom;
            this.useBiomeBlend = useBiomeBlend;
            this.useStructures = useStructures;
        }
        
        @Override
        public boolean equals(Object o) {
            if (o == this) {
                return true;
            }
            
            if (!(o instanceof PreviewSettings)) {
                return false;
            }
            
            PreviewSettings other = (PreviewSettings)o;
            
            // Do not include useStructures for comparison
            return this.zoom == other.zoom && this.useBiomeBlend == other.useBiomeBlend;
        }
    }
}
