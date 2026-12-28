package dev.redycrosshair;

import dev.redycrosshair.RedyCrosshairConfig.Part;

enum CrosshairLook {
    NORMAL(Part.NORMAL, null),
    TARGET(Part.CROSSHAIR, Part.BRACKETS),
    CRITICAL(Part.CRIT_CROSSHAIR, Part.CRIT_BRACKETS),
    BLOCKING(Part.SHIELD_CROSSHAIR, Part.SHIELD_BRACKETS),
    RECHARGING(Part.CROSSHAIR, Part.BRACKETS),
    READY(Part.CROSSHAIR, Part.BRACKETS);

    final Part crosshair;
    final Part brackets;

    CrosshairLook(Part crosshair, Part brackets) {
        this.crosshair = crosshair;
        this.brackets = brackets;
    }
}
