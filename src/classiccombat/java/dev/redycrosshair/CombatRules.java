package dev.redycrosshair;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;

final class CombatRules {
    private CombatRules() {
    }

    static boolean charged(Player player) {
        return player.getAttackStrengthScale(0.5F) > 0.9F;
    }

    static boolean heavyWeapon(ItemStack stack) {
        return stack.getItem() instanceof MaceItem;
    }

    static boolean tamedHorse(Entity entity) {
        return entity instanceof AbstractHorse horse && horse.isTamed();
    }
}
