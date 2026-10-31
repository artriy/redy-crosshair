package dev.redycrosshair;

import dev.redycrosshair.RedyCrosshairConfig.Part;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RedyCrosshairScreen extends Screen {
    private static final int COLOR_WHEEL_SIZE = 92;
    private static final int PREVIEW_SIZE = 36;
    private static final int PREVIEW_Y = 35;

    private final Screen parent;
    private final List<AbstractWidget> optionWidgets = new ArrayList<>();
    private final boolean[] partOn = new boolean[Part.values().length];
    private final int[] partRgb = new int[Part.values().length];
    private boolean redyCrosshairEnabled;
    private boolean critColorEnabled;
    private Part editing = Part.CROSSHAIR;
    private boolean disableBlending;
    private boolean disableBlendingOnlyWhileRedy;
    private boolean updatingFields;
    private ColorWheelWidget wheel;
    private EditBox hexField;
    private EditBox redField;
    private EditBox greenField;
    private EditBox blueField;
    private Button editingButton;
    private Button partButton;
    private Button disableBlendingOnlyWhileRedyButton;
    private Button resetButton;

    public RedyCrosshairScreen(Screen parent) {
        super(Component.translatable("redycrosshair.title"));
        this.parent = parent;
        this.redyCrosshairEnabled = RedyCrosshairConfig.enabled();
        this.critColorEnabled = RedyCrosshairConfig.critColorEnabled();
        for (Part part : Part.values()) {
            this.partOn[part.ordinal()] = RedyCrosshairConfig.partOn(part);
            this.partRgb[part.ordinal()] = RedyCrosshairConfig.partRgb(part);
        }
        this.disableBlending = RedyCrosshairConfig.disableBlending();
        this.disableBlendingOnlyWhileRedy = RedyCrosshairConfig.disableBlendingOnlyWhileRedy();
    }

    @Override
    protected void init() {
        this.optionWidgets.clear();
        int wheelX = this.width / 2 - 129;
        int wheelY = 38;
        int rightX = this.width / 2 + 10;

        this.wheel = addOptionWidget(new ColorWheelWidget(wheelX, wheelY, COLOR_WHEEL_SIZE, selectedColor(), this::setColorFromWheel));
        this.hexField = addOptionWidget(new EditBox(this.font, rightX, 49, 78, 20, Component.translatable("redycrosshair.hex")));
        this.redField = addOptionWidget(new EditBox(this.font, rightX, 88, 36, 20, Component.translatable("redycrosshair.red")));
        this.greenField = addOptionWidget(new EditBox(this.font, rightX + 42, 88, 36, 20, Component.translatable("redycrosshair.green")));
        this.blueField = addOptionWidget(new EditBox(this.font, rightX + 84, 88, 36, 20, Component.translatable("redycrosshair.blue")));

        this.hexField.setMaxLength(7);
        this.redField.setMaxLength(3);
        this.greenField.setMaxLength(3);
        this.blueField.setMaxLength(3);
        this.hexField.setResponder(this::onHexChanged);
        this.redField.setResponder(ignored -> onRgbChanged());
        this.greenField.setResponder(ignored -> onRgbChanged());
        this.blueField.setResponder(ignored -> onRgbChanged());
        syncAllFields();
        this.editingButton = addOptionWidget(Button.builder(editingLabel(), this::cycleEditing)
            .bounds(rightX, 111, 120, 16).build());

        int optionRowZeroY = this.height - 89;
        int optionRowOneY = this.height - 68;
        int optionRowTwoY = this.height - 47;
        this.partButton = addOptionWidget(Button.builder(partLabel(), this::togglePart)
            .bounds(this.width / 2 - 145, optionRowZeroY, 142, 18).build());
        addOptionWidget(Button.builder(toggleLabel("redycrosshair.crit_color", this.critColorEnabled), this::toggleCritColor)
            .bounds(this.width / 2 + 3, optionRowZeroY, 142, 18).build());
        addOptionWidget(Button.builder(toggleLabel("redycrosshair.disable_blending", this.disableBlending), this::toggleDisableBlending)
            .bounds(this.width / 2 + 3, optionRowOneY, 142, 18).build());
        this.disableBlendingOnlyWhileRedyButton = addOptionWidget(Button.builder(
            toggleLabel("redycrosshair.disable_blending_only_while_redy", this.disableBlendingOnlyWhileRedy),
            this::toggleDisableBlendingOnlyWhileRedy
        ).bounds(this.width / 2 + 13, optionRowTwoY, 132, 18).build());

        int buttonY = this.height - 24;
        int masterWidth = 100;
        int masterX = this.width - masterWidth - 2;
        int actionWidth = Math.min(100, (masterX - 24) / 3);
        int actionGroupWidth = actionWidth * 3 + 8;
        int actionX = Math.max(2, (masterX - actionGroupWidth) / 2);
        this.resetButton = addOptionWidget(Button.builder(Component.translatable("redycrosshair.reset"), button -> resetSelectedColor())
            .bounds(actionX, buttonY, actionWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("redycrosshair.save"), button -> saveAndClose())
            .bounds(actionX + actionWidth + 4, buttonY, actionWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
            .bounds(actionX + (actionWidth + 4) * 2, buttonY, actionWidth, 20).build());
        addRenderableWidget(Button.builder(toggleLabel("redycrosshair.enabled", this.redyCrosshairEnabled), this::toggleEnabled)
            .bounds(masterX, buttonY, masterWidth, 20).build());
        updateOptionStates();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int rightX = this.width / 2 + 10;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
        if (this.redyCrosshairEnabled) {
            int previewX = rightX + 84;
            graphics.drawString(this.font, Component.translatable("redycrosshair.hex"), rightX, 36, 0xFFA0A0A0);
            graphics.drawString(this.font, Component.translatable("redycrosshair.red"), rightX, 75, 0xFFFF8080);
            graphics.drawString(this.font, Component.translatable("redycrosshair.green"), rightX + 42, 75, 0xFF80FF80);
            graphics.drawString(this.font, Component.translatable("redycrosshair.blue"), rightX + 84, 75, 0xFF8080FF);
            int selectedColor = selectedColor();
            graphics.fill(rightX, 130, rightX + 120, 147, 0xFF000000 | selectedColor);
            drawOutline(graphics, rightX - 1, 129, 122, 19, 0xFFFFFFFF);
            graphics.drawCenteredString(this.font, String.format(Locale.ROOT, "#%06X", selectedColor), rightX + 60, 134, contrastColor(selectedColor));
            graphics.drawCenteredString(
                this.font,
                Component.translatable("redycrosshair.preview"),
                previewX + PREVIEW_SIZE / 2,
                24,
                0xFFA0A0A0
            );
            RedyCrosshairPreview.render(graphics, previewX, PREVIEW_Y, previewLook());
        }
    }

    private CrosshairLook previewLook() {
        boolean critical = this.editing.critical() && this.critColorEnabled;
        Part crosshair = Part.of(critical, false);
        Part brackets = Part.of(critical, true);
        int crosshairArgb = this.partOn[crosshair.ordinal()] ? 0xFF000000 | this.partRgb[crosshair.ordinal()] : -1;
        return new CrosshairLook(crosshairArgb, this.partOn[brackets.ordinal()], 0xFF000000 | this.partRgb[brackets.ordinal()],
            this.disableBlending);
    }

    private void onHexChanged(String text) {
        if (this.updatingFields) {
            return;
        }
        Integer parsed = RedyCrosshairConfig.parseHex(text);
        if (parsed != null) {
            setSelectedColorValue(parsed);
            this.wheel.setRgb(selectedColor());
            syncRgbFields();
        }
    }

    private void onRgbChanged() {
        if (this.updatingFields) {
            return;
        }
        Integer red = parseChannel(this.redField.getValue());
        Integer green = parseChannel(this.greenField.getValue());
        Integer blue = parseChannel(this.blueField.getValue());
        if (red != null && green != null && blue != null) {
            setSelectedColorValue((red << 16) | (green << 8) | blue);
            this.wheel.setRgb(selectedColor());
            syncHexField();
        }
    }

    private void setColorFromWheel(int rgb) {
        setSelectedColorValue(rgb);
        syncAllFields();
    }

    private void resetSelectedColor() {
        setSelectedColorValue(this.editing.defaultRgb());
        this.wheel.setRgb(selectedColor());
        syncAllFields();
    }

    private int selectedColor() {
        return this.partRgb[this.editing.ordinal()];
    }

    private void setSelectedColorValue(int rgb) {
        this.partRgb[this.editing.ordinal()] = rgb & 0xFFFFFF;
    }

    private void syncAllFields() {
        this.updatingFields = true;
        int selectedColor = selectedColor();
        this.hexField.setValue(String.format(Locale.ROOT, "#%06X", selectedColor));
        this.redField.setValue(Integer.toString((selectedColor >> 16) & 0xFF));
        this.greenField.setValue(Integer.toString((selectedColor >> 8) & 0xFF));
        this.blueField.setValue(Integer.toString(selectedColor & 0xFF));
        this.updatingFields = false;
    }

    private void syncHexField() {
        this.updatingFields = true;
        this.hexField.setValue(String.format(Locale.ROOT, "#%06X", selectedColor()));
        this.updatingFields = false;
    }

    private void syncRgbFields() {
        this.updatingFields = true;
        int selectedColor = selectedColor();
        this.redField.setValue(Integer.toString((selectedColor >> 16) & 0xFF));
        this.greenField.setValue(Integer.toString((selectedColor >> 8) & 0xFF));
        this.blueField.setValue(Integer.toString(selectedColor & 0xFF));
        this.updatingFields = false;
    }

    private void saveAndClose() {
        RedyCrosshairConfig.setEnabled(this.redyCrosshairEnabled);
        RedyCrosshairConfig.setCritColorEnabled(this.critColorEnabled);
        for (Part part : Part.values()) {
            RedyCrosshairConfig.setPart(part, this.partOn[part.ordinal()], this.partRgb[part.ordinal()]);
        }
        RedyCrosshairConfig.setDisableBlending(this.disableBlending);
        RedyCrosshairConfig.setDisableBlendingOnlyWhileRedy(this.disableBlendingOnlyWhileRedy);
        RedyCrosshairConfig.save();
        onClose();
    }

    private void toggleEnabled(Button button) {
        this.redyCrosshairEnabled = !this.redyCrosshairEnabled;
        button.setMessage(toggleLabel("redycrosshair.enabled", this.redyCrosshairEnabled));
        updateOptionStates();
    }

    private void toggleCritColor(Button button) {
        this.critColorEnabled = !this.critColorEnabled;
        button.setMessage(toggleLabel("redycrosshair.crit_color", this.critColorEnabled));
        selectEditing(Part.of(this.critColorEnabled, this.editing.brackets()));
    }

    private void cycleEditing(Button button) {
        Part next = Part.values()[(this.editing.ordinal() + 1) % Part.values().length];
        selectEditing(next.critical() && !this.critColorEnabled ? Part.CROSSHAIR : next);
    }

    private void selectEditing(Part part) {
        this.editing = part;
        this.editingButton.setMessage(editingLabel());
        this.partButton.setMessage(partLabel());
        this.wheel.setRgb(selectedColor());
        syncAllFields();
        updateOptionStates();
    }

    private void togglePart(Button button) {
        this.partOn[this.editing.ordinal()] = !this.partOn[this.editing.ordinal()];
        button.setMessage(partLabel());
        updateOptionStates();
    }

    private Component editingLabel() {
        return Component.translatable("redycrosshair.editing", partName(this.editing));
    }

    private Component partLabel() {
        return Component.translatable("redycrosshair.part_toggle", partName(this.editing),
            Component.translatable(this.partOn[this.editing.ordinal()] ? "options.on" : "options.off"));
    }

    private static Component partName(Part part) {
        return Component.translatable("redycrosshair.part." + part.name().toLowerCase(Locale.ROOT));
    }

    private void updateOptionStates() {
        for (AbstractWidget widget : this.optionWidgets) {
            widget.visible = this.redyCrosshairEnabled;
        }
        boolean colorActive = this.redyCrosshairEnabled && this.partOn[this.editing.ordinal()];
        this.wheel.active = colorActive;
        this.hexField.active = colorActive;
        this.redField.active = colorActive;
        this.greenField.active = colorActive;
        this.blueField.active = colorActive;
        this.disableBlendingOnlyWhileRedyButton.active = this.redyCrosshairEnabled && this.disableBlending;
        this.resetButton.active = colorActive;
    }

    private void toggleDisableBlending(Button button) {
        this.disableBlending = !this.disableBlending;
        button.setMessage(toggleLabel("redycrosshair.disable_blending", this.disableBlending));
        updateOptionStates();
    }

    private void toggleDisableBlendingOnlyWhileRedy(Button button) {
        this.disableBlendingOnlyWhileRedy = !this.disableBlendingOnlyWhileRedy;
        button.setMessage(toggleLabel("redycrosshair.disable_blending_only_while_redy", this.disableBlendingOnlyWhileRedy));
    }

    private static Component toggleLabel(String key, boolean value) {
        return Component.translatable(key, Component.translatable(value ? "options.on" : "options.off"));
    }

    private <T extends AbstractWidget> T addOptionWidget(T widget) {
        this.optionWidgets.add(widget);
        return addRenderableWidget(widget);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    private static Integer parseChannel(String text) {
        try {
            int value = Integer.parseInt(text);
            return value >= 0 && value <= 255 ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static int contrastColor(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return red * 299 + green * 587 + blue * 114 > 140000 ? 0xFF000000 : 0xFFFFFFFF;
    }

    private static void drawOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }
}
