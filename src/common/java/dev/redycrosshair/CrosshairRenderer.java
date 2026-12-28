package dev.redycrosshair;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import static dev.redycrosshair.CrosshairLook.*;
import static dev.redycrosshair.RedyCrosshairConfig.*;
import static dev.redycrosshair.RedyCrosshairConfig.Option.*;
import static dev.redycrosshair.RedyCrosshairTargeting.*;

public final class CrosshairRenderer {
    private static final int BAR = 1;
    private static final int RING = 2;
    private static final int CORNERS = 3;
    private static final int HIDDEN = 4;
    private static final int[] ARC_X = {0, 1, 2, 3, 4, 5, 6, 6, 7, 7};
    private static final int[] ARC_Y = {-7, -7, -7, -6, -6, -5, -4, -3, -2, -1};

    private CrosshairRenderer() {
    }

    private static boolean hidden(Minecraft client) {
        return ((HIDE_CONTAINERS.on() || SMART_VISIBILITY.on()) && ScreenBridge.current(client) instanceof AbstractContainerScreen<?>)
            || (SCENE.get() == 4 && ScreenBridge.current(client) instanceof RedyCrosshairScreen);
    }

    private static boolean customizeBar() {
        return MATCH_COLOR.on() || SOLID_INDICATOR.on() || INDICATOR_OPACITY.get() != 100;
    }

    public static boolean replaceIndicator(Minecraft client) {
        return enabled() && (INDICATOR.get() != 0 || customizeBar() || hidden(client)
            || RANGED.on() && client.player != null && rangedCharge(client) >= 0);
    }

    public static void hud(CrosshairCanvas canvas, Minecraft client, int x, int y, int size) {
        if (hidden(client) || client.player == null) {
            return;
        }
        Entity target = attackableTarget(client);
        float ranged = RANGED.on() ? rangedCharge(client) : -1;
        int style = INDICATOR.get();
        if (style == 0 && customizeBar() && client.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR) {
            style = BAR;
        }
        float charge = ranged >= 0 ? ranged : client.player.getAttackStrengthScale(0);
        CrosshairLook look = NORMAL;
        if (target != null && ranged < 0) {
            if (SHIELD.on() && blocking(target)) {
                look = BLOCKING;
            } else if (critColorEnabled() && canCriticalHit(client, target)) {
                look = CRITICAL;
            } else {
                look = charge >= 1 ? READY : TARGET;
            }
        }
        boolean idle = SMART_VISIBILITY.on() && target == null && ranged < 0 && !holdingWeapon(client);
        int below = draw(canvas, x, y, size, look, idle, charge, style, ranged >= 0);
        if (COACH.on() || SPRINT_CUE.on()) {
            Component message = hint(client, target);
            if (message != null) {
                canvas.text(message, x + size / 2, below + 3);
            }
        }
    }

    private static CrosshairLook previewLook(CrosshairLook look) {
        return look == CRITICAL && !critColorEnabled() || look == BLOCKING && !SHIELD.on() ? TARGET : look;
    }

    private static int previewStyle() {
        return INDICATOR.get() == 0 && customizeBar() ? BAR : INDICATOR.get();
    }

    private static float previewCharge(CrosshairLook look) {
        return look == RECHARGING ? 0.2F : look == TARGET ? 0.65F : 1;
    }

    static int previewSize(int base, int limit, CrosshairLook[] looks) {
        if (!enabled()) {
            return base;
        }
        int style = previewStyle();
        boolean moving = style == CORNERS && INDICATOR_OPACITY.get() > 0;
        boolean brackets = moving;
        float minCharge = 1;
        for (CrosshairLook sample : looks) {
            CrosshairLook look = previewLook(sample);
            minCharge = Math.min(minCharge, previewCharge(look));
            brackets |= look.brackets != null && partOn(look.brackets);
        }
        while (base > 1) {
            int size = scaledSize(base);
            int unit = Math.max(1, Math.round(base / 15f));
            int radius = size / 2;
            if (brackets && BRACKET_OPACITY.get() > 0) {
                int outer = cornerRadius(base, size, cornerLength(size, unit), moving ? minCharge : 1);
                radius = Math.max(radius, outer + unit);
            }
            int extent = radius + (OUTLINE.on() ? unit : 0);
            if (INDICATOR_OPACITY.get() > 0) {
                if (style == BAR) {
                    extent = radius + 4 * unit;
                } else if (style == RING) {
                    extent = Math.max(7 * unit, radius + unit) + (unit + 1) / 2;
                }
            }
            if (extent <= limit) {
                break;
            }
            base--;
        }
        return base;
    }

    static void preview(CrosshairCanvas canvas, int x, int y, int size, CrosshairLook look) {
        if (!enabled()) {
            canvas.sprite(false, x, y, size, -1, false);
            return;
        }
        look = previewLook(look);
        draw(canvas, x, y, size, look, look == NORMAL && SMART_VISIBILITY.on(), previewCharge(look), previewStyle(), false);
    }

    private static int scaledSize(int base) {
        int size = Math.max(1, Math.round(base * SCALE.get() / 100f));
        return size + ((base - size) & 1);
    }

    private static int cornerLength(int size, int unit) {
        return Math.max(unit, Math.round(2f * size / 15 * BRACKET_SIZE.get() / 100));
    }

    private static int cornerRadius(int base, int size, int side, float charge) {
        return side + Math.max(0, Math.round((size + base * GAP.get()) / 15f)) + Math.round(base * (1 - charge) / 3f);
    }

