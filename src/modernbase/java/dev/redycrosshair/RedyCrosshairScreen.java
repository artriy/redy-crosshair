package dev.redycrosshair;

import dev.redycrosshair.RedyCrosshairConfig.Part;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

public final class RedyCrosshairScreen extends Screen {
    private static final int PANEL_WIDTH = 310;
    private static final int PAD = 5;
    private static final int CONTENT_WIDTH = PANEL_WIDTH - PAD * 2;
    private static final int LABEL_WIDTH = 58;
    private static final int CONTROL_WIDTH = CONTENT_WIDTH - LABEL_WIDTH;
    private static final int ROW_PITCH = 20;
    private static final int CONTROL_HEIGHT = 16;
    private static final int CARD_GAP = 5;
    private static final int STRIP_HEIGHT = 10;
    private static final int CHIP_GAP = 2;
    private static final int SWITCH_WIDTH = 24;
    private static final int WHEEL_SIZE = 80;
    private static final int ICON_WIDTH = 17;
    private static final int CHIP_AREA_WIDTH = CONTROL_WIDTH - ICON_WIDTH;
    private static final int CUSTOM = -1;
    private static final int NONE = -2;

    private static final int PANEL = 0xE8121418;
    private static final int EDGE = 0xFF2C313A;
    private static final int TRACK = 0xFF1E2229;
    private static final int TRACK_HOVER = 0xFF2E343E;
    private static final int SWITCH_OFF = 0xFF2A2F37;
    private static final int CHOSEN = 0xFFE9EBEE;
    private static final int CHOSEN_DIM = 0xFF6A707A;
    private static final int INK = 0xFF121418;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int LABEL = 0xFFB6BCC6;
    private static final int MUTED = 0xFF5E646E;
    private static final int FOCUS = 0xFFFFD34D;
    private static final int SKY = 0xFF8DB4FF;
    private static final int GRASS = 0xFF5E9E3F;
    private static final int DIRT = 0xFF7A5638;
    private static final int TRUNK = 0xFF4B3621;

    private static final int[] PRESETS = {0xFF0000, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x0080FF, 0xFF55FF, 0xFFFFFF};
    private static final String[] PRESET_NAMES = {"red", "orange", "yellow", "green", "aqua", "blue", "pink", "white"};
    private static final String[] CREEPER_HEAD = {
        "abacabba",
        "bacabaac",
        "akkbakkb",
        "ckkabkka",
        "abakkacb",
        "bakkkkaa",
        "ackkkkba",
        "bakbakac"
    };
    private static final int CREEPER_BODY_ROWS = 12;
    private static final int CREEPER_LEG_ROWS = 6;
    private static final int[][] CRIT_SPARKS = {{-19, -8, 2}, {18, -11, 2}, {21, 4, 1}, {-21, 6, 1}, {-16, 14, 2}, {16, 13, 1}, {-12, -14, 1}};

    private final Screen parent;
    private final List<AbstractWidget> rowWidgets = new ArrayList<>();
    private final List<AbstractWidget> pickerWidgets = new ArrayList<>();
    private final List<RowLabel> rowLabels = new ArrayList<>();
    private final List<RowIcon> rowIcons = new ArrayList<>();
    private final boolean[] partOn = new boolean[Part.values().length];
    private final int[] partRgb = new int[Part.values().length];
    private final int[] customRgb = new int[Part.values().length];
    private final Swatch[] customTiles = new Swatch[Part.values().length];
    private boolean redyCrosshairEnabled;
    private boolean critColorEnabled;
    private Fill fill;
    private boolean trueCenter;
    private Part picking;
    private boolean updatingHex;
    private int scale;
    private int contentX;
    private int contentY;
    private int rowsY;
    private ColorWheelWidget wheel;
    private EditBox hexField;
    private FlatButton footerButton;
    private FlatButton resetButton;

