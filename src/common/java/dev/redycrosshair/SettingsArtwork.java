package dev.redycrosshair;

import dev.redycrosshair.RedyCrosshairConfig.Part;
import net.minecraft.network.chat.Component;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

import static dev.redycrosshair.RedyCrosshairConfig.critColorEnabled;
import static dev.redycrosshair.RedyCrosshairConfig.enabled;
import static dev.redycrosshair.RedyCrosshairConfig.partOn;
import static dev.redycrosshair.RedyCrosshairConfig.partRgb;
import static dev.redycrosshair.SettingsControl.*;

final class SettingsArtwork {
    private static final Color GROUND = new Color(0x0E0E0E);
    private static final Color SURFACE = new Color(0x191919);
    private static final Color GROUP = new Color(0x222222);
    private static final Color CONTROL = new Color(0x353535);
    private static final Color HOVER = new Color(0x4E4E4E);
    private static final Color SEPARATOR = new Color(0x383838);
    private static final Color DIVIDER = new Color(0x444444);
    private static final Color INK = new Color(0xFAFAF8);
    private static final Color SECONDARY = new Color(0xD4D4D2);
    private static final Color MUTED = new Color(0xBBBBB9);
    private static final Color DARK = new Color(0x151515);
    private static final Color WARNING = new Color(0xFF8181);
    private static final Font BODY = font("space-grotesk-450");
    private static final Font MEDIUM = font("space-grotesk-600");
    private static final Font BOLD = font("space-grotesk-700");
    private static final Font MONO = font("jetbrains-mono-450");
    private static final BufferedImage LOGO = image("icon");
    private static final BufferedImage[] SCENES = {image("settings/normal"), image("settings/target"), image("settings/critical")};
    private static final String[] MOMENTS = {"moment.normal", "moment.target", "moment.critical"};
    private static final BufferedImage COLOR_WHEEL = colorWheel();
    private final Graphics2D g;
    private final SettingsPanel panel;
    private final boolean compact;
    private final SettingsControl editing;

    private SettingsArtwork(SettingsPanel panel, SettingsControl editing) {
        this.panel = panel;
        this.editing = editing;
        this.compact = panel.image.getHeight() < 620;
        g = panel.image.createGraphics();
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, panel.image.getWidth(), panel.image.getHeight());
        g.setComposite(AlphaComposite.SrcOver);
        g.scale(panel.image.getWidth() / (double)SettingsPanel.WIDTH, panel.image.getHeight() / (double)SettingsPanel.HEIGHT);
        g.translate(-SettingsPanel.ORIGIN_X, -SettingsPanel.ORIGIN_Y);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    static void paint(SettingsPanel panel, ColorPicker picker, String value, int cursor, int anchor) {
        SettingsArtwork art = new SettingsArtwork(panel, picker == null ? null : picker.field);
        try {
            art.header();
            art.previews();
            art.colors();
            if (picker == null) {
                art.display();
            } else {
                art.picker(picker, value, cursor, anchor);
            }
            if (!enabled()) {
                art.box(190, 349, 820, 372, 0, new Color(25, 25, 25, 122));
            }
            art.footer(picker);
            art.focus();
        } finally {
            art.g.dispose();
        }
    }

    private void header() {
        box(166, 42, 868, 764, 13, GROUND);
        box(170, 46, 860, 756, 9, SURFACE);
        g.drawImage(LOGO, 185, 52, 64, 64, null);
        text(title("title"), 249, 84, BOLD, 27, INK, 540);
        segments(MASTER_OFF, MASTER_ON);
        close(CLOSE);
        box(198, 121, 804, 1, 0, DIVIDER);
    }

    private void previews() {
        for (int i = 0; i < SCENES.length; i++) {
            int x = 198 + i * 272;
            var card = round(x, 142, 260, 200, 8);
            g.setColor(GROUP);
            g.fill(card);
            g.setClip(card);
            g.drawImage(SCENES[i], x, 142, 260, 152, null);
            g.setClip(null);
            text(title(MOMENTS[i]), x + 14, 318, BOLD, compact ? 21 : 18, INK, 234);
            if (editing != null && i == (editing.part.critical() ? 2 : 1)) {
                outline(x - 3, 139, 266, 206, 10, INK, 2);
            }
        }
    }

