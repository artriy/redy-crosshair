package dev.redycrosshair;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.EnumMap;

import static dev.redycrosshair.RedyCrosshairConfig.*;
import static dev.redycrosshair.SettingsControl.*;

public final class RedyCrosshairScreen extends SettingsGui {
    private final Screen parent;
    private final EnumMap<SettingsControl, AbstractWidget> widgets = new EnumMap<>(SettingsControl.class);
    private SettingsPanel panel;
    private Page page = Page.COLORS;
    private ColorPicker picker;
    private EditBox valueField;
    private int anchor;
    private boolean syncing;
    private boolean dirty;

    public RedyCrosshairScreen(Screen parent) {
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (panel != null) {
            panel.texture.close();
        }
        panel = new SettingsPanel(width, height, minecraft.getWindow().getGuiScale());
        panel.page = page;
        String draft = picker == null ? null : valueField.getValue();
        for (SettingsControl control : ALL) {
            int x = panel.x(control.x);
            int y = panel.y(control.y);
            int w = panel.x(control.x + control.width) - x;
            int h = panel.y(control.y + control.height) - y;
            if (control == VALUE) {
                valueField = new EditBox(font, x, y, w, h, VALUE.label()) {
                    @Override
                    public void setCursorPosition(int position) {
                        super.setCursorPosition(position);
                        dirty = true;
                    }

                    @Override
                    public void setHighlightPos(int position) {
                        super.setHighlightPos(position);
                        anchor = Math.clamp(position, 0, getValue().length());
                        dirty = true;
                    }
                };
                valueField.setBordered(false);
                valueField.setResponder(this::editValue);
                widgets.put(control, addWidget(valueField));
            } else {
                widgets.put(control, addWidget(Button.builder(control.label(), button -> activate(control))
                    .bounds(x, y, w, h).createNarration(defaultLabel -> narration(control)).build()));
            }
        }
        refresh();
        if (picker != null) {
            syncValue(draft);
            setFocused(valueField);
        }
    }

    private MutableComponent narration(SettingsControl control) {
        MutableComponent label = control.label();
        if (control.option != null) {
            return Component.translatable("redycrosshair.narration_row", label,
                panel.binding && control == TOGGLE_KEY ? Component.translatable("redycrosshair.capture") : control.valueLabel());
        }
        if (control.part != null) {
            MutableComponent color = colorName(control.part);
            if (control.inherits()) {
                color = Component.translatable("redycrosshair.inherit");
            } else if (partOn(control.part)) {
                color.append(" " + ColorPicker.hex(partRgb(control.part)));
            }
            return Component.translatable("redycrosshair.narration_row", label, color);
        }
        String row = switch (control) {
            case MASTER_ON, MASTER_OFF -> "title";
            case CRITICAL_ON, CRITICAL_OFF -> "critical";
            case SHIELD_ON, SHIELD_OFF -> "shield";
            case NEVER, ON_TARGET, ALWAYS -> "row.solid";
            case DEFAULT, TRUE_CENTER -> "row.position";
            default -> null;
        };
        if (row != null) {
            label = Component.translatable("redycrosshair.narration_row", Component.translatable("redycrosshair." + row), label);
        }
        if (control == BRIGHTNESS && picker != null) {
            label.append(" " + Math.round(picker.brightness * 100) + "%");
        }
        if (control == WHEEL && picker != null) {
            label.append(" " + picker.value());
        }
        boolean selected = control.tab() ? control.page == page : control.selected(editing());
        return selected ? Component.translatable("redycrosshair.narration_selected", label) : label;
    }

    private SettingsControl editing() {
        return picker == null ? null : picker.field;
    }

    private void refresh() {
        for (SettingsControl control : ALL) {
            AbstractWidget widget = widgets.get(control);
            boolean visible = control.visible(page, picker != null);
            show(widget, visible);
            widget.active = visible && control.available();
        }
        valueField.setEditable(picker != null);
        panel.refreshPreviews();
        dirty = true;
    }