    public RedyCrosshairScreen(Screen parent) {
        super(Component.translatable("redycrosshair.title"));
        this.parent = parent;
        this.redyCrosshairEnabled = RedyCrosshairConfig.enabled();
        this.critColorEnabled = RedyCrosshairConfig.critColorEnabled();
        for (Part part : Part.values()) {
            int index = part.ordinal();
            this.partOn[index] = RedyCrosshairConfig.partOn(part);
            this.partRgb[index] = RedyCrosshairConfig.partRgb(part);
            this.customRgb[index] = isPreset(this.partRgb[index]) ? CUSTOM : this.partRgb[index];
        }
        this.fill = !RedyCrosshairConfig.disableBlending() ? Fill.NEVER
            : RedyCrosshairConfig.disableBlendingOnlyWhileRedy() ? Fill.ON_TARGET : Fill.ALWAYS;
        this.trueCenter = RedyCrosshairConfig.trueCenter();
    }

    @Override
    protected void init() {
        this.rowWidgets.clear();
        this.pickerWidgets.clear();
        this.rowLabels.clear();
        this.rowIcons.clear();
        this.scale = this.height >= panelHeight(3) + 10 ? 3 : 2;
        int panelX = this.width / 2 - PANEL_WIDTH / 2;
        int panelY = Math.max(0, (this.height - panelHeight(this.scale)) / 2);
        this.contentX = panelX + PAD;
        this.contentY = panelY + PAD;
        int controlX = this.contentX + LABEL_WIDTH;

        Component enabledLabel = Component.translatable("redycrosshair.master");
        int enabledWidth = this.font.width(enabledLabel) + 6 + SWITCH_WIDTH;
        addRenderableWidget(new Switch(this.contentX + CONTENT_WIDTH - enabledWidth, this.contentY, enabledWidth, enabledLabel, true,
            () -> this.redyCrosshairEnabled, () -> {
                this.redyCrosshairEnabled = !this.redyCrosshairEnabled;
                if (!this.redyCrosshairEnabled) {
                    this.picking = null;
                }
            }, "redycrosshair.master.tooltip"));

        int cardY = this.contentY + 20;
        int cardWidth = (CONTENT_WIDTH - CARD_GAP * 2) / 3;
        int cardHeight = cardHeight(this.scale);
        for (Moment moment : Moment.values()) {
            addRenderableWidget(new PreviewCard(moment, this.contentX + moment.ordinal() * (cardWidth + CARD_GAP), cardY, cardWidth, cardHeight));
        }
        this.rowsY = cardY + cardHeight + 6;

        int row = this.rowsY;
        int chipsX = controlX + ICON_WIDTH;
        groupLabel("redycrosshair.moment.target", row);
        partRow(Part.CROSSHAIR, chipsX, row);
        row += ROW_PITCH;
        partRow(Part.BRACKETS, chipsX, row);

        row += ROW_PITCH;
        groupLabel("redycrosshair.moment.critical", row);
        row(new Switch(controlX - SWITCH_WIDTH - 6, row + ROW_PITCH / 2, SWITCH_WIDTH, Component.translatable("redycrosshair.moment.critical"),
            false, () -> this.critColorEnabled, () -> this.critColorEnabled = !this.critColorEnabled, "redycrosshair.crit.tooltip"));
        partRow(Part.CRIT_CROSSHAIR, chipsX, row);
        row += ROW_PITCH;
        partRow(Part.CRIT_BRACKETS, chipsX, row);

        row += ROW_PITCH;
        label("redycrosshair.row.solid", row);
        segments("redycrosshair.row.solid", controlX, row, () -> true,
            new Choice("redycrosshair.solid.never", () -> this.fill == Fill.NEVER, () -> this.fill = Fill.NEVER),
            new Choice("redycrosshair.solid.on_target", () -> this.fill == Fill.ON_TARGET, () -> this.fill = Fill.ON_TARGET),
            new Choice("redycrosshair.solid.always", () -> this.fill == Fill.ALWAYS, () -> this.fill = Fill.ALWAYS));

        row += ROW_PITCH;
        label("redycrosshair.row.position", row);
        segments("redycrosshair.row.position", controlX, row, () -> true,
            new Choice("redycrosshair.position.default", () -> !this.trueCenter, () -> this.trueCenter = false),
            new Choice("redycrosshair.position.true_center", () -> this.trueCenter, () -> this.trueCenter = true));

        buildPicker();

        int footerY = this.rowsY + ROW_PITCH * 6 + 2;
        this.footerButton = addRenderableWidget(new FlatButton(this.width / 2 - 50, footerY, 100, CommonComponents.GUI_DONE, this::onClose));
        refresh();
        if (this.picking != null) {
            this.wheel.setRgb(pickedColor());
            syncHex();
            setFocused(this.hexField);
        }
    }