    private void colors() {
        heading(title("target"), 198, 371, 390);
        heading(title("critical"), 608, 371, 276);
        text(title("target.hint"), 198, 396, BODY, compact ? 17 : 15, MUTED, 392);
        text(title(critColorEnabled() ? "critical.hint" : "critical.disabled"), 608, 396, BODY, compact ? 17 : 15, MUTED, 392);
        segments(CRITICAL_OFF, CRITICAL_ON);
        for (int x = 198; x <= 608; x += 410) {
            box(x, 418, 394, 112, 8, GROUP);
            box(x + 16, 473.5, 362, 1, 0, SEPARATOR);
            line(SECONDARY, 2.4f, x + 18, 446, x + 34, 446);
            line(SECONDARY, 2.4f, x + 26, 438, x + 26, 454);
            for (int dx = -1; dx <= 1; dx += 2) {
                for (int dy = -1; dy <= 1; dy += 2) {
                    line(SECONDARY, 2, x + 26 + 4 * dx, 502 + 9 * dy, x + 26 + 9 * dx, 502 + 9 * dy, x + 26 + 9 * dx, 502 + 4 * dy);
                }
            }
            text(title("row.crosshair"), x + 47, 446, BOLD, compact ? 19 : 17, INK, 98);
            text(title("row.brackets"), x + 47, 502, BOLD, compact ? 19 : 17, INK, 98);
        }
        field(TARGET_CROSSHAIR);
        field(TARGET_BRACKETS);
        field(CRITICAL_CROSSHAIR);
        field(CRITICAL_BRACKETS);
    }

    private void field(SettingsControl control) {
        int x = control.x;
        int y = control.y + 19;
        Part part = control.part;
        boolean open = editing == control;
        background(control, open || panel.hovered == control ? HOVER : CONTROL);
        if (part.critical() && !critColorEnabled() && !open) {
            text(title("inherit"), x + 14, y, MEDIUM, compact ? 19 : 16, SECONDARY, 172);
        } else {
            if (partOn(part)) {
                box(x + 12, y - 9, 18, 18, 4, new Color(partRgb(part)));
                if (!compact) {
                    aligned(ColorPicker.hex(partRgb(part)), x + 191, y, MONO, 13, MUTED, 72, 1);
                }
            } else {
                off(x + 21, y);
            }
            text(colorName(part).getString(), x + 40, y, MEDIUM, compact ? 19 : 16, INK, compact ? 145 : 85);
        }
        int sign = open ? -1 : 1;
        line(SECONDARY, 1.6f, x + 205, y - 2 * sign, x + 209.5, y + 2.5 * sign, x + 214, y - 2 * sign);
    }

    private void display() {
        heading(title("display"), 198, 556, 760);
        box(198, 580, 804, 132, 8, GROUP);
        box(214, 646, 772, 1, 0, SEPARATOR);
        text(title("row.solid"), 214, 603, BOLD, compact ? 20 : 17, INK, 420);
        text(title("row.position"), 214, 669, BOLD, compact ? 20 : 17, INK, 420);
        text(title("solid.hint"), 214, 624, BODY, compact ? 17 : 14.5f, MUTED, 423);
        text(title("position.hint"), 214, 690, BODY, compact ? 17 : 14.5f, MUTED, 423);
        segments(NEVER, ON_TARGET, ALWAYS);
        segments(DEFAULT, TRUE_CENTER);
    }

    private void segments(SettingsControl... choices) {
        SettingsControl first = choices[0];
        box(first.x, first.y, first.width * choices.length, first.height, 5, CONTROL);
        for (int i = 0; i < choices.length; i++) {
            SettingsControl c = choices[i];
            boolean chosen = c.selected(editing);
            double w = (first.width * choices.length - 6.0) / choices.length;
            double x = c.x + 3 - i * (6.0 / choices.length);
            if (chosen || panel.hovered == c) {
                box(x, c.y + 3, w, c.height - 6, 3.5, chosen ? INK : HOVER);
            }
            aligned(c.label().getString(), x + w / 2, c.y + c.height / 2, chosen ? BOLD : BODY,
                compact ? 18 : c.height == 34 ? 15 : 16, chosen ? DARK : SECONDARY, w - 9, 0.5);
        }
    }