    private void activate(SettingsControl control) {
        panel.status = null;
        panel.binding = false;
        if (control.tab()) {
            picker = null;
            panel.page = page = control.page;
            refresh();
            return;
        }
        if (control.option != null) {
            if (control == TOGGLE_KEY) {
                setDragging(false);
                panel.binding = true;
                setFocused(widgets.get(control));
            } else {
                adjust(control, 1);
            }
            refresh();
            return;
        }
        switch (control) {
            case CLOSE, DONE -> {
                returnTo(parent);
                return;
            }
            case MASTER_OFF, MASTER_ON -> {
                if (control == MASTER_OFF) {
                    picker = null;
                }
                setEnabled(control == MASTER_ON);
            }
            case CRITICAL_OFF, CRITICAL_ON -> {
                setCritColorEnabled(control == CRITICAL_ON);
                if (!critColorEnabled() && picker != null && picker.field.part.critical()) {
                    picker = null;
                }
            }
            case SHIELD_OFF, SHIELD_ON -> {
                Option.SHIELD.set(control == SHIELD_ON ? 1 : 0);
                if (!Option.SHIELD.on() && picker != null && picker.field.part.shield()) {
                    picker = null;
                }
            }
            case COPY -> {
                String preset = exportPreset();
                minecraft.keyboardHandler.setClipboard(preset);
                panel.status = preset.equals(minecraft.keyboardHandler.getClipboard()) ? "copied" : "copy.failed";
            }
            case PASTE -> panel.status = importPreset(minecraft.keyboardHandler.getClipboard()) ? "imported" : "import.failed";
            case NEVER, ON_TARGET, ALWAYS -> {
                setDisableBlending(control != NEVER);
                if (control != NEVER) {
                    setDisableBlendingOnlyWhileRedy(control == ON_TARGET);
                }
            }
            case DEFAULT, TRUE_CENTER -> setTrueCenter(control == TRUE_CENTER);
            case BACK -> {
                closePicker();
                return;
            }
            case TARGET_CROSSHAIR, TARGET_BRACKETS, CRITICAL_CROSSHAIR, CRITICAL_BRACKETS,
                 NORMAL_COLOR, SHIELD_CROSSHAIR, SHIELD_BRACKETS, READY_COLOR -> {
                if (editing() == control) {
                    closePicker();
                    return;
                }
                picker = new ColorPicker(control);
                refresh();
                syncValue(picker.value());
                if (minecraft.getLastInputType().isKeyboard()) {
                    selectValue();
                }
                return;
            }
            case FORMAT -> {
                picker.rgbMode = !picker.rgbMode;
                picker.valid = true;
                syncValue(picker.value());
                selectValue();
                return;
            }
            case RESET -> picker.choose(picker.field.part.defaultOn(), picker.field.part.defaultRgb());
            case OFF -> picker.choose(false, partRgb(picker.field.part));
            case WHEEL -> picker.wheel(0, 0);
            case BRIGHTNESS -> {
                picker.brightness = 1;
                picker.commitHsv();
            }
            case RED, ORANGE, YELLOW, GREEN, AQUA, BLUE, PINK, WHITE -> picker.choose(true, control.rgb);
        }
        if (picker != null) {
            syncValue(picker.value());
        }
        refresh();
    }

    private void adjust(SettingsControl control, int direction) {
        Option option = control.option;
        int next = option.get() + direction;
        if (control.slider()) {
            next = Math.clamp(next, option.min, option.max);
        } else {
            next = Math.floorMod(next, option.max + 1);
        }
        option.set(next);
    }

    private void selectValue() {
        setFocused(valueField);
        valueField.moveCursorToEnd(false);
        valueField.setHighlightPos(0);
    }

    private void syncValue(String text) {
        syncing = true;
        valueField.setMaxLength(picker.rgbMode ? 13 : 7);
        valueField.setMessage(picker.rgbMode ? Component.translatable("redycrosshair.rgb") : VALUE.label());
        valueField.setValue(text);
        syncing = false;
        dirty = true;
    }

    private void editValue(String text) {
        if (!syncing && picker != null) {
            picker.edit(text);
            panel.refreshPreviews();
            dirty = true;
        }
    }

    @Override
    public void setFocused(GuiEventListener listener) {
        if (listener instanceof AbstractWidget widget && !widget.isActive()) {
            return;
        }
        if (panel != null && listener != widgets.get(TOGGLE_KEY)) {
            panel.binding = false;
        }
        if (picker != null && valueField != null && valueField.isFocused() && listener != valueField) {
            if (listener == widgets.get(FORMAT) && !minecraft.getLastInputType().isKeyboard()) {
                return;
            }
            picker.valid = true;
            syncValue(picker.value());
        }
        super.setFocused(listener);
        dirty = true;
    }