    private void buildPicker() {
        this.wheel = picker(new ColorWheelWidget(this.contentX, this.rowsY + 2, WHEEL_SIZE, 0, this::setColorFromWheel));
        int sideX = pickerSideX();
        int sideWidth = this.contentX + CONTENT_WIDTH - sideX;
        this.hexField = picker(new EditBox(this.font, sideX + 32, this.rowsY + 56, sideWidth - 36, 12, Component.translatable("redycrosshair.hex")) {
            @Override
            public void setFocused(boolean focused) {
                super.setFocused(focused);
                if (!focused && RedyCrosshairScreen.this.picking != null) {
                    syncHex();
                }
            }

            @Override
            public boolean keyPressed(KeyEvent event) {
                if (event.isConfirmation() && RedyCrosshairConfig.parseHex(getValue()) != null) {
                    onClose();
                    return true;
                }
                return super.keyPressed(event);
            }
        });
        this.hexField.setBordered(false);
        this.hexField.setMaxLength(7);
        this.hexField.setResponder(this::onHexChanged);
        this.resetButton = picker(new FlatButton(sideX, this.wheel.getBottom() - CONTROL_HEIGHT - 1, sideWidth, Component.empty(),
            () -> setPickedColor(this.picking.defaultRgb())));
    }

    private int pickerSideX() {
        return this.contentX + WHEEL_SIZE + 16;
    }

    private static int cardHeight(int scale) {
        return sceneHeight(scale) + STRIP_HEIGHT + 2;
    }

    private static int sceneHeight(int scale) {
        return 22 * scale;
    }