    private void picker(ColorPicker picker, String value, int cursor, int anchor) {
        heading(editing.label().getString(), 198, 556, 645);
        if (panel.hovered == RESET) {
            background(RESET, CONTROL);
        }
        g.setColor(SECONDARY);
        g.setStroke(new BasicStroke(1.6f));
        g.drawArc(877, 549, 14, 14, 165, 315);
        line(SECONDARY, 1.6f, 878, 550, 878, 555, 883, 555);
        text(RESET.label().getString(), 902, 556, MEDIUM, compact ? 18 : 16, SECONDARY, 51);
        close(BACK);
        box(198, 580, 804, 132, 8, GROUP);
        box(347, 596, 1, 100, 0, SEPARATOR);
        box(496, 646, 490, 1, 0, SEPARATOR);
        wheel(picker);
        text(title("presets"), 371, 616, BOLD, compact ? 19 : 17, INK, 117);
        for (SettingsControl preset : PRESETS) {
            swatch(preset);
        }
        text(BRIGHTNESS.label().getString(), 371, 676, BOLD, compact ? 19 : 17, INK, 116);
        double x = BRIGHTNESS.x + picker.brightness * BRIGHTNESS.width;
        box(BRIGHTNESS.x, 674, BRIGHTNESS.width, 4, 2, DIVIDER);
        box(BRIGHTNESS.x, 674, x - BRIGHTNESS.x, 4, 2, INK);
        disk(x, 676, panel.hovered == BRIGHTNESS ? 10.5 : 9, INK);
        aligned(Math.round(picker.brightness * 100) + "%", 771, 676, MEDIUM, compact ? 18 : 16, INK, 57, 1);
        if (panel.hovered == FORMAT) {
            background(FORMAT, HOVER);
        }
        aligned(title(picker.rgbMode ? "rgb" : "hex"), 819, 676, BOLD, compact ? 18 : 17, INK, 43, 0.5);
        input(picker, value, cursor, anchor);
    }

    private void wheel(ColorPicker picker) {
        g.drawImage(COLOR_WHEEL, WHEEL.x, WHEEL.y, WHEEL.width, WHEEL.height, null);
        if (picker.brightness < 1) {
            disk(272, 646, 52, new Color(0f, 0f, 0f, (1 - picker.brightness) * 0.7f));
        }
        double angle = picker.hue * 2 * Math.PI;
        double x = 272 + 52 * picker.saturation * Math.cos(angle);
        double y = 646 + 52 * picker.saturation * Math.sin(angle);
        disk(x, y, 7.5, DARK);
        disk(x, y, 6.25, INK);
        disk(x, y, 4, new Color(partRgb(editing.part)));
    }

    private void swatch(SettingsControl c) {
        background(c, c == OFF ? CONTROL : new Color(c.rgb));
        if (c == OFF) {
            off(c.x + 17, c.y + 17);
        }
        boolean selected = c.selected(editing);
        if (selected || panel.hovered == c) {
            outline(c.x - 4, c.y - 4, 42, 42, 7, selected ? INK : MUTED, 2);
        }
        if (selected && c != OFF) {
            line(c == BLUE || c == RED ? INK : DARK, 2.2f, c.x + 12, 616, c.x + 16, 620, c.x + 23, 612);
        }
    }

    private void input(ColorPicker picker, String value, int cursor, int anchor) {
        background(VALUE, panel.hovered == VALUE ? HOVER : CONTROL);
        boolean rgb = picker.rgbMode;
        if (!rgb) {
            box(863, 668, 16, 16, 4, new Color(partRgb(editing.part)));
        }
        int x = VALUE.x + (rgb ? 9 : 41);
        float size = rgb ? 14 : 15;
        double advance = size * 0.6;
        if (panel.focused == VALUE) {
            if (cursor != anchor) {
                box(x + Math.min(cursor, anchor) * advance, 665, Math.abs(cursor - anchor) * advance, 22, 2, new Color(0x465D82));
            } else {
                box(x + cursor * advance, 666, 1.4, 20, 0, INK);
            }
        }
        text(value, x, 676, MONO, size, picker.valid ? INK : WARNING, rgb ? 116 : 85);
        if (!picker.valid) {
            outline(VALUE.x, VALUE.y, VALUE.width, VALUE.height, 5, WARNING, 1.5f);
        }
    }

    static int caretAt(double fraction, boolean rgb) {
        return (int)Math.round((fraction * VALUE.width - (rgb ? 9 : 41)) / (rgb ? 8.4 : 9));
    }

    private void footer(ColorPicker picker) {
        box(198, 729, 804, 1, 0, DIVIDER);
        line(MUTED, 1.4f, 199, 759, 209, 759, 213, 763, 213, 773, 199, 773, 199, 759);
        line(MUTED, 1.3f, 202, 759, 202, 764, 209, 764, 209, 759);
        line(MUTED, 1.3f, 202, 773, 202, 768, 210, 768, 210, 773);
        String hint = "saved";
        Color color = MUTED;
        if (picker != null && !picker.valid) {
            hint = picker.rgbMode ? "rgb.invalid" : "hex.invalid";
            color = WARNING;
        } else if (panel.hovered == FORMAT || panel.focused == FORMAT) {
            hint = "format";
        } else if (panel.hovered == WHEEL || panel.focused == WHEEL) {
            hint = "wheel.hint";
        } else if (!enabled()) {
            hint = "disabled";
        }
        text(title(hint), 225, 766, BODY, compact ? 18 : 15, color, 651);
        background(DONE, panel.hovered == DONE ? SECONDARY : INK);
        aligned(DONE.label().getString(), 950, 766, BOLD, compact ? 20 : 17, DARK, 92, 0.5);
    }