    @Override
    protected boolean pickerKey(int key) {
        if (panel.binding) {
            if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE) {
                Option.TOGGLE_KEY.set(-1);
            } else if (key > 0 && key <= Option.TOGGLE_KEY.max) {
                Option.TOGGLE_KEY.set(key);
            } else {
                return true;
            }
            panel.binding = false;
            refresh();
            return true;
        }
        if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
            for (SettingsControl control : ALL) {
                if (control.option != null && control != TOGGLE_KEY && widgets.get(control) == getFocused()) {
                    panel.status = null;
                    adjust(control, key == InputConstants.KEY_LEFT ? -1 : 1);
                    refresh();
                    return true;
                }
            }
        }
        if (picker == null) {
            return false;
        }
        if (valueField.isFocused() && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER)) {
            if (picker.valid) {
                picker.choose(true, partRgb(picker.field.part));
                closePicker();
            }
            return true;
        }
        int step = switch (key) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_DOWN -> -1;
            case InputConstants.KEY_RIGHT, InputConstants.KEY_UP -> 1;
            default -> 0;
        };
        if (step == 0) {
            return false;
        }
        if (getFocused() == widgets.get(BRIGHTNESS)) {
            picker.brightness += step * 0.01F;
        } else if (getFocused() == widgets.get(WHEEL)) {
            if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
                picker.hue += step / 360.0F;
            } else {
                picker.saturation += step * 0.01F;
            }
        } else {
            return false;
        }
        picker.commitHsv();
        colorChanged();
        return true;
    }

    @Override
    protected boolean pickerPointer(double x, double y, boolean drag, boolean extend, boolean selectAll) {
        GuiEventListener widget = drag ? getFocused() : getChildAt(x, y).orElse(null);
        if (widget instanceof AbstractWidget button && button.isActive()) {
            for (SettingsControl control : ALL) {
                if (!drag && control.option != null && control.option.max == 1 && widgets.get(control) == button) {
                    setFocused(button);
                    panel.status = null;
                    control.option.set(x < button.getX() + button.getWidth() / 2.0 ? 0 : 1);
                    refresh();
                    return true;
                }
                if (control.slider() && widgets.get(control) == button) {
                    if (!drag) {
                        setFocused(button);
                        setDragging(true);
                    }
                    Option option = control.option;
                    double width = button.getWidth() * (control.width - 72.0) / control.width;
                    double ratio = Math.clamp((x - button.getX()) / width, 0, 1);
                    option.set(option.min + (int)Math.round(ratio * (option.max - option.min)));
                    refresh();
                    return true;
                }
            }
        }
        if (picker == null) {
            return false;
        }
        AbstractWidget wheel = widgets.get(WHEEL);
        AbstractWidget slider = widgets.get(BRIGHTNESS);
        if (widget != valueField && widget != wheel && widget != slider) {
            return false;
        }
        if (!drag) {
            boolean firstClick = !valueField.isFocused();
            setFocused(widget);
            setDragging(true);
            if (widget == valueField && (firstClick || selectAll)) {
                valueField.moveCursorToEnd(false);
                valueField.setHighlightPos(0);
                return true;
            }
        }
        if (widget == valueField) {
            valueField.moveCursorTo(SettingsArtwork.caretAt((x - valueField.getX()) / valueField.getWidth(), picker.rgbMode), extend);
            dirty = true;
            return true;
        }
        if (widget == wheel) {
            double dx = 2 * (x - wheel.getX()) / (wheel.getWidth() - 1) - 1;
            double dy = 2 * (y - wheel.getY()) / (wheel.getHeight() - 1) - 1;
            picker.wheel(dx, dy);
        } else {
            picker.brightness = (float)((x - slider.getX()) / (slider.getWidth() - 1));
            picker.commitHsv();
        }
        colorChanged();
        return true;
    }

    private void colorChanged() {
        syncValue(picker.value());
        panel.refreshPreviews();
    }

    private void closePicker() {
        AbstractWidget opener = widgets.get(picker.field);
        picker = null;
        refresh();
        setFocused(opener);
    }

    @Override
    public void onClose() {
        if (picker != null) {
            closePicker();
        } else {
            returnTo(parent);
        }
    }

    @Override
    public void removed() {
        if (panel != null) {
            panel.texture.close();
            panel = null;
        }
        RedyCrosshairConfig.save();
        super.removed();
    }

    @Override
    protected SettingsPanel preparePanel(int mouseX, int mouseY) {
        SettingsControl hovered = null;
        SettingsControl focused = null;
        boolean keyboard = minecraft.getLastInputType().isKeyboard();
        for (SettingsControl control : ALL) {
            AbstractWidget widget = widgets.get(control);
            if (widget.isActive() && widget.isMouseOver(mouseX, mouseY)) {
                hovered = control;
            }
            if (widget.isActive() && widget.isFocused() && (keyboard || control == VALUE)) {
                focused = control;
            }
        }
        if (dirty || panel.hovered != hovered || panel.focused != focused) {
            panel.hovered = hovered;
            panel.focused = focused;
            SettingsArtwork.paint(panel, picker, valueField.getValue(), valueField.getCursorPosition(), anchor);
            panel.texture.upload(panel.image);
            dirty = false;
        }
        return panel;
    }
}
