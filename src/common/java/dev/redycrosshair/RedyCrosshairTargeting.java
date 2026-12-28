package dev.redycrosshair;

import com.mojang.blaze3d.platform.InputConstants;
import dev.redycrosshair.RedyCrosshairConfig.Option;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;

public final class RedyCrosshairTargeting {
    private enum CritState {
        READY("ready"),
        SPRINTING("sprinting"),
        EARLY("early"),
        NOT_FALLING("falling"),
        NOT_CHARGED("charge"),
        CLIMBING("climbing"),
        WATER("water"),
        BLIND("blind"),
        RIDING("riding"),
        BLOCKED("blocked");

        final Component message;

        CritState(String key) {
            message = Component.translatable("redycrosshair.coach." + key);
        }
    }

    private static final Component RELEASE_SPRINT = Component.translatable("redycrosshair.coach.release");
    private static final int COACH_TICKS = 20;
    private static CritState lastSwing;
    private static int swingTick;
    private static int attackerId;
    private static boolean toggleHeld;

    private RedyCrosshairTargeting() {
    }

    public static Entity attackableTarget(Minecraft minecraft) {
        Entity target = minecraft.crosshairPickEntity;
        return RedyCrosshairConfig.enabled() && accepts(minecraft.player, target) ? target : null;
    }

    private static boolean accepts(Player player, Entity target) {
        if (player == null || player.isSpectator() || target == null || target == player
            || !target.isAlive() || target.isSpectator() || !target.isAttackable()
            || target.skipAttackInteraction(player)) {
            return false;
        }
        if (Option.IGNORE_TEAM.on()) {
            var team = player.getTeam();
            if (team != null && team == target.getTeam()) {
                return false;
            }
        }
        if (Option.IGNORE_PETS.on() && (target instanceof TamableAnimal pet && pet.isTame()
            || CombatRules.tamedHorse(target))) {
            return false;
        }
        if (Option.IGNORE_STANDS.on() && target instanceof ArmorStand) {
            return false;
        }
        return switch (Option.TARGETS.get()) {
            case 1 -> target instanceof Player;
            case 2 -> target instanceof Player || target instanceof Enemy;
            case 3 -> target instanceof Mob;
            default -> true;
        };
    }

    public static boolean blocking(Entity target) {
        return target instanceof LivingEntity living && living.isBlocking()
            && living.getUseItem().getItem() instanceof ShieldItem;
    }

    public static boolean holdingWeapon(Minecraft minecraft) {
        var player = minecraft.player;
        return player != null && (weapon(player.getMainHandItem()) || weapon(player.getOffhandItem()));
    }

    private static boolean weapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
            || stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem
            || stack.getItem() instanceof TridentItem || CombatRules.heavyWeapon(stack));
    }

    public static float rangedCharge(Minecraft minecraft) {
        var player = minecraft.player;
        if (player == null || !player.isUsingItem()) {
            return -1.0F;
        }
        ItemStack stack = player.getUseItem();
        int ticks = Math.max(0, player.getTicksUsingItem());
        if (stack.getItem() instanceof BowItem) {
            return BowItem.getPowerForTime(ticks);
        }
        if (stack.getItem() instanceof CrossbowItem) {
            int duration = CrossbowItem.getChargeDuration(stack, player);
            return duration <= 0 ? 1.0F : Math.min(1.0F, (float)ticks / duration);
        }
        if (stack.getItem() instanceof TridentItem) {
            return Math.min(1.0F, (float)ticks / TridentItem.THROW_THRESHOLD_TIME);
        }
        return -1.0F;
    }

    public static boolean canCriticalHit(Minecraft minecraft, Entity target) {
        return minecraft.player != null && target instanceof LivingEntity
            && critState(minecraft.player) == CritState.READY;
    }

    private static CritState critState(Player player) {
        if (!CombatRules.charged(player)) {
            return CritState.NOT_CHARGED;
        }
        if (player.isPassenger()) {
            return CritState.RIDING;
        }
        if (player.isInWater()) {
            return CritState.WATER;
        }
        if (player.onClimbable()) {
            return CritState.CLIMBING;
        }
        if (player.hasEffect(MobEffects.BLINDNESS)) {
            return CritState.BLIND;
        }
        if (player.onGround()) {
            return CritState.NOT_FALLING;
        }
        if (player.fallDistance <= 0.0) {
            return CritState.EARLY;
        }
        return player.isSprinting() ? CritState.SPRINTING : CritState.READY;
    }

    public static void beforeAttack(Player player, Entity target) {
        lastSwing = null;
        if (!RedyCrosshairConfig.enabled() || !Option.COACH.on() || !(target instanceof LivingEntity)
            || !accepts(player, target)) {
            return;
        }
        lastSwing = blocking(target) ? CritState.BLOCKED : critState(player);
        swingTick = player.tickCount;
        attackerId = player.getId();
    }

    public static Component hint(Minecraft minecraft, Entity target) {
        var player = minecraft.player;
        if (!RedyCrosshairConfig.enabled() || player == null || player.isSpectator()) {
            lastSwing = null;
            return null;
        }
        if (Option.SPRINT_CUE.on() && target instanceof LivingEntity && player.isSprinting()
            && !player.isUsingItem() && !player.isHandsBusy() && !blocking(target)
            && !(player.getMainHandItem().getItem() instanceof BowItem)
            && !(player.getMainHandItem().getItem() instanceof CrossbowItem)
            && critState(player) == CritState.SPRINTING) {
            return RELEASE_SPRINT;
        }
        if (lastSwing != null && Option.COACH.on() && player.getId() == attackerId
            && player.tickCount >= swingTick && player.tickCount - swingTick < COACH_TICKS) {
            return lastSwing.message;
        }
        lastSwing = null;
        return null;
    }

    public static void keyEvent(Minecraft minecraft, int key, int action) {
        if (key <= 0 || key != Option.TOGGLE_KEY.get()) {
            return;
        }
        if (action == InputConstants.RELEASE) {
            toggleHeld = false;
        } else if (action == InputConstants.PRESS && !toggleHeld) {
            toggleHeld = true;
            if (minecraft.player != null && ScreenBridge.current(minecraft) == null) {
                lastSwing = null;
                RedyCrosshairConfig.setEnabled(!RedyCrosshairConfig.enabled());
                RedyCrosshairConfig.save();
            }
        }
    }
}
