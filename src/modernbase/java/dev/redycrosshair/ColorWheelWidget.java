package dev.redycrosshair;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

public final class ColorWheelWidget extends AbstractWidget {
    private static final int SAMPLE_SIZE = 2;
    private static final int VALUE_GAP = 5;
    private static final int VALUE_HEIGHT = 12;
    private static final int HANDLE_OVERHANG = 2;

    private final int diameter;
    private final IntConsumer onColorChanged;
    private float hue;
    private float saturation;
    private float value;
    private boolean draggingValue;

    public ColorWheelWidget(int x, int y, int diameter, int initialRgb, IntConsumer onColorChanged) {
        super(x, y, diameter, diameter + VALUE_GAP + VALUE_HEIGHT + HANDLE_OVERHANG, Component.translatable("redycrosshair.color_wheel"));
        this.diameter = diameter;
        this.onColorChanged = onColorChanged;
        setRgb(initialRgb);
    }

    public void setRgb(int rgb) {
        float[] hsv = ColorMath.rgbToHsv(rgb);
        this.hue = hsv[0];
        this.saturation = hsv[1];
        this.value = hsv[2];
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int radius = this.diameter / 2;
        float center = (this.diameter - 1) / 2.0F;
        for (int py = 0; py < this.diameter; py += SAMPLE_SIZE) {
            for (int px = 0; px < this.diameter; px += SAMPLE_SIZE) {
                float dx = px + SAMPLE_SIZE * 0.5F - center;
                float dy = py + SAMPLE_SIZE * 0.5F - center;
                float distance = (float)Math.sqrt(dx * dx + dy * dy);
                if (distance <= radius) {
                    float cellHue = (float)(Math.atan2(dy, dx) / (Math.PI * 2.0));
                    if (cellHue < 0.0F) {
                        cellHue += 1.0F;
                    }
                    float cellSaturation = Math.min(1.0F, distance / radius);
                    int color = 0xFF000000 | shade(ColorMath.hsvToRgb(cellHue, cellSaturation, 1.0F));
                    graphics.fill(getX() + px, getY() + py, getX() + px + SAMPLE_SIZE, getY() + py + SAMPLE_SIZE, color);
                }
            }
        }

        double angle = this.hue * Math.PI * 2.0;
        float selectionRadius = this.saturation * radius;
        int selectionX = Math.round(getX() + center + (float)Math.cos(angle) * selectionRadius);
        int selectionY = Math.round(getY() + center + (float)Math.sin(angle) * selectionRadius);
        graphics.outline(selectionX - 3, selectionY - 3, 7, 7, 0xFF000000);
        int marker = this.active ? 0xFFFFFFFF : 0xFF808080;
        graphics.outline(selectionX - 2, selectionY - 2, 5, 5, marker);

        int valueY = getY() + this.diameter + VALUE_GAP;
        for (int px = 0; px < this.diameter; px += SAMPLE_SIZE) {
            float cellValue = px / (float)(this.diameter - 1);
            int color = 0xFF000000 | shade(ColorMath.hsvToRgb(this.hue, this.saturation, cellValue));
            graphics.fill(Math.max(getX() + 1, getX() + px), valueY, Math.min(getX() + this.diameter - 1, getX() + px + SAMPLE_SIZE),
                valueY + VALUE_HEIGHT, color);
        }
        graphics.outline(getX(), valueY - 1, this.diameter, VALUE_HEIGHT + 2, 0xFF2C313A);
        int valueX = getX() + 1 + Math.round(this.value * (this.diameter - 3));
        graphics.fill(valueX - 1, valueY - 2, valueX + 2, valueY + VALUE_HEIGHT + 2, marker);
        handleCursor(graphics);
    }

    @Override
    public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
        return null;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.draggingValue = event.y() >= getY() + this.diameter + VALUE_GAP / 2.0;
        updateFromMouse(event.x(), event.y());
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        updateFromMouse(event.x(), event.y());
    }

    private void updateFromMouse(double mouseX, double mouseY) {
        if (this.draggingValue) {
            this.value = clamp((float)((mouseX - getX()) / (this.diameter - 1)));
        } else {
            float dx = (float)mouseX - (getX() + (this.diameter - 1) / 2.0F);
            float dy = (float)mouseY - (getY() + (this.diameter - 1) / 2.0F);
            this.hue = (float)(Math.atan2(dy, dx) / (Math.PI * 2.0));
            if (this.hue < 0.0F) {
                this.hue += 1.0F;
            }
            this.saturation = clamp((float)Math.sqrt(dx * dx + dy * dy) / (this.diameter / 2.0F));
        }
        notifyChanged();
    }

    private void notifyChanged() {
        this.onColorChanged.accept(ColorMath.hsvToRgb(this.hue, this.saturation, this.value));
    }

    private int shade(int rgb) {
        return this.active ? rgb : ColorMath.inactive(rgb);
    }

    private static float clamp(float input) {
        return Math.max(0.0F, Math.min(1.0F, input));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