    private void focus() {
        SettingsControl c = panel.focused;
        if (c != null) {
            outline(c.x - 3, c.y - 3, c.width + 6, c.height + 6, c == WHEEL ? 55 : 7, INK, 1.5f);
        }
    }

    private void close(SettingsControl c) {
        if (c == panel.hovered) {
            background(c, CONTROL);
        }
        int x = c.x + c.width / 2;
        int y = c.y + c.height / 2;
        int r = c == CLOSE ? 8 : 7;
        line(SECONDARY, 1.6f, x - r, y - r, x + r, y + r);
        line(SECONDARY, 1.6f, x - r, y + r, x + r, y - r);
    }

    private void off(int x, int y) {
        g.setColor(MUTED);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Ellipse2D.Double(x - 8, y - 8, 16, 16));
        line(MUTED, 1.5f, x - 6, y + 6, x + 6, y - 6);
    }

    private void background(SettingsControl c, Color color) {
        box(c.x, c.y, c.width, c.height, 5, color);
    }

    private void disk(double x, double y, double radius, Color color) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    private void box(double x, double y, double w, double h, double r, Color color) {
        g.setColor(color);
        g.fill(round(x, y, w, h, r));
    }

    private void outline(int x, int y, int w, int h, int r, Color color, float stroke) {
        g.setStroke(new BasicStroke(stroke));
        g.setColor(color);
        g.draw(round(x, y, w, h, r));
    }

    private static RoundRectangle2D round(double x, double y, double w, double h, double radius) {
        return new RoundRectangle2D.Double(x, y, w, h, radius * 2, radius * 2);
    }

    private void line(Color color, float stroke, double x, double y, double... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(x, y);
        for (int i = 0; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        g.setColor(color);
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
    }

    private void heading(String text, int x, int y, int width) {
        text(text, x, y, BOLD, compact ? 23 : 21, INK, width);
    }

    private void text(String text, double x, double y, Font font, float size, Color color, double width) {
        aligned(text, x, y, font, size, color, width, 0);
    }

    private void aligned(String text, double x, double y, Font font, float size, Color color, double width, double align) {
        if (font.canDisplayUpTo(text) != -1) {
            font = new Font(Font.DIALOG, font == BOLD ? Font.BOLD : Font.PLAIN, 1);
        }
        Font face = font.deriveFont(size);
        var metrics = face.getStringBounds(text, g.getFontRenderContext());
        if (metrics.getWidth() > width) {
            face = font.deriveFont((float)(size * width / metrics.getWidth()));
            metrics = face.getStringBounds(text, g.getFontRenderContext());
        }
        g.setFont(face);
        g.setColor(color);
        g.drawString(text, (float)(x - metrics.getWidth() * align), (float)(y - metrics.getCenterY() - 0.5));
    }

    private static String title(String key) {
        return Component.translatable("redycrosshair." + key).getString();
    }

    private static InputStream asset(String name) {
        return Objects.requireNonNull(SettingsArtwork.class.getResourceAsStream("/assets/redycrosshair/" + name), name);
    }

    private static BufferedImage image(String name) {
        try (InputStream stream = asset(name + ".png")) {
            return ImageIO.read(stream);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load " + name, e);
        }
    }

    private static Font font(String name) {
        try (InputStream stream = asset("settings/" + name + ".ttf")) {
            return Font.createFont(Font.TRUETYPE_FONT, stream);
        } catch (IOException | FontFormatException e) {
            throw new IllegalStateException("Cannot load " + name, e);
        }
    }

    private static BufferedImage colorWheel() {
        BufferedImage wheel = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
                double dx = x - 127.5;
                double dy = y - 127.5;
                double radius = Math.hypot(dx, dy);
                if (radius <= 128) {
                    float hue = (float)(Math.atan2(dy, dx) / (2 * Math.PI));
                    wheel.setRGB(x, y, 0xFF000000 | ColorMath.hsvToRgb(hue, (float)(radius / 128), 1));
                }
            }
        }
        return wheel;
    }
}