    private static int draw(CrosshairCanvas canvas, int x, int y, int base, CrosshairLook look, boolean idle, float charge, int style, boolean ranged) {
        boolean solid = shouldDisableBlending(look != NORMAL);
        int opacity = OPACITY.get();
        if (idle) {
            opacity = opacity * IDLE_OPACITY.get() / 100;
        }
        int size = scaledSize(base);
        int left = x + (base - size) / 2;
        int top = y + (base - size) / 2;
        int centerX = x + base / 2;
        int centerY = y + base / 2;
        int unit = Math.max(1, Math.round(base / 15f));
        Part part = look == READY && partOn(Part.READY) ? Part.READY : look.crosshair;
        int rgb = partOn(part) ? partRgb(part) : 0xFFFFFF;
        if (opacity > 0) {
            if (OUTLINE.on()) {
                int black = color(0, opacity, true);
                canvas.sprite(false, left - unit, top, size, black, true);
                canvas.sprite(false, left + unit, top, size, black, true);
                canvas.sprite(false, left, top - unit, size, black, true);
                canvas.sprite(false, left, top + unit, size, black, true);
            }
            canvas.sprite(false, left, top, size, color(rgb, opacity, solid), solid);
        }
        boolean brackets = look.brackets != null && partOn(look.brackets);
        boolean moving = !ranged && style == CORNERS && (look != NORMAL || charge < 1);
        int radius = size / 2;
        int indicatorColor = MATCH_COLOR.on() ? rgb : 0xFFFFFF;
        boolean indicatorSolid = SOLID_INDICATOR.on() || MATCH_COLOR.on() && solid;
        int indicatorOpacity = INDICATOR_OPACITY.get();
        if (brackets || moving) {
            int tint = brackets ? partRgb(look.brackets) : indicatorColor;
            int alpha = BRACKET_OPACITY.get();
            if (moving) {
                alpha = alpha * indicatorOpacity / 100;
            }
            boolean fixed = brackets && !moving;
            boolean opaque = fixed ? solid : indicatorSolid || brackets && solid;
            if (alpha > 0) {
                int argb = color(tint, alpha, opaque);
                if (fixed && BRACKET_SIZE.get() == 100 && GAP.get() == 0) {
                    canvas.sprite(true, left, top, size, argb, opaque);
                } else {
                    int side = cornerLength(size, unit);
                    int outer = cornerRadius(base, size, side, moving ? charge : 1);
                    corners(canvas, centerX, centerY, outer, side, unit, argb, opaque);
                    radius = Math.max(radius, outer + unit);
                }
            }
        }
        int bottom = centerY + radius + 2 * unit;
        if (indicatorOpacity == 0 || !ranged && (style == 0 || style == HIDDEN || style == CORNERS || charge >= 1 && look == NORMAL)) {
            return bottom;
        }
        if (ranged && charge >= 1 && !MATCH_COLOR.on()) {
            indicatorColor = 0x55FF55;
            indicatorSolid = true;
        }
        int fill = color(indicatorColor, indicatorOpacity, indicatorSolid);
        int track = color(indicatorColor, Math.max(1, indicatorOpacity / 4), indicatorSolid);
        if (style == RING) {
            int r = Math.max(7 * unit, radius + unit);
            int count = Math.round(40 * charge);
            for (int i = 0; i < 40; i++) {
                int dx = Math.round(ARC_X[i % 10] * r / 7f);
                int dy = Math.round(ARC_Y[i % 10] * r / 7f);
                if (i >= 20) {
                    dx = -dx;
                    dy = -dy;
                }
                int px = i / 10 % 2 == 0 ? dx : -dy;
                int py = i / 10 % 2 == 0 ? dy : dx;
                canvas.rect(centerX + px - unit / 2, centerY + py - unit / 2, unit, unit, i < count ? fill : track, indicatorSolid);
            }
        } else {
            int length = 17 * unit;
            int filled = Math.round(length * charge);
            int start = centerX - length / 2;
            if (filled > 0) {
                canvas.rect(start, bottom, filled, 2 * unit, fill, indicatorSolid);
            }
            if (filled < length) {
                canvas.rect(start + filled, bottom, length - filled, 2 * unit, track, indicatorSolid);
            }
            bottom += 2 * unit;
        }
        return bottom;
    }

    private static void corners(CrosshairCanvas canvas, int x, int y, int radius, int length, int width, int argb, boolean solid) {
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dy = -1; dy <= 1; dy += 2) {
                int left = x + dx * radius - (dx > 0 ? length - 1 : 0);
                int top = y + dy * radius - (dy > 0 ? length - 1 : 0);
                canvas.rect(left, top + (dy > 0 ? length - width : 0), length, width, argb, solid);
                if (length > width) {
                    canvas.rect(left + (dx > 0 ? length - width : 0), top + (dy < 0 ? width : 0), width, length - width, argb, solid);
                }
            }
        }
    }

    private static int color(int rgb, int opacity, boolean solid) {
        if (solid) {
            return ((opacity * 255 + 50) / 100 << 24) | rgb;
        }
        if (opacity == 100) {
            return 0xFF000000 | rgb;
        }
        return 0xFF000000 | ((rgb >> 16) * opacity / 100 << 16)
            | ((rgb >> 8 & 255) * opacity / 100 << 8) | (rgb & 255) * opacity / 100;
    }
}
