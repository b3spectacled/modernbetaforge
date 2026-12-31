package mod.bespectacled.modernbetaforge.client.gui.screen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.lwjgl.input.Keyboard;

import mod.bespectacled.modernbetaforge.ModernBeta;
import mod.bespectacled.modernbetaforge.api.client.gui.GuiCustomizePreset;
import mod.bespectacled.modernbetaforge.api.registry.ModernBetaClientRegistries;
import mod.bespectacled.modernbetaforge.client.gui.GuiColors;
import mod.bespectacled.modernbetaforge.client.gui.GuiCustomizePresetsDataHandler;
import mod.bespectacled.modernbetaforge.client.gui.GuiCustomizePresetsDataHandler.PresetData;
import mod.bespectacled.modernbetaforge.client.gui.GuiUtil;
import mod.bespectacled.modernbetaforge.client.gui.element.GuiBoundsChecker;
import mod.bespectacled.modernbetaforge.client.gui.element.GuiButtonIcon;
import mod.bespectacled.modernbetaforge.client.gui.modal.GuiModalPreset;
import mod.bespectacled.modernbetaforge.client.gui.modal.GuiModalPreset.IconTexture;
import mod.bespectacled.modernbetaforge.client.gui.modal.GuiModalPreset.State;
import mod.bespectacled.modernbetaforge.client.gui.modal.GuiModalPresetConfirm;
import mod.bespectacled.modernbetaforge.config.ModernBetaConfig;
import mod.bespectacled.modernbetaforge.util.ExecutorWrapper;
import mod.bespectacled.modernbetaforge.util.SoundUtil;
import mod.bespectacled.modernbetaforge.world.setting.ModernBetaGeneratorSettings;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiScreenCustomizePresets extends GuiScreen {
    public enum FilterType {
        ALL, BUILTIN, ADDON, CUSTOM
    }
    
    private static final ResourceLocation UNKNOWN_PACK = new ResourceLocation("textures/misc/unknown_pack.png");
    private static final String PREFIX = "createWorld.customize.presets.modernbetaforge.";
    private static final String PREFIX_FILTER = "createWorld.customize.presets.modernbetaforge.filter";
    
    private static final int SLOT_HEIGHT = 32;
    private static final int SLOT_PADDING = 6;
    private static final int MAX_PRESET_LINE_LEN = 188;
    private static final int BUTTON_LARGE_WIDTH = 164;
    private static final int TEXTBOX_PADDING = 100;
    private static final int LARGE_PREVIEW_WIDTH = 128;
    
    private static final int GUI_ID_FILTER = 0;
    private static final int GUI_ID_SELECT = 1;
    private static final int GUI_ID_CANCEL = 2;
    private static final int GUI_ID_SAVE = 3;
    private static final int GUI_ID_EDIT = 4;
    private static final int GUI_ID_DELETE = 5;
    private static final int GUI_ID_EXPORT = 6;
    private static final int GUI_ID_COPY = 7;
    private static final int GUI_ID_PASTE = 8;
    
    private static final long BUTTON_WAIT_TIME = 150L;
    private static final long ICON_WAIT_TIME = 500L;
    
    private final GuiScreenCustomizeWorld parent;
    private final FilterType filterType;
    private final GuiCustomizePresetsDataHandler dataHandler;
    private final List<Info> presets;
    private final int initialPreset;
    private final ExecutorWrapper executor;
    
    protected String title;
    
    private ListPreset list;
    private GuiTextField fieldExport;
    private GuiButton buttonSave;
    private GuiButton buttonEdit;
    private GuiButton buttonDelete;
    private GuiButton buttonFilter;
    private GuiButton buttonSelect;
    private GuiButton buttonCancel;
    private GuiButtonIcon buttonCopy;
    private GuiButtonIcon buttonPaste;
    private String shareText;
    private int hoveredElement;
    private int amountScrolled;
    private boolean hoveredIcon;
    private boolean isFocused;
    private long copiedTime;
    private long pastedTime;
    private long hoveredIconTime;
    
    public GuiScreenCustomizePresets(GuiScreenCustomizeWorld parent) {
        this(parent, ModernBetaConfig.guiOptions.defaultPresetFilter, -1, 0);
    }
    
    public GuiScreenCustomizePresets(GuiScreenCustomizeWorld parent, FilterType filterType, int initialPreset, int amountScrolled) {
        this.title = I18n.format(PREFIX + "title");
        this.parent = parent;
        this.filterType = filterType;
        this.dataHandler = new GuiCustomizePresetsDataHandler();
        this.presets = this.loadPresets(filterType, this.dataHandler);
        this.initialPreset = initialPreset;
        this.executor = new ExecutorWrapper(1, "clipboard");
        
        this.hoveredElement = -1;
        this.amountScrolled = amountScrolled;
        this.isFocused = true;
    }
    
    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        
        int wideButtonWidth = GuiUtil.getButtonWidth(BUTTON_LARGE_WIDTH, BUTTON_LARGE_WIDTH - 10, BUTTON_LARGE_WIDTH + 80, this.width);
        int buttonWidth = wideButtonWidth / 2 - GuiUtil.BUTTON_SPACE / 2;
        
        int centerX = this.width / 2;
        int fieldExportPadding = TEXTBOX_PADDING + GuiButtonIcon.ICON_SIZE * 2 + GuiUtil.BUTTON_SPACE;
        int fieldExportX = fieldExportPadding / 2 - GuiButtonIcon.ICON_SIZE - GuiUtil.BUTTON_SPACE / 2;
        int fieldExportY = 40;
        int fieldExportW = this.width - fieldExportPadding;
        int fieldExportH = 20;
        
        int buttonSelectX = centerX + GuiUtil.BUTTON_SPACE / 2;
        int buttonFilterX = buttonSelectX;
        int buttonCancelX = buttonSelectX + wideButtonWidth - buttonWidth;
        int buttonSaveX = centerX - wideButtonWidth - GuiUtil.BUTTON_SPACE / 2;
        int buttonEditX = centerX - wideButtonWidth - GuiUtil.BUTTON_SPACE / 2;
        int buttonDeleteX = centerX - buttonWidth - GuiUtil.BUTTON_SPACE / 2;
        
        int buttonR0Y = this.height - 27;
        int buttonR1Y = this.height - 50;
        
        this.buttonList.clear();
        this.buttonSelect = this.addButton(new GuiButton(GUI_ID_SELECT, buttonSelectX, buttonR1Y, wideButtonWidth, 20, I18n.format(PREFIX + "select")));
        this.buttonFilter = this.addButton(new GuiButton(GUI_ID_FILTER, buttonFilterX, buttonR0Y, buttonWidth, 20, this.getFilterText()));
        this.buttonCancel = this.addButton(new GuiButton(GUI_ID_CANCEL, buttonCancelX, buttonR0Y, buttonWidth, 20, I18n.format("gui.cancel")));
        this.buttonSave = this.addButton(new GuiButton(GUI_ID_SAVE, buttonSaveX, buttonR1Y, wideButtonWidth, 20, I18n.format(PREFIX + "save")));
        this.buttonEdit = this.addButton(new GuiButton(GUI_ID_EDIT, buttonEditX, buttonR0Y, buttonWidth, 20, I18n.format(PREFIX + "edit")));
        this.buttonDelete = this.addButton(new GuiButton(GUI_ID_DELETE, buttonDeleteX, buttonR0Y, buttonWidth, 20, I18n.format(PREFIX + "delete")));
        
        this.shareText = I18n.format(PREFIX + "share");
        this.list = this.list != null ? new ListPreset(this, this.list.selected) : new ListPreset(this, this.initialPreset);
        this.list.scrollBy(this.amountScrolled);

        this.fieldExport = this.createInitialField(fieldExportX, fieldExportY, fieldExportW, fieldExportH);
        
        int buttonCopyX = this.fieldExport.x + this.fieldExport.width + GuiUtil.BUTTON_SPACE;
        int buttonCopyY = fieldExportY;
        int buttonPasteX = buttonCopyX + 20 + GuiUtil.BUTTON_SPACE / 2;
        int buttonPasteY = buttonCopyY;
        
        this.buttonCopy = this.addButton(new GuiButtonIcon(GUI_ID_COPY, buttonCopyX, buttonCopyY, "\u29C9"));
        this.buttonPaste = this.addButton(new GuiButtonIcon(GUI_ID_PASTE, buttonPasteX, buttonPasteY, "\u29C8"));
        
        this.updateButtonValidity();
    }
    
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        
        this.list.handleMouseInput();
        this.amountScrolled = this.list.getAmountScrolled();
    }
    
    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        this.executor.shutdown();
    }
    
    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Info hoveredInfo = this.hoveredElement >= 0 ? this.presets.get(this.hoveredElement) : null;
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        
        this.drawDefaultBackground();
        this.list.drawScreen(mouseX, mouseY, partialTicks);
        super.drawScreen(mouseX, mouseY, partialTicks);
        
        this.drawCenteredString(this.fontRenderer, this.title, centerX, 12, GuiColors.RGB_WHITE);
        this.drawString(this.fontRenderer, this.shareText, TEXTBOX_PADDING / 2, 30, GuiColors.RGB_GREY_160);
        this.fieldExport.drawTextBox();
        
        if (this.buttonCopy.isMouseOver()) {
            this.drawHoveringText(I18n.format(PREFIX + "copy"), mouseX, mouseY);
        }
        
        if (this.buttonPaste.isMouseOver()) {
            this.drawHoveringText(I18n.format(PREFIX + "paste"), mouseX, mouseY);
        }
        
        if (hoveredInfo != null && (hoveredInfo.hasLongDesc(this.fontRenderer) || hoveredInfo.hasLongName(fontRenderer))) {
            List<String> tooltips = new ArrayList<>();
            tooltips.addAll(this.fontRenderer.listFormattedStringToWidth(hoveredInfo.name, MAX_PRESET_LINE_LEN));
            
            List<String> desc = this.fontRenderer.listFormattedStringToWidth(hoveredInfo.desc, MAX_PRESET_LINE_LEN);
            for (int i = 0; i < desc.size(); ++i) {
                desc.set(i, TextFormatting.GRAY + desc.get(i));
            }
            tooltips.addAll(desc);
            
            this.drawHoveringText(tooltips, mouseX, mouseY);
        }
        
        if (hoveredInfo != null) {
            boolean prevHoveredIcon = this.hoveredIcon;
            this.hoveredIcon = hoveredInfo.iconBounds.inBounds(mouseX, mouseY);
            
            if (prevHoveredIcon != this.hoveredIcon) {
                this.hoveredIconTime = System.currentTimeMillis();
            }
            
            if (this.hoveredIcon && System.currentTimeMillis() - this.hoveredIconTime > ICON_WAIT_TIME && ModernBetaConfig.guiOptions.displayPresetPreview) {
                IconTexture icon = hoveredInfo.icon;
                String namespaceKey = hoveredInfo.registryKey != null ? "createWorld.customize.custom." + hoveredInfo.registryKey.getNamespace() : "";
                
                String name = hoveredInfo.name;
                String addedBy = I18n.format(PREFIX + "addedBy") + ":";
                String namespace = hoveredInfo.registryKey != null ?
                    I18n.hasKey(namespaceKey) ? I18n.format(namespaceKey) : hoveredInfo.registryKey.getNamespace() :
                    I18n.format(PREFIX_FILTER + ".custom");
                
                int nameWidth = this.fontRenderer.getStringWidth(name);
                int addedByWidth = this.fontRenderer.getStringWidth(addedBy);
                int namespaceWidth = this.fontRenderer.getStringWidth(namespace);
                
                int iconX = centerX - LARGE_PREVIEW_WIDTH / 2;
                int iconY = centerY - LARGE_PREVIEW_WIDTH / 2;
                
                int textX = centerX;
                int textY0 = iconY + LARGE_PREVIEW_WIDTH + GuiUtil.BUTTON_SPACE + 1;
                int textY1 = textY0 + this.fontRenderer.FONT_HEIGHT + 2;
                int textNameY = iconY - this.fontRenderer.FONT_HEIGHT - GuiUtil.BUTTON_SPACE;
                
                int boxP = 10;
                int boxW = Math.max(LARGE_PREVIEW_WIDTH + 2, Math.max(nameWidth, Math.max(addedByWidth,namespaceWidth))) + boxP + 2;
                int boxH = (textY1 + this.fontRenderer.FONT_HEIGHT) - textNameY + boxP;
                
                int boxL = centerX - boxW / 2;
                int boxR = centerX + boxW / 2;
                int boxT = textNameY - boxP / 2;
                int boxB = boxT + boxH - 2;

                Gui.drawRect(0, 0, this.width, this.height, Integer.MIN_VALUE);
                Gui.drawRect(boxL, boxT, boxR, boxB, GuiColors.ARGB_TRANS_GREY_200_000);
                
                this.drawHorizontalLine(boxL - 1, boxR, boxT - 1, GuiColors.ARGB_GREY_160);
                this.drawHorizontalLine(boxL - 1, boxR, boxB, GuiColors.ARGB_GREY_096);
                this.drawVerticalLine(boxL - 1, boxT - 1, boxB, GuiColors.ARGB_GREY_160);
                this.drawVerticalLine(boxR, boxT - 1, boxB, GuiColors.ARGB_GREY_096);
                
                this.drawCenteredString(this.fontRenderer, name, textX, textNameY, GuiColors.RGB_LIGHT_YELLOW);
                this.list.blitIcon(iconX, iconY, LARGE_PREVIEW_WIDTH, LARGE_PREVIEW_WIDTH, icon);
                this.drawCenteredString(this.fontRenderer, addedBy, textX, textY0, GuiColors.RGB_WHITE);
                this.drawCenteredString(this.fontRenderer, TextFormatting.AQUA + namespace, textX, textY1, GuiColors.RGB_WHITE);
            }
        }
    }
    
    @Override
    public void updateScreen() {
        super.updateScreen();
        this.fieldExport.updateCursorCounter();
        
        if (!this.buttonCopy.enabled && this.getButtonValidity(this.copiedTime)) {
            this.buttonCopy.enabled = this.isFocused;
        }
        
        if (!this.buttonPaste.enabled && this.getButtonValidity(this.pastedTime)) {
            this.buttonPaste.enabled = this.isFocused;
        }
    }

    public String getSelectedPresetName() {
        return this.getSelectedPreset().name;
    }
    
    public String getSelectedPresetDesc() {
        return this.getSelectedPreset().desc;
    }
    
    public String getSelectedPresetSettings() {
        return this.getSelectedPreset().settings.toString();
    }
    
    public int getSelectedPresetIcon() {
        return this.dataHandler.getPreset(this.getSelectedPreset().name).icon;
    }

    public String getInitialSettings() {
        return this.fieldExport != null ?
            this.fieldExport.getText() :
            this.list != null && this.list.selected > -1 ?
                this.presets.get(this.list.selected).settings.toString() :
                this.parent.getSettingsString();
    }
    
    @Override
    protected void mouseClicked(int mouseX, int mouseY, int clicked) throws IOException {
        super.mouseClicked(mouseX, mouseY, clicked);
        
        this.fieldExport.mouseClicked(mouseX, mouseY, clicked);
        this.updateButtonValidity();
    }

    @Override
    protected void keyTyped(char character, int keyCode) throws IOException {
        super.keyTyped(character, keyCode);
        this.fieldExport.textboxKeyTyped(character, keyCode);
        
        this.updateButtonValidity();
    }

    @Override
    protected void actionPerformed(GuiButton guiButton) throws IOException {
        Info selectedPreset = this.presets.size() > 0 ? this.presets.get(this.list.selected > -1 ? this.list.selected : 0) : new Info();
        
        switch (guiButton.id) {
            case GUI_ID_FILTER:
                FilterType[] values = FilterType.values();
                int increment = GuiScreen.isShiftKeyDown() ? -1 : 1;
                int index = this.filterType.ordinal() + increment;
                if (index < 0) index = values.length - 1;
                FilterType filterType = values[index % values.length];
                
                this.mc.displayGuiScreen(new GuiScreenCustomizePresets(this.parent, filterType, -1, 0));
                break;
            case GUI_ID_SELECT:
                this.parent.loadValues(this.fieldExport.getText());
                this.parent.isSettingsModified();
                this.mc.displayGuiScreen(this.parent);
                break;
            case GUI_ID_CANCEL:
                this.mc.displayGuiScreen(this.parent);
                break;
            case GUI_ID_SAVE:
                Consumer<GuiModalPreset> onConfirmSave = modal -> {
                    if (this.dataHandler.containsPreset(modal.getNameText())) {
                        Consumer<GuiModalPresetConfirm> onConfirmOverwrite = modalOverwrite -> {
                            int ndx = this.dataHandler.replacePreset(modal.getIcon(), modal.getNameText(), modal.getNameText(), modal.getDescText(), modal.getSettingsText());
                            this.dataHandler.writePresets();
                            this.mc.displayGuiScreen(new GuiScreenCustomizePresets(this.parent, this.filterType, this.presets.size() - this.dataHandler.getPresets().size() + ndx, this.amountScrolled));
                        };
                        List<String> textList = Arrays.asList(I18n.format(PREFIX + "overwrite.confirm"), modal.getNameText());
                        List<Integer> textColors = Arrays.asList(GuiColors.RGB_LIGHT_RED, GuiColors.RGB_WHITE);
                        
                        this.mc.displayGuiScreen(new GuiModalPresetConfirm(this, I18n.format(PREFIX + "overwrite.title"), onConfirmOverwrite, modalOverwrite -> this.isFocused = true, textList, textColors));
                    } else {
                        this.dataHandler.addPreset(modal.getIcon(), modal.getNameText(), modal.getDescText(), modal.getSettingsText());
                        this.dataHandler.writePresets();
                        this.mc.displayGuiScreen(new GuiScreenCustomizePresets(this.parent, this.filterType, this.presets.size(), this.amountScrolled));
                    }
                };
                
                this.isFocused = false;
                this.mc.displayGuiScreen(new GuiModalPreset(this, onConfirmSave, modal -> this.isFocused = true, State.SAVE));
                break;
            case GUI_ID_EDIT:
                Consumer<GuiModalPreset> onConfirmEdit = modal -> {
                    this.dataHandler.replacePreset(modal.getIcon(), selectedPreset.name, modal.getNameText(), modal.getDescText(), modal.getSettingsText());
                    this.dataHandler.writePresets();
                    this.mc.displayGuiScreen(new GuiScreenCustomizePresets(this.parent, this.filterType, this.list.selected, this.amountScrolled));
                };
                
                this.isFocused = false;
                this.mc.displayGuiScreen(new GuiModalPreset(this, onConfirmEdit, modal -> this.isFocused = true, State.EDIT));
                break;
            case GUI_ID_DELETE:
                Consumer<GuiModalPresetConfirm> onConfirmDelete = modal -> {
                    this.dataHandler.removePreset(selectedPreset.name);
                    this.dataHandler.writePresets();
                    this.mc.displayGuiScreen(new GuiScreenCustomizePresets(this.parent, this.filterType, this.list.selected - 1, this.amountScrolled));
                };
                List<String> textList = Arrays.asList(I18n.format(PREFIX + "delete.confirm"), selectedPreset.name);
                List<Integer> textColors = Arrays.asList(GuiColors.RGB_LIGHT_RED, GuiColors.RGB_WHITE);
                
                this.isFocused = false;
                this.mc.displayGuiScreen(new GuiModalPresetConfirm(this, I18n.format(PREFIX + "delete.title"), onConfirmDelete, modal -> this.isFocused = true, textList, textColors));
                break;
            case GUI_ID_COPY:
                this.buttonCopy.enabled = false;
                this.copiedTime = System.currentTimeMillis();
                this.executor.queueRunnable(() -> GuiScreen.setClipboardString(this.fieldExport.getText()));
                break;
            case GUI_ID_PASTE:
                this.buttonPaste.enabled = false;
                this.list.selected = -1;
                this.pastedTime = System.currentTimeMillis();
                this.executor.queueRunnable(() -> this.fieldExport.setText(GuiScreen.getClipboardString()));
                break;
        }
        
        this.updateButtonValidity();
    }

    private List<Info> loadPresets(FilterType filterType, GuiCustomizePresetsDataHandler dataHandler) {
        List<Info> presets = new ArrayList<>();
        
        String name;
        String desc;
        IconTexture texture;
        ModernBetaGeneratorSettings.Factory factory;
        
        List<ResourceLocation> filteredKeys = ModernBetaClientRegistries.GUI_PRESET.getKeys()
            .stream()
            .filter(key -> {
                switch (filterType) {
                    case ALL:
                        return true;
                    case BUILTIN:
                        return key.getNamespace().equals(ModernBeta.MODID);
                    case ADDON:
                        return !key.getNamespace().equals(ModernBeta.MODID);
                    case CUSTOM:
                        return false;
                }
                
                return true;
            })
            .collect(Collectors.toList());
        
        for (ResourceLocation key : filteredKeys) {
            GuiCustomizePreset preset = ModernBetaClientRegistries.GUI_PRESET.get(key);
            
            name = GuiCustomizePreset.formatName(key);
            desc = GuiCustomizePreset.formatInfo(key);
            texture = new IconTexture(GuiCustomizePreset.formatTexture(key));
            factory = ModernBetaGeneratorSettings.Factory.jsonToFactory(preset.settings);
            
            presets.add(new Info(key, name, desc, texture, factory));
        }
    
        if (filterType == FilterType.ALL || filterType == FilterType.CUSTOM) {
            for (PresetData presetData : dataHandler.getPresets()) {
                name = presetData.name;
                desc = presetData.desc;
                texture = GuiModalPreset.getIconTexture(presetData.icon);
                factory = ModernBetaGeneratorSettings.Factory.jsonToFactory(presetData.settings);
                
                presets.add(new Info(null, name, desc, texture, factory));
            }
        }
        
        return presets;
    }
    
    private GuiTextField createInitialField(int x, int y, int width, int height) {
        String initialExportText = this.getInitialSettings();
        
        return this.createInitialField(this.fieldExport, GUI_ID_EXPORT, x, y, width, height, initialExportText, ModernBetaGeneratorSettings.MAX_PRESET_LENGTH);
    }

    private GuiTextField createInitialField(GuiTextField textField, int id, int x, int y, int width, int height, String initialText, int maxLength) {
        GuiTextField newTextField = new GuiTextField(id, this.fontRenderer, x, y, width, height);
        boolean initialized = textField != null;
        
        boolean initialFocused = initialized ? textField.isFocused() : false;
        int initialCursorPos = initialized ? textField.getCursorPosition() : -1;
        
        newTextField.setMaxStringLength(maxLength);
        newTextField.setText(initialText);
        newTextField.setFocused(initialFocused);
        if (initialCursorPos != -1) newTextField.setCursorPosition(initialCursorPos);
        
        return newTextField;
    }

    private String getFilterText() {
        return I18n.format(PREFIX_FILTER) + ": " + I18n.format(PREFIX_FILTER + "." + this.filterType.name().toLowerCase());
    }

    private void updateButtonValidity() {
        boolean editable = this.list.selected > -1 && this.presets.get(this.list.selected).registryKey == null;
        
        this.buttonSave.enabled = this.isFocused;
        this.buttonEdit.enabled = this.isFocused && editable;
        this.buttonDelete.enabled = this.isFocused && editable;
        this.buttonSelect.enabled = this.isFocused && this.hasValidSelection();
        this.buttonFilter.enabled = this.isFocused;
        this.buttonCancel.enabled = this.isFocused;
        this.buttonCopy.enabled = this.isFocused && this.getButtonValidity(this.copiedTime);
        this.buttonPaste.enabled = this.isFocused && this.getButtonValidity(this.pastedTime);
        this.fieldExport.setEnabled(this.isFocused);
        this.fieldExport.setFocused(this.fieldExport.isFocused());
    }
    
    private boolean getButtonValidity(long time) {
        return System.currentTimeMillis() - time > BUTTON_WAIT_TIME;
    }

    private boolean hasValidSelection() {
        return (this.list.selected > -1 && this.list.selected < this.presets.size()) || this.fieldExport.getText().length() > 1;
    }
    
    private Info getSelectedPreset() {
        return this.presets.size() > 0 ? this.presets.get(this.list.selected > -1 ? this.list.selected : 0) : new Info();
    }
    
    @SideOnly(Side.CLIENT)
    private static class ListPreset extends GuiSlot {
        private static final int LIST_PADDING_TOP = 66;
        private static final int LIST_PADDING_BOTTOM = 54;
        private static final int SLOT_PADDING_X = 5;
        private static final int SLOT_PADDING_Y = 2;
        private static final int SLOT_TEXT_PADDING_X = 10;
        private static final int SLOT_TEXT_NAME_PADDING_Y = 2;
        private static final int SLOT_TEXT_DESC_PADDING_Y = 13;
        
        private final GuiScreenCustomizePresets parent;
        
        public int selected;
        
        public ListPreset(GuiScreenCustomizePresets parent, int selected) {
            super(
                parent.mc,
                parent.width,
                parent.height,
                LIST_PADDING_TOP,
                parent.height - LIST_PADDING_BOTTOM,
                SLOT_HEIGHT + SLOT_PADDING
            );
            
            this.parent = parent;
            this.selected = MathHelper.clamp(selected, -1, parent.presets.size() - 1);
        }
        
        public String getSlotName(Info info, boolean trim) {
            String name = info.name;
            
            if (trim && info.hasLongName(this.parent.fontRenderer)) {
                name = this.parent.fontRenderer.trimStringToWidth(name, MAX_PRESET_LINE_LEN - 3) + "...";
            }
            
            return name;
        }
        
        public List<String> getSlotDescription(Info info, boolean trim) {
            List<String> desc = this.parent.fontRenderer.listFormattedStringToWidth(info.desc, MAX_PRESET_LINE_LEN);
            
            if (trim && info.hasLongDesc(this.parent.fontRenderer)) {
                String secondLine = desc.get(1);
                desc.set(1, secondLine.substring(0, secondLine.length() - 3) + "...");
                desc = desc.subList(0, 2);
            }
            
            return desc;
        }
        
        @Override
        public void handleMouseInput() {
            super.handleMouseInput();

            int paddingR = 0;
            int listL = (this.width - this.getListWidth()) / 2;
            int listR = (this.width + this.getListWidth()) / 2 + paddingR;
            int listMouseY = this.mouseY - this.top - this.headerPadding + (int)this.amountScrolled - 4;
            int element = listMouseY / this.slotHeight;
            
            boolean inListBounds = this.isMouseYWithinSlotBounds(this.mouseY) && this.mouseY >= this.top && this.mouseY <= this.bottom;
            boolean inSlotBounds = this.mouseX >= listL && this.mouseX <= listR;

            if (inListBounds && inSlotBounds && listMouseY >= 0 && element < this.getSize()) {
                this.parent.hoveredElement = element;
            } else {
                this.parent.hoveredElement = -1;
            }
        }
        
        @Override
        public int getListWidth() {
            return 233;
        }
        
        @Override
        protected int getSize() {
            return this.parent.presets.size();
        }
        
        @Override
        protected void elementClicked(int selected, boolean doubleClicked, int mouseX, int mouseY) {
            this.selected = selected;
            
            this.parent.updateButtonValidity();
            this.parent.fieldExport.setText(this.parent.presets.get(this.parent.list.selected).settings.toString());
            
            if (doubleClicked) {
                SoundUtil.playClickSound(this.mc.getSoundHandler());
                
                this.parent.parent.loadValues(this.parent.fieldExport.getText());
                this.parent.parent.isSettingsModified();
                this.parent.mc.displayGuiScreen(this.parent.parent);
            } 
        }
        
        @Override
        protected boolean isSelected(int selected) {
            return selected == this.selected;
        }
        
        @Override
        protected void drawBackground() { }
        
        @Override
        protected void drawSelectionBox(int insideLeft, int insideTop, int mouseX, int mouseY, float partialTicks) {
            int size = this.getSize();
            int paddingL = 4;
            int paddingR = 2;
            int offsetY = 1;
            
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder bufferbuilder = tessellator.getBuffer();

            for (int preset = 0; preset < size; ++preset) {
                int y = insideTop + preset * this.slotHeight + this.headerPadding;
                int height = this.slotHeight - 4;

                if (y > this.bottom || y + height < this.top) {
                    this.updateItemPos(preset, insideLeft, y, partialTicks);
                }

                if (this.showSelectionBox && this.isSelected(preset)) {
                    int l = this.left + (this.width / 2 - this.getListWidth() / 2) + paddingL;
                    int r = this.left + this.width / 2 + this.getListWidth() / 2 + paddingR;
                    
                    GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                    GlStateManager.disableTexture2D();
                    bufferbuilder.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
                    
                    bufferbuilder.pos((double)l, (double)(y + height + 2 + offsetY), 0.0D).tex(0.0D, 1.0D).color(128, 128, 128, 255).endVertex();
                    bufferbuilder.pos((double)r, (double)(y + height + 2 + offsetY), 0.0D).tex(1.0D, 1.0D).color(128, 128, 128, 255).endVertex();
                    
                    bufferbuilder.pos((double)r, (double)(y - 2 + offsetY), 0.0D).tex(1.0D, 0.0D).color(128, 128, 128, 255).endVertex();
                    bufferbuilder.pos((double)l, (double)(y - 2 + offsetY), 0.0D).tex(0.0D, 0.0D).color(128, 128, 128, 255).endVertex();
                    
                    bufferbuilder.pos((double)(l + 1), (double)(y + height + 1 + offsetY), 0.0D).tex(0.0D, 1.0D).color(0, 0, 0, 255).endVertex();
                    bufferbuilder.pos((double)(r - 1), (double)(y + height + 1 + offsetY), 0.0D).tex(1.0D, 1.0D).color(0, 0, 0, 255).endVertex();
                    
                    bufferbuilder.pos((double)(r - 1), (double)(y - 1 + offsetY), 0.0D).tex(1.0D, 0.0D).color(0, 0, 0, 255).endVertex();
                    bufferbuilder.pos((double)(l + 1), (double)(y - 1 + offsetY), 0.0D).tex(0.0D, 0.0D).color(0, 0, 0, 255).endVertex();
                    
                    tessellator.draw();
                    GlStateManager.enableTexture2D();
                }

                this.drawSlot(preset, insideLeft, y, height, mouseX, mouseY, partialTicks);
            }
        }
        
        @Override
        protected void drawSlot(int preset, int x, int y, int height, int mouseX, int mouseY, float partialTicks) {
            Info info = this.parent.presets.get(preset);
            String name = this.getSlotName(info, true);
            List<String> desc = this.getSlotDescription(info, true);
            
            boolean hovered = this.parent.hoveredElement == preset;
            int nameColor = hovered ? GuiColors.RGB_LIGHT_YELLOW : GuiColors.RGB_WHITE;
            int descColor = hovered ? GuiColors.RGB_DARK_YELLOW : GuiColors.RGB_GREY_160;
            
            int iconX = x + SLOT_PADDING_X;
            int iconY = y + SLOT_PADDING_Y;
            
            int nameX = x + SLOT_HEIGHT + SLOT_TEXT_PADDING_X;
            int nameY = y + SLOT_PADDING_Y + SLOT_TEXT_NAME_PADDING_Y;
            
            // Cull if not in list frame
            if (iconY + SLOT_HEIGHT <= LIST_PADDING_TOP || iconY >= this.parent.height - LIST_PADDING_BOTTOM) {
                return;
            }
            
            // Render preset icon
            this.blitIcon(iconX, iconY, SLOT_HEIGHT, SLOT_HEIGHT, info.icon());
            info.iconBounds.updateBounds(iconX, iconY, SLOT_HEIGHT, SLOT_HEIGHT);
            
            // Render preset name
            this.parent.fontRenderer.drawStringWithShadow(name, nameX, nameY, nameColor);
            
            // Render preset description, splitting if too long
            for (int i = 0; i < desc.size(); ++i) {
                String line = desc.get(i);
                int lineX = x + SLOT_HEIGHT + SLOT_TEXT_PADDING_X;
                int lineY = y + SLOT_PADDING_Y + SLOT_TEXT_DESC_PADDING_Y + i * (this.parent.fontRenderer.FONT_HEIGHT + 1);
                
                this.parent.fontRenderer.drawStringWithShadow(line, lineX, lineY, descColor);
            }
        }

        private void blitIcon(int x, int y, int width, int height, IconTexture icon) {
            int iconL = x;
            int iconR = x + width;
            int iconT = y;
            int iconB = y + height;
            
            this.parent.drawHorizontalLine(iconL - 1, iconR, iconT - 1, GuiColors.ARGB_GREY_224);
            this.parent.drawHorizontalLine(iconL - 1, iconR, iconB, GuiColors.ARGB_GREY_160);
            this.parent.drawVerticalLine(iconL - 1, iconT - 1, iconB, GuiColors.ARGB_GREY_224);
            this.parent.drawVerticalLine(iconR, iconT - 1, iconB, GuiColors.ARGB_GREY_160);
            
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            
            if (!icon.wasChecked()) {
                SimpleTexture iconTexture = new SimpleTexture(icon.getIdentifier());
                if (!this.mc.getTextureManager().loadTexture(icon.getIdentifier(), iconTexture)) {
                    icon.setIdentifier(UNKNOWN_PACK);
                }
                
                icon.setChecked();
            }
            
            this.mc.getTextureManager().bindTexture(icon.getIdentifier());
            
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder bufferBuilder = tessellator.getBuffer();
            
            bufferBuilder.begin(7, DefaultVertexFormats.POSITION_TEX);
            bufferBuilder.pos(iconL, iconB, 0.0).tex(icon.u, icon.v + icon.h).endVertex();
            bufferBuilder.pos(iconR, iconB, 0.0).tex(icon.u + icon.w, icon.v + icon.h).endVertex();
            bufferBuilder.pos(iconR, iconT, 0.0).tex(icon.u + icon.w, icon.v).endVertex();
            bufferBuilder.pos(iconL, iconT, 0.0).tex(icon.u, icon.v).endVertex();
            
            tessellator.draw();
        }
    }
    
    @SideOnly(Side.CLIENT)
    private static class Info {
        public final ResourceLocation registryKey;
        public final String name;
        public final String desc;
        public final IconTexture icon;
        public final ModernBetaGeneratorSettings.Factory settings;
        public final GuiBoundsChecker iconBounds;
        
        public Info() {
            this(null, "", "",  null, null);
        }
        
        public Info(ResourceLocation registryKey, String name, String desc, IconTexture icon, ModernBetaGeneratorSettings.Factory factory) {
            this.registryKey = registryKey;
            this.name = name.trim();
            this.desc = desc.trim();
            this.icon = icon;
            this.settings = factory;
            this.iconBounds = new GuiBoundsChecker();
        }
        
        public IconTexture icon() {
            if (this.icon != null) {
                return this.icon;
            }
            
            return GuiModalPreset.getIconTexture(0);
        }
        
        public boolean hasLongName(FontRenderer fontRenderer) {
            return fontRenderer.getStringWidth(this.name) > MAX_PRESET_LINE_LEN;
        }
        
        public boolean hasLongDesc(FontRenderer fontRenderer) {
            return fontRenderer.listFormattedStringToWidth(this.desc, MAX_PRESET_LINE_LEN).size() >= 3;
        }
    }
}