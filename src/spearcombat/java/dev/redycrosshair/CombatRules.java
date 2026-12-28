package dev.redycrosshair;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;

final class CombatRules {
    private CombatRules() {
    }

    static boolean charged(Player player) {
        ItemStack stack = player.getMainHandItem();
        return player.getAttackStrengthScale(0.5F) > 0.9F
            && !stack.has(DataComponents.PIERCING_WEAPON)
            && !player.cannotAttackWithItem(stack, 0);
    }

    static boolean heavyWeapon(ItemStack stack) {
        return stack.getItem() instanceof MaceItem || stack.has(DataComponents.PIERCING_WEAPON);
    }

    static boolean tamedHorse(Entity entity) {
        return entity instanceof AbstractHorse horse && horse.isTamed();
    }
}