    private static int panelHeight(int scale) {
        return PAD * 2 + 20 + cardHeight(scale) + 6 + ROW_PITCH * 6 + 2 + CONTROL_HEIGHT;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int panelX = this.contentX - PAD;
        int panelY = this.contentY - PAD;
        int panelBottom = panelY + panelHeight(this.scale);
        graphics.fill(panelX, panelY, panelX + PANEL_WIDTH, panelBottom, PANEL);
        graphics.outline(panelX, panelY, PANEL_WIDTH, panelBottom - panelY, EDGE);
        graphics.text(this.font, this.title, this.contentX, this.contentY + 4, TEXT, false);
        if (this.picking == null) {
            int text = this.redyCrosshairEnabled ? LABEL : MUTED;
            for (RowLabel label : this.rowLabels) {
                graphics.text(this.font, label.text(), this.contentX, label.y() + 4, text, false);
            }
            graphics.nextStratum();
            for (RowIcon icon : this.rowIcons) {
                Part part = icon.part();
                int color = !this.redyCrosshairEnabled ? MUTED
                    : this.partOn[part.ordinal()] && momentOn(part) ? 0xFF000000 | this.partRgb[part.ordinal()] : LABEL;
                RedyCrosshairPreview.drawIcon(graphics, icon.x(), icon.y(), part.brackets(), color);
            }
        } else {
            drawPicker(graphics);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawPicker(GuiGraphicsExtractor graphics) {
        int sideX = pickerSideX();
        int sideRight = this.contentX + CONTENT_WIDTH;
        graphics.text(this.font, partName(this.picking), sideX, this.rowsY + 4, TEXT, false);
        int blockY = this.rowsY + 18;
        graphics.fill(sideX, blockY, sideRight, blockY + 28, 0xFF000000 | pickedColor());
        graphics.outline(sideX, blockY, sideRight - sideX, 28, EDGE);
        graphics.text(this.font, Component.translatable("redycrosshair.hex"), sideX, this.rowsY + 56, LABEL, false);
        int boxX = sideX + 28;
        graphics.fill(boxX, this.rowsY + 52, sideRight, this.rowsY + 68, TRACK);
        boolean keyboardFocus = this.hexField.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
        graphics.outline(boxX, this.rowsY + 52, sideRight - boxX, 16, keyboardFocus ? FOCUS : this.hexField.isFocused() ? LABEL : EDGE);
    }

    private void refresh() {
        boolean rows = this.picking == null;
        for (AbstractWidget widget : this.rowWidgets) {
            widget.visible = rows;
            widget.active = this.redyCrosshairEnabled;
        }
        for (AbstractWidget widget : this.pickerWidgets) {
            widget.visible = !rows;
        }
        this.hexField.setEditable(!rows);
        this.footerButton.setMessage(rows ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK);
        for (Swatch tile : this.customTiles) {
            tile.updateTooltip();
        }
        if (!rows) {
            this.resetButton.setMessage(Component.translatable("redycrosshair.picker.reset", presetName(this.picking.defaultRgb())));
        }
    }

    private boolean momentOn(Part part) {
        return !part.critical() || this.critColorEnabled;
    }

    private void applyPart(Part part, boolean on, int rgb) {
        this.partOn[part.ordinal()] = on;
        this.partRgb[part.ordinal()] = rgb & 0xFFFFFF;
        if (part.critical()) {
            this.critColorEnabled = true;
        }
    }

    private void openPicker(Part part) {
        this.picking = part;
        this.wheel.setRgb(pickedColor());
        syncHex();
        refresh();
        setFocused(this.hexField);
    }

    @Override
    public void onClose() {
        if (this.picking != null) {
            Part closed = this.picking;
            this.picking = null;
            refresh();
            setFocused(this.customTiles[closed.ordinal()]);
            return;
        }
        ScreenBridge.set(this.minecraft, this.parent);
    }

    @Override
    public void removed() {
        saveSettings();
        super.removed();
    }

    private void saveSettings() {
        RedyCrosshairConfig.setEnabled(this.redyCrosshairEnabled);
        RedyCrosshairConfig.setCritColorEnabled(this.critColorEnabled);
        for (Part part : Part.values()) {
            RedyCrosshairConfig.setPart(part, this.partOn[part.ordinal()], this.partRgb[part.ordinal()]);
        }
        RedyCrosshairConfig.setDisableBlending(this.fill != Fill.NEVER);
        if (this.fill != Fill.NEVER) {
            RedyCrosshairConfig.setDisableBlendingOnlyWhileRedy(this.fill == Fill.ON_TARGET);
        }
        RedyCrosshairConfig.setTrueCenter(this.trueCenter);
        RedyCrosshairConfig.save();
    }

    private CrosshairLook crosshairLook(Moment moment) {
        if (!this.redyCrosshairEnabled) {
            return CrosshairLook.VANILLA;
        }
        if (moment == Moment.NORMAL) {
            return new CrosshairLook(-1, false, -1, this.fill == Fill.ALWAYS);
        }
        boolean critical = moment == Moment.CRITICAL && this.critColorEnabled;
        Part crosshair = Part.of(critical, false);
        Part brackets = Part.of(critical, true);
        int crosshairArgb = this.partOn[crosshair.ordinal()] ? 0xFF000000 | this.partRgb[crosshair.ordinal()] : -1;
        return new CrosshairLook(crosshairArgb, this.partOn[brackets.ordinal()], 0xFF000000 | this.partRgb[brackets.ordinal()],
            this.fill != Fill.NEVER);
    }

    private static Component partName(Part part) {
        return Component.translatable("redycrosshair.part." + part.name().toLowerCase(Locale.ROOT));
    }

    private static boolean isPreset(int rgb) {
        for (int preset : PRESETS) {
            if (preset == rgb) {
                return true;
            }
        }
        return false;
    }

    private static Component presetName(int rgb) {
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i] == rgb) {
                return Component.translatable("redycrosshair.color." + PRESET_NAMES[i]);
            }
        }
        return Component.literal(hex(rgb));
    }

    private int pickedColor() {
        return this.partRgb[this.picking.ordinal()];
    }

    private void setPickedColor(int rgb) {
        storePicked(rgb);
        this.wheel.setRgb(rgb);
        syncHex();
    }

    private void setColorFromWheel(int rgb) {
        storePicked(rgb);
        syncHex();
    }

    private void storePicked(int rgb) {
        int value = rgb & 0xFFFFFF;
        applyPart(this.picking, true, value);
        if (!isPreset(value)) {
            this.customRgb[this.picking.ordinal()] = value;
        }
    }

    private void onHexChanged(String text) {
        if (this.updatingHex) {
            return;
        }
        Integer parsed = RedyCrosshairConfig.parseHex(text);
        this.hexField.setTextColor(parsed == null ? 0xFFFF5555 : TEXT);
        if (parsed != null) {
            storePicked(parsed);
            this.wheel.setRgb(parsed);
        }
    }

    private void syncHex() {
        this.updatingHex = true;
        this.hexField.setValue(hex(pickedColor()));
        this.hexField.setTextColor(TEXT);
        this.updatingHex = false;
    }

    private static String hex(int rgb) {
        return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
    }

    private static int luminance(int rgb) {
        return (((rgb >> 16) & 0xFF) * 299 + ((rgb >> 8) & 0xFF) * 587 + (rgb & 0xFF) * 114) / 1000;
    }

    private void groupLabel(String key, int firstRowY) {
        this.rowLabels.add(new RowLabel(Component.translatable(key), firstRowY + ROW_PITCH / 2));
    }

    private void label(String key, int y) {
        this.rowLabels.add(new RowLabel(Component.translatable(key), y));
    }

    private void partRow(Part part, int x, int y) {
        this.rowIcons.add(new RowIcon(part, x - ICON_WIDTH, y));
        int count = PRESETS.length + 2;
        int width = (CHIP_AREA_WIDTH - CHIP_GAP * (count - 1)) / count;
        int offWidth = CHIP_AREA_WIDTH - (count - 1) * (width + CHIP_GAP);
        row(new Swatch(part, NONE, Component.translatable("redycrosshair.off"), x, y, offWidth));
        int presetX = x + offWidth + CHIP_GAP;
        for (int i = 0; i < PRESETS.length; i++) {
            row(new Swatch(part, PRESETS[i], Component.translatable("redycrosshair.color." + PRESET_NAMES[i]),
                presetX + i * (width + CHIP_GAP), y, width));
        }
        this.customTiles[part.ordinal()] = row(new Swatch(part, CUSTOM, Component.translatable("redycrosshair.custom"),
            presetX + PRESETS.length * (width + CHIP_GAP), y, width));
    }

    private void segments(String rowKey, int x, int y, BooleanSupplier lit, Choice... choices) {
        int width = (CONTROL_WIDTH - (choices.length - 1)) / choices.length;
        for (int i = 0; i < choices.length; i++) {
            int segmentX = x + i * (width + 1);
            int segmentWidth = i == choices.length - 1 ? x + CONTROL_WIDTH - segmentX : width;
            row(new Segment(Component.translatable(rowKey), choices[i], segmentX, y, segmentWidth, lit));
        }
    }

    private <T extends AbstractWidget> T row(T widget) {
        this.rowWidgets.add(widget);
        return addRenderableWidget(widget);
    }

    private <T extends AbstractWidget> T picker(T widget) {
        this.pickerWidgets.add(widget);
        return addRenderableWidget(widget);
    }

    private static boolean keyboardFocused(AbstractWidget widget) {
        return widget.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
    }

    private static MutableComponent selectedNarration(Component message, boolean selected) {
        return selected ? Component.translatable("redycrosshair.narration_selected", message) : message.copy();
    }

    private enum Moment {
        NORMAL("normal"),
        TARGET("target"),
        CRITICAL("critical");

        private final String key;

        Moment(String key) {
            this.key = "redycrosshair.moment." + key;
        }
    }

    private enum Fill {
        NEVER,
        ON_TARGET,
        ALWAYS
    }

    private record Choice(String key, BooleanSupplier selected, Runnable select) {
    }

    private record RowLabel(Component text, int y) {
    }

    private record RowIcon(Part part, int x, int y) {
    }

    private final class Segment extends AbstractButton {
        private final Component row;
        private final Choice choice;
        private final BooleanSupplier lit;

        private Segment(Component row, Choice choice, int x, int y, int width, BooleanSupplier lit) {
            super(x, y, width, CONTROL_HEIGHT, Component.translatable(choice.key()));
            this.row = row;
            this.choice = choice;
            this.lit = lit;
            setTooltip(Tooltip.create(Component.translatable(choice.key() + ".tooltip")));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            this.choice.select().run();
            refresh();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            boolean selected = this.choice.selected().getAsBoolean();
            boolean inEffect = this.active && this.lit.getAsBoolean();
            boolean hovered = this.active && isHovered();
            graphics.fill(getX(), getY(), getRight(), getBottom(), selected || hovered ? TRACK_HOVER : TRACK);
            if (selected) {
                graphics.outline(getX(), getY(), this.width, this.height, inEffect ? CHOSEN : this.active ? CHOSEN_DIM : MUTED);
            }
            int text = !this.active ? MUTED : selected && inEffect || hovered ? TEXT : LABEL;
            Font font = RedyCrosshairScreen.this.font;
            Component label = Component.translatable(this.choice.key());
            graphics.text(font, label, getX() + (this.width - font.width(label) + 1) / 2, getY() + 4, text, false);
            if (keyboardFocused(this)) {
                graphics.outline(getX() - 1, getY() - 1, this.width + 2, this.height + 2, FOCUS);
            }
        }

        @Override
        protected MutableComponent createNarrationMessage() {
            return wrapDefaultNarrationMessage(selectedNarration(
                Component.translatable("redycrosshair.narration_row", this.row, getMessage()), this.choice.selected().getAsBoolean()));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private final class Switch extends AbstractButton {
        private final BooleanSupplier value;
        private final Runnable toggle;
        private final boolean showLabel;

        private Switch(int x, int y, int width, Component label, boolean showLabel, BooleanSupplier value, Runnable toggle, String tooltipKey) {
            super(x, y, width, CONTROL_HEIGHT, label);
            this.value = value;
            this.toggle = toggle;
            this.showLabel = showLabel;
            setTooltip(Tooltip.create(Component.translatable(tooltipKey)));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            this.toggle.run();
            refresh();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            boolean on = this.value.getAsBoolean();
            int trackX = getRight() - SWITCH_WIDTH;
            int trackY = getY() + 2;
            if (this.showLabel) {
                graphics.text(RedyCrosshairScreen.this.font, Component.translatable("redycrosshair.master"), getX(), getY() + 4,
                    isHovered() ? TEXT : LABEL, false);
            }
            int track = on ? (this.active ? CHOSEN : CHOSEN_DIM) : this.active && isHovered() ? TRACK_HOVER : SWITCH_OFF;
            graphics.fill(trackX, trackY, trackX + SWITCH_WIDTH, trackY + 12, track);
            int knobX = on ? trackX + SWITCH_WIDTH - 11 : trackX + 1;
            graphics.fill(knobX, trackY + 1, knobX + 10, trackY + 11, on ? INK : this.active ? 0xFF7A808A : MUTED);
            if (keyboardFocused(this)) {
                graphics.outline(trackX - 1, trackY - 1, SWITCH_WIDTH + 2, 14, FOCUS);
            }
        }

        @Override
        protected MutableComponent createNarrationMessage() {
            return wrapDefaultNarrationMessage(Component.translatable("redycrosshair.narration_row", getMessage(),
                this.value.getAsBoolean() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private final class Swatch extends AbstractButton {
        private final Part part;
        private final int rgb;

        private Swatch(Part part, int rgb, Component name, int x, int y, int width) {
            super(x, y, width, CONTROL_HEIGHT, name);
            this.part = part;
            this.rgb = rgb;
            updateTooltip();
        }

        private int customColor() {
            return RedyCrosshairScreen.this.customRgb[this.part.ordinal()];
        }

        private void updateTooltip() {
            Component tooltip;
            if (this.rgb == NONE) {
                tooltip = Component.translatable(this.part.brackets() ? "redycrosshair.off.brackets.tooltip" : "redycrosshair.off.crosshair.tooltip");
            } else if (this.rgb != CUSTOM) {
                tooltip = getMessage().copy().append(" " + hex(this.rgb));
            } else if (customColor() != CUSTOM) {
                tooltip = Component.translatable("redycrosshair.custom.saved", hex(customColor()));
            } else {
                tooltip = Component.translatable("redycrosshair.custom.tooltip");
            }
            setTooltip(Tooltip.create(tooltip));
        }

        private int shownColor() {
            return this.rgb == CUSTOM ? customColor() : this.rgb;
        }

        private boolean selected() {
            boolean on = RedyCrosshairScreen.this.partOn[this.part.ordinal()];
            int current = RedyCrosshairScreen.this.partRgb[this.part.ordinal()];
            return switch (this.rgb) {
                case NONE -> !on;
                case CUSTOM -> on && !isPreset(current);
                default -> on && current == this.rgb;
            };
        }

        @Override
        public void onPress(InputWithModifiers input) {
            int current = RedyCrosshairScreen.this.partRgb[this.part.ordinal()];
            if (this.rgb == NONE) {
                applyPart(this.part, false, current);
                refresh();
            } else if (this.rgb != CUSTOM) {
                applyPart(this.part, true, this.rgb);
                refresh();
            } else {
                if (customColor() != CUSTOM) {
                    applyPart(this.part, true, customColor());
                }
                openPicker(this.part);
            }
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            boolean inEffect = this.active && momentOn(this.part);
            boolean selected = selected();
            boolean hovered = this.active && isHovered();
            int x = getX();
            int y = getY();
            int shown = shownColor();
            if (shown < 0) {
                graphics.fill(x, y, getRight(), getBottom(), hovered ? TRACK_HOVER : TRACK);
                int ink = hovered || selected && inEffect ? TEXT : this.active ? LABEL : MUTED;
                if (this.rgb == NONE) {
                    Font font = RedyCrosshairScreen.this.font;
                    Component off = Component.translatable("redycrosshair.off");
                    graphics.text(font, off, x + (this.width - font.width(off) + 1) / 2, y + 4, ink, false);
                } else {
                    drawPlus(graphics, x + this.width / 2, y + this.height / 2, ink);
                }
            } else {
                int fill = shown;
                if (!this.active) {
                    fill = Math.max(luminance(ColorMath.inactive(shown)), 0x30) * 0x010101;
                }
                graphics.fill(x, y, getRight(), getBottom(), 0xFF000000 | fill);
                if (this.active && !inEffect && !hovered) {
                    for (int stripe = y + 1; stripe < getBottom(); stripe += 2) {
                        graphics.fill(x, stripe, getRight(), stripe + 1, 0xC0121418);
                    }
                }
                if (this.rgb == CUSTOM) {
                    drawPlus(graphics, getRight() - 4, y + 3, luminance(shown) > 140 ? INK : TEXT);
                }
            }
            if (selected) {
                int ring = inEffect ? CHOSEN : this.active ? CHOSEN_DIM : MUTED;
                graphics.outline(x - 1, y - 1, this.width + 2, this.height + 2, ring);
                graphics.outline(x, y, this.width, this.height, ring);
                graphics.outline(x + 1, y + 1, this.width - 2, this.height - 2, INK);
            } else if (hovered) {
                graphics.outline(x, y, this.width, this.height, LABEL);
            }
            if (keyboardFocused(this)) {
                graphics.outline(x - 1, y - 1, this.width + 2, this.height + 2, FOCUS);
            }
        }

        private void drawPlus(GuiGraphicsExtractor graphics, int centerX, int centerY, int color) {
            graphics.fill(centerX - 2, centerY, centerX + 3, centerY + 1, color);
            graphics.fill(centerX, centerY - 2, centerX + 1, centerY + 3, color);
        }

        @Override
        protected MutableComponent createNarrationMessage() {
            return wrapDefaultNarrationMessage(selectedNarration(Component.translatable("redycrosshair.narration_row",
                partName(this.part), getMessage()), selected()));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private final class FlatButton extends AbstractButton {
        private final Runnable action;

        private FlatButton(int x, int y, int width, Component message, Runnable action) {
            super(x, y, width, CONTROL_HEIGHT, message);
            this.action = action;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            this.action.run();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(getX(), getY(), getRight(), getBottom(), isHovered() ? TRACK_HOVER : TRACK);
            graphics.outline(getX(), getY(), this.width, this.height, isHovered() ? TEXT : LABEL);
            Font font = RedyCrosshairScreen.this.font;
            graphics.text(font, getMessage(), getX() + (this.width - font.width(getMessage()) + 1) / 2, getY() + 4, TEXT, false);
            if (keyboardFocused(this)) {
                graphics.outline(getX() - 1, getY() - 1, this.width + 2, this.height + 2, FOCUS);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private final class PreviewCard extends AbstractWidget {
        private final Moment moment;

        private PreviewCard(Moment moment, int x, int y, int width, int height) {
            super(x, y, width, height, Component.translatable(moment.key));
            this.moment = moment;
            this.active = false;
            setTooltip(Tooltip.create(Component.translatable(moment.key + ".tooltip")));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            graphics.outline(getX(), getY(), this.width, this.height, EDGE);
            int sceneX = getX() + 1;
            int sceneY = getY() + 1;
            int sceneWidth = this.width - 2;
            int scale = RedyCrosshairScreen.this.scale;
            int sceneHeight = sceneHeight(scale);
            drawScene(graphics, sceneX, sceneY, sceneWidth, sceneHeight);
            graphics.nextStratum();
            int size = RedyCrosshairPreview.SPRITE_SIZE * scale;
            RedyCrosshairPreview.drawCrosshair(graphics, sceneX + (sceneWidth - size) / 2, sceneY + (sceneHeight - size) / 2, scale,
                crosshairLook(this.moment));
            drawStrip(graphics, sceneX, sceneY + sceneHeight, sceneWidth);
        }

        private void drawStrip(GuiGraphicsExtractor graphics, int x, int y, int width) {
            Font font = RedyCrosshairScreen.this.font;
            graphics.fill(x, y, x + width, y + STRIP_HEIGHT, TRACK);
            graphics.text(font, getMessage(), x + 3, y + 1, LABEL, false);
            if (this.moment == Moment.CRITICAL && RedyCrosshairScreen.this.redyCrosshairEnabled && !RedyCrosshairScreen.this.critColorEnabled) {
                Component same = Component.translatable("redycrosshair.moment.critical.same");
                graphics.text(font, same, x + width - 3 - font.width(same), y + 1, 0xFF8A909A, false);
            }
        }

        private void drawScene(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
            int scale = RedyCrosshairScreen.this.scale;
            int horizon = y + 18 * scale;
            int centerX = x + width / 2;
            graphics.fill(x, y, x + width, horizon, SKY);
            if (this.moment == Moment.NORMAL) {
                graphics.fill(centerX + scale, y, centerX + 12 * scale, horizon, TRUNK);
            }
            graphics.fill(x, horizon, x + width, horizon + scale, GRASS);
            graphics.fill(x, horizon + scale, x + width, y + height, DIRT);
            if (this.moment == Moment.NORMAL) {
                return;
            }
            int creeperX = centerX - 4 * scale;
            int headY = y + scale;
            for (int row = 0; row < 8; row++) {
                for (int column = 0; column < 8; column++) {
                    texel(graphics, creeperX, headY, column, row, CREEPER_HEAD[row].charAt(column), y + height);
                }
            }
            int bodyY = headY + 8 * scale;
            for (int row = 0; row < CREEPER_BODY_ROWS + CREEPER_LEG_ROWS; row++) {
                boolean leg = row >= CREEPER_BODY_ROWS;
                for (int column = 0; column < 8; column++) {
                    char shade = leg && (column == 3 || column == 4) ? 'c' : "abcab".charAt((column * 3 + row * 5 + column * row) % 5);
                    texel(graphics, creeperX, bodyY, column, row, leg && shade == 'a' ? 'b' : shade, y + height);
                }
            }
            if (this.moment == Moment.CRITICAL) {
                int centerY = y + height / 2;
                for (int[] spark : CRIT_SPARKS) {
                    int sparkX = centerX + spark[0] * scale / 2;
                    int sparkY = centerY + spark[1] * scale / 2;
                    int size = spark[2] * scale / 2;
                    graphics.fill(sparkX, sparkY, sparkX + size, sparkY + size, 0xFFFFF4D2);
                }
            }
        }

        private void texel(GuiGraphicsExtractor graphics, int originX, int originY, int column, int row, char shade, int clipBottom) {
            int scale = RedyCrosshairScreen.this.scale;
            int texelX = originX + column * scale;
            int texelY = originY + row * scale;
            if (texelY >= clipBottom) {
                return;
            }
            int texelColor = switch (shade) {
                case 'a' -> 0xFF6CC349;
                case 'b' -> 0xFF58A93C;
                case 'c' -> 0xFF49912F;
                default -> 0xFF101010;
            };
            graphics.fill(texelX, texelY, texelX + scale, Math.min(clipBottom, texelY + scale), texelColor);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }
    }
}
