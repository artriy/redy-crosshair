package dev.redycrosshair.smoke;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

final class GameplayChecks {
    private static final int TARGET = 0xFFDA2741;
    private static final int CRITICAL = 0xFF297CE8;
    private static final int BRACKETS = 0xFF3FD07A;
    private static final String[] CONFIG_NAMES = {
        "Enabled", "CritColorEnabled", "DisableBlending", "DisableBlendingOnlyWhileRedy", "TrueCenter"
    };
    private static final String[] PART_NAMES = {"CROSSHAIR", "BRACKETS", "CRIT_CROSSHAIR", "CRIT_BRACKETS", "NORMAL", "READY", "SHIELD_CROSSHAIR", "SHIELD_BRACKETS"};
    private final Minecraft client;
    private final Class<?> config;
    private final Class<?> optionType;
    private final Method blocking;
    private final Method holdingWeapon;
    private final Method rangedCharge;
    private final Method hint;
    private final Method attackableTarget;
    private final Method canCriticalHit;
    private final Method extractCrosshair;
    private final Object crosshairPipeline;
    private final Object texturedPipeline;

    private GameplayChecks(Minecraft client, String minecraftVersion) throws ReflectiveOperationException {
        this.client = client;
        this.config = Class.forName("dev.redycrosshair.RedyCrosshairConfig");
        Class<?> targeting = Class.forName("dev.redycrosshair.RedyCrosshairTargeting");
        this.optionType = Class.forName("dev.redycrosshair.RedyCrosshairConfig$Option");
        this.blocking = targeting.getMethod("blocking", Entity.class);
        this.holdingWeapon = targeting.getMethod("holdingWeapon", Minecraft.class);
        this.rangedCharge = targeting.getMethod("rangedCharge", Minecraft.class);
        this.hint = targeting.getMethod("hint", Minecraft.class, Entity.class);
        this.attackableTarget = targeting.getMethod("attackableTarget", Minecraft.class);
        this.canCriticalHit = targeting.getMethod("canCriticalHit", Minecraft.class, Entity.class);
        boolean renderPearl = minecraftVersion.equals("26.3");
        Class<?> pipelines = Class.forName(renderPearl
            ? "net.minecraft.client.renderer.RenderPipelines" : "net.minecraft.client.gui.GuiPipeline");
        this.crosshairPipeline = pipelines.getField("CROSSHAIR").get(null);
        this.texturedPipeline = pipelines.getField(renderPearl ? "GUI_TEXTURED" : "TEXTURED").get(null);
        this.extractCrosshair = renderPearl
            ? Hud.class.getDeclaredMethod("extractCrosshair", GuiGraphicsExtractor.class, DeltaTracker.class)
            : Hud.class.getDeclaredMethod("extractCrosshair", GuiGraphicsExtractor.class);
        this.extractCrosshair.setAccessible(true);
    }

    static void run(Minecraft client, String minecraftVersion) throws Exception {
        if (!client.isSameThread() || client.player == null || client.level == null) {
            throw new IllegalStateException("Gameplay checks require the client thread and a loaded world");
        }
        new GameplayChecks(client, minecraftVersion).runCases();
    }

    private void runCases() throws Exception {
        var player = this.client.player;
        Object[] savedConfig = new Object[CONFIG_NAMES.length];
        for (int i = 0; i < CONFIG_NAMES.length; i++) {
            String name = CONFIG_NAMES[i];
            savedConfig[i] = this.config.getMethod(Character.toLowerCase(name.charAt(0)) + name.substring(1)).invoke(null);
        }
        Class<?> partType = Class.forName("dev.redycrosshair.RedyCrosshairConfig$Part");
        boolean[] savedPartOn = new boolean[PART_NAMES.length];
        int[] savedPartRgb = new int[PART_NAMES.length];
        for (int i = 0; i < PART_NAMES.length; i++) {
            savedPartOn[i] = (boolean)this.config.getMethod("partOn", partType).invoke(null, part(PART_NAMES[i]));
            savedPartRgb[i] = (int)this.config.getMethod("partRgb", partType).invoke(null, part(PART_NAMES[i]));
        }
        Object[] options = this.optionType.getEnumConstants();
        int[] savedOptions = new int[options.length];
        for (int i = 0; i < options.length; i++) {
            savedOptions[i] = (int)this.optionType.getMethod("get").invoke(options[i]);
        }
        Entity savedTarget = this.client.crosshairPickEntity;
        Vec3 savedPosition = player.position();
        Vec3 savedVelocity = player.getDeltaMovement();
        double savedFallDistance = player.fallDistance;
        boolean savedGround = player.onGround();
        boolean savedSprint = player.isSprinting();
        ItemStack savedHand = player.getMainHandItem();
        ItemStack savedOffhand = player.getOffhandItem();
        int savedTick = player.tickCount;
        Field usingHand = field(LocalPlayer.class, "usingItemHand");
        Object savedUsingHand = usingHand.get(player);
        CameraType savedCamera = this.client.options.getCameraType();
        AttackIndicatorStatus savedIndicator = this.client.options.attackIndicator().get();
        MobEffectInstance blindness = player.getEffect(MobEffects.BLINDNESS);
        MobEffectInstance savedBlindness = blindness == null ? null : new MobEffectInstance(blindness);
        Field cooldown = field(LivingEntity.class, "attackStrengthTicker");
        Method updateFluids = Entity.class.getDeclaredMethod("updateFluidInteraction");
        updateFluids.setAccessible(true);
        Field cachedBlock = field(Entity.class, "inBlockState");
        Field lastClimbable = field(LivingEntity.class, "lastClimbablePos");
        Field boardingCooldown = field(Entity.class, "boardingCooldown");
        Field handsBusy = field(LocalPlayer.class, "handsBusy");
        int savedCooldown = cooldown.getInt(player);
        Object savedCachedBlock = cachedBlock.get(player);
        Object savedLastClimbable = lastClimbable.get(player);
        int savedBoardingCooldown = boardingCooldown.getInt(player);
        boolean savedHandsBusy = handsBusy.getBoolean(player);
        var savedPose = player.getPose();
        PlayerInfo info = this.client.getConnection().getPlayerInfo(player.getUUID());
        require(info != null, "Missing local PlayerInfo");
        Method setMode = PlayerInfo.class.getDeclaredMethod("setGameMode", GameType.class);
        setMode.setAccessible(true);
        GameType savedMode = info.getGameMode();
        BlockPos probe = player.blockPosition().above(4);
        BlockState savedBlock = this.client.level.getBlockState(probe);
        require(!player.isPassenger(), "Test-world player unexpectedly mounted");
        require(!player.isUsingItem(), "Test-world player unexpectedly using an item");
        Zombie zombie = new Zombie(this.client.level);
        ItemEntity droppedItem = new ItemEntity(this.client.level, probe.getX(), probe.getY(), probe.getZ(), new ItemStack(Items.STICK));
        Interaction interaction = new Interaction(EntityTypes.INTERACTION, this.client.level);
        try {
            for (Object option : options) {
                this.optionType.getMethod("set", int.class).invoke(option, this.optionType.getField("defaultValue").getInt(option));
            }
            set("Enabled", true);
            part("NORMAL", false, 0xFFFFFF);
            part("READY", false, 0xFFFFFF);
            part("CROSSHAIR", true, TARGET);
            part("BRACKETS", false, TARGET);
            part("CRIT_CROSSHAIR", true, CRITICAL);
            part("CRIT_BRACKETS", false, CRITICAL);
            set("CritColorEnabled", false);
            set("DisableBlending", true);
            set("DisableBlendingOnlyWhileRedy", true);
            setMode.invoke(info, GameType.SURVIVAL);
            this.client.options.setCameraType(CameraType.FIRST_PERSON);
            this.client.options.attackIndicator().set(AttackIndicatorStatus.OFF);
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.setPos(probe.getX() + 0.5, probe.getY(), probe.getZ() + 0.5);
            this.client.level.setBlock(probe, Blocks.AIR.defaultBlockState(), 2);
            cachedBlock.set(player, null);
            player.removeEffect(MobEffects.BLINDNESS);
            updateFluids.invoke(player);
            player.setSprinting(false);
            player.setOnGround(false);
            player.fallDistance = 1.0;
            cooldown.setInt(player, 100);

            target(null, null, "no-target");
            target(zombie, zombie, "living-target");
            render("target-tint", texturedPipeline, TARGET);
            zombie.setHealth(0.0F);
            target(zombie, null, "dead-target");
            render("dead-white", crosshairPipeline, -1);
            zombie.setHealth(zombie.getMaxHealth());
            require(!droppedItem.isAttackable(), "ItemEntity fixture must be unattackable");
            target(droppedItem, null, "unattackable-target");
            require(interaction.skipAttackInteraction(player), "Interaction fixture must reject attacks");
            target(interaction, null, "skipped-interaction");
            target(zombie, zombie, "living-restored");
            set("Enabled", false);
            target(zombie, null, "disabled-target");
            render("disabled-white", crosshairPipeline, -1);
            set("Enabled", true);
            setMode.invoke(info, GameType.SPECTATOR);
            require(player.isSpectator(), "PlayerInfo did not make real player a spectator");
            target(zombie, null, "spectator-target");
            setMode.invoke(info, GameType.SURVIVAL);
            target(zombie, zombie, "survival-restored");
            System.out.println("REDY_GAMEPLAY_TARGET_OK cases=none,living,dead,unattackable,skip-interaction,disabled,spectator");

            critical(zombie, true, "falling-ready");
            critical(droppedItem, false, "nonliving");
            critical(null, false, "null-target");
            cooldown.setInt(player, 0);
            critical(zombie, false, "cooldown");
            cooldown.setInt(player, 100);
            player.fallDistance = 0.0;
            critical(zombie, false, "not-falling");
            player.fallDistance = 1.0;
            player.setOnGround(true);
            critical(zombie, false, "grounded");
            player.setOnGround(false);
            this.client.level.setBlock(probe, Blocks.LADDER.defaultBlockState(), 2);
            cachedBlock.set(player, null);
            require(player.onClimbable(), "Real ladder fixture is not climbable");
            critical(zombie, false, "climbing");
            cachedBlock.set(player, null);
            this.client.level.setBlock(probe, Blocks.WATER.defaultBlockState(), 2);
            updateFluids.invoke(player);
            require(player.isInWater(), "Real water fixture did not put player in water");
            player.fallDistance = 1.0;
            critical(zombie, false, "water");
            this.client.level.setBlock(probe, Blocks.AIR.defaultBlockState(), 2);
            updateFluids.invoke(player);
            critical(zombie, true, "back-out-of-water");
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
            require(player.hasEffect(MobEffects.BLINDNESS), "Blindness fixture was not applied");
            critical(zombie, false, "blindness");
            player.removeEffect(MobEffects.BLINDNESS);
            require(player.startRiding(zombie, true, true), "Real mount fixture was rejected");
            critical(zombie, false, "passenger");
            player.stopRiding();
            player.setPos(probe.getX() + 0.5, probe.getY(), probe.getZ() + 0.5);
            player.setSprinting(true);
            critical(zombie, false, "sprinting");
            player.setSprinting(false);
            critical(zombie, true, "prerequisites-restored");
            System.out.println("REDY_GAMEPLAY_CRIT_OK cases=ready,nonliving,null,cooldown,fall-distance,ground,ladder,water,blindness,passenger,sprint");

            render("crit-disabled-target-precedence", texturedPipeline, TARGET);
            set("CritColorEnabled", true);
            render("critical-precedence", texturedPipeline, CRITICAL);
            player.setSprinting(true);
            render("sprint-target-precedence", texturedPipeline, TARGET);
            player.setSprinting(false);
            ItemStack spear = new ItemStack(Items.WOODEN_SPEAR);
            require(spear.has(DataComponents.PIERCING_WEAPON), "Spear fixture lacks PIERCING_WEAPON");
            player.setItemSlot(EquipmentSlot.MAINHAND, spear);
            critical(zombie, false, "piercing-weapon");
            render("piercing-target-precedence", texturedPipeline, TARGET);
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            set("CritColorEnabled", false);
            part("BRACKETS", true, BRACKETS);
            render("target-crosshair-and-brackets", texturedPipeline, TARGET, BRACKETS);
            part("CROSSHAIR", false, TARGET);
            render("target-brackets-only", texturedPipeline, -1, BRACKETS);
            set("CritColorEnabled", true);
            render("critical-own-parts", texturedPipeline, CRITICAL);
            part("CRIT_CROSSHAIR", false, CRITICAL);
            part("CRIT_BRACKETS", true, CRITICAL);
            render("critical-brackets-only", texturedPipeline, -1, CRITICAL);
            set("Enabled", false);
            render("disabled-parts", crosshairPipeline, -1);
            set("Enabled", true);
            set("CritColorEnabled", false);
            part("CROSSHAIR", true, TARGET);
            part("BRACKETS", false, TARGET);
            set("DisableBlending", false);
            render("blending-enabled-target", crosshairPipeline, TARGET);
            set("DisableBlending", true);
            this.client.crosshairPickEntity = null;
            render("blending-inactive", crosshairPipeline, -1);
            set("DisableBlendingOnlyWhileRedy", false);
            render("blending-disabled-always", texturedPipeline, -1);
            set("Enabled", false);
            render("disabled-overrides-global-blending", crosshairPipeline, -1);
            set("TrueCenter", true);
            requireCenter("disabled-keeps-vanilla-position", render("disabled-keeps-vanilla-position", crosshairPipeline, -1), false);
            set("Enabled", true);
            requireCenter("true-center", render("true-center", texturedPipeline, -1), true);
            System.out.println("REDY_RENDER_EXTRACT_OK cases=tint,crit-disabled,critical,sprint,piercing,crosshair-and-brackets,brackets-only,critical-own-parts,critical-brackets-only,disabled,disabled-parts,blend-active,blend-inactive,blend-always,disabled-global-blend,disabled-vanilla-position,true-center");
            appearance(zombie, cooldown);
            filters(zombie);
            weapons(zombie);
            coach(zombie, cooldown);
            toggle();
        } finally {
            player.stopUsingItem();
            usingHand.set(player, savedUsingHand);
            player.tickCount = savedTick;
            player.setItemSlot(EquipmentSlot.OFFHAND, savedOffhand);
            player.stopRiding();
            this.client.level.setBlock(probe, savedBlock, 2);
            player.setPos(savedPosition);
            updateFluids.invoke(player);
            player.setDeltaMovement(savedVelocity);
            player.setPose(savedPose);
            player.setItemSlot(EquipmentSlot.MAINHAND, savedHand);
            player.setSprinting(savedSprint);
            player.setOnGround(savedGround);
            player.fallDistance = savedFallDistance;
            cooldown.setInt(player, savedCooldown);
            cachedBlock.set(player, savedCachedBlock);
            lastClimbable.set(player, savedLastClimbable);
            boardingCooldown.setInt(player, savedBoardingCooldown);
            handsBusy.setBoolean(player, savedHandsBusy);
            player.removeEffect(MobEffects.BLINDNESS);
            if (savedBlindness != null) {
                player.addEffect(savedBlindness);
            }
            setMode.invoke(info, savedMode);
            this.client.crosshairPickEntity = savedTarget;
            this.client.options.setCameraType(savedCamera);
            this.client.options.attackIndicator().set(savedIndicator);
            for (int i = 0; i < CONFIG_NAMES.length; i++) {
                set(CONFIG_NAMES[i], savedConfig[i]);
            }
            for (int i = 0; i < options.length; i++) {
                this.optionType.getMethod("set", int.class).invoke(options[i], savedOptions[i]);
            }
            for (int i = 0; i < PART_NAMES.length; i++) {
                part(PART_NAMES[i], savedPartOn[i], savedPartRgb[i]);
            }
        }
    }

    private void appearance(Zombie zombie, Field cooldown) throws ReflectiveOperationException {
        var player = client.player;
        part("NORMAL", true, 0x2456AC);
        option("SMART_VISIBILITY", 1);
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        render("idle dimming", texturedPipeline, 0x662456AC);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        render("weapon opacity", texturedPipeline, 0xFF2456AC);
        client.crosshairPickEntity = zombie;
        render("target opacity", texturedPipeline, TARGET);
        client.gui.setScreen(new InventoryScreen(player));
        try {
            require(blits().isEmpty(), "Smart visibility drew in inventory");
            option("SMART_VISIBILITY", 0);
            option("HIDE_CONTAINERS", 1);
            require(blits().isEmpty(), "Hide in inventories drew in inventory");
            option("HIDE_CONTAINERS", 0);
            require(!blits().isEmpty(), "Inventory crosshair stayed hidden");
        } finally {
            client.gui.setScreen(null);
        }
        client.crosshairPickEntity = zombie;
        option("SCALE", 140);
        option("OPACITY", 50);
        option("OUTLINE", 1);
        var outline = blits();
        require(outline.size() == 5 && outline.stream().allMatch(blit -> blit.x1() - blit.x0() == 21)
            && outline.stream().filter(blit -> blit.color() == 0x80000000).count() == 4
            && outline.stream().anyMatch(blit -> blit.color() == (TARGET & 0xFFFFFF | 0x80000000)), "Scaled translucent outline missing");
        option("SCALE", 100);
        option("OUTLINE", 0);
        option("OPACITY", 0);
        require(blits().isEmpty(), "Zero opacity drew a crosshair");
        option("OPACITY", 100);
        part("BRACKETS", true, BRACKETS);
        option("BRACKET_SIZE", 200);
        option("GAP", 4);
        option("BRACKET_OPACITY", 40);
        var corners = blits();
        require(corners.size() == 9 && corners.stream().filter(blit -> blit.color() == 0x663FD07A).count() == 8,
            "Independent corner alpha or gap missing");
        part("BRACKETS", false, BRACKETS);
        option("BRACKET_SIZE", 100);
        option("GAP", 0);
        option("BRACKET_OPACITY", 100);
        part("READY", true, 0x24FE31);
        cooldown.setInt(player, 100);
        render("charged", texturedPipeline, 0xFF24FE31);
        part("CRIT_CROSSHAIR", true, CRITICAL);
        part("CRIT_BRACKETS", false, CRITICAL);
        set("CritColorEnabled", true);
        render("crit before ready", texturedPipeline, CRITICAL);
        set("CritColorEnabled", false);
        client.options.attackIndicator().set(AttackIndicatorStatus.CROSSHAIR);
        cooldown.setInt(player, 1);
        option("INDICATOR", 4);
        render("hidden attack indicator", texturedPipeline, TARGET);
        set("Enabled", false);
        require(blits().size() > 1, "Disabled Redy hid the vanilla cooldown");
        set("Enabled", true);
        option("INDICATOR", 1);
        option("INDICATOR_OPACITY", 50);
        option("MATCH_COLOR", 1);
        var bar = blits();
        require(bar.size() == 3 && bar.stream().anyMatch(blit -> blit.color() == (TARGET & 0xFFFFFF | 0x80000000)),
            "Matched half-opacity bar or vanilla suppression failed");
        option("MATCH_COLOR", 0);
        option("SOLID_INDICATOR", 1);
        option("INDICATOR_OPACITY", 100);
        option("INDICATOR", 2);
        var ring = blits();
        require(ring.size() == 41 && ring.stream().allMatch(blit -> blit.pipeline() == texturedPipeline), "Solid cooldown ring failed");
        option("INDICATOR", 3);
        var start = blits();
        cooldown.setInt(player, 100);
        var end = blits();
        require(start.size() == 9 && end.size() == 9 && start.stream().skip(1).mapToInt(BlitRenderState::x0).min().orElseThrow()
            < end.stream().skip(1).mapToInt(BlitRenderState::x0).min().orElseThrow(), "Moving brackets did not close as attack charged");
        option("INDICATOR", 0);
        option("SOLID_INDICATOR", 0);
        part("NORMAL", false, 0xFFFFFF);
        part("READY", false, 0x55FF55);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        client.options.attackIndicator().set(AttackIndicatorStatus.OFF);
        System.out.println("REDY_HUD_FEATURES_OK cases=smart,containers,outline,scale,opacity,brackets,charged,crit,hidden,disabled,bar,ring,moving");
    }

    private void filters(Zombie zombie) throws ReflectiveOperationException {
        var player = this.client.player;
        var level = this.client.level;
        RemotePlayer opponent = new RemotePlayer(level, player.getGameProfile());
        Wolf wolf = new Wolf(EntityTypes.WOLF, level);
        ArmorStand stand = new ArmorStand(level, player.getX(), player.getY(), player.getZ());
        EndCrystal crystal = new EndCrystal(level, player.getX(), player.getY(), player.getZ());
        target(crystal, crystal, "all-includes-nonliving");
        target(player, null, "self");
        option("TARGETS", 1);
        target(opponent, opponent, "players-only");
        target(zombie, null, "players-exclude-mobs");
        option("TARGETS", 2);
        target(opponent, opponent, "players-and-hostiles-player");
        target(zombie, zombie, "players-and-hostiles-hostile");
        target(wolf, null, "players-and-hostiles-exclude-wild-pet");
        option("TARGETS", 3);
        target(opponent, null, "mobs-exclude-players");
        target(crystal, null, "mobs-exclude-nonliving");
        target(stand, null, "mobs-exclude-stands");
        target(wolf, wolf, "mobs-include-wild-pet");
        option("IGNORE_PETS", 1);
        target(wolf, wolf, "wild-pet");
        wolf.setTame(true, false);
        target(wolf, null, "tamed-pet");
        option("IGNORE_PETS", 0);
        target(wolf, wolf, "include-tamed-pet");
        option("TARGETS", 0);
        target(stand, stand, "include-stand");
        option("IGNORE_STANDS", 1);
        target(stand, null, "ignore-stand");
        option("IGNORE_STANDS", 0);
        var board = level.getScoreboard();
        require(board.getPlayerTeam("redy_test") == null, "Unexpected fixture team");
        var originalTeam = player.getTeam();
        var team = board.addPlayerTeam("redy_test");
        try {
            board.addPlayerToTeam(player.getScoreboardName(), team);
            option("IGNORE_TEAM", 1);
            target(zombie, zombie, "different-team");
            board.addPlayerToTeam(zombie.getScoreboardName(), team);
            target(zombie, null, "same-team");
            option("IGNORE_TEAM", 0);
            target(zombie, zombie, "include-teammates");
        } finally {
            board.removePlayerTeam(team);
            if (originalTeam != null) {
                board.addPlayerToTeam(player.getScoreboardName(), originalTeam);
            }
        }
        System.out.println("REDY_FILTERS_OK cases=all,players,hostiles,mobs,team,pets,stands");
    }

    private void weapons(Zombie zombie) throws ReflectiveOperationException {
        var player = this.client.player;
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
        require(!(boolean)this.holdingWeapon.invoke(null, this.client), "A stick isn't a weapon");
        for (var item : List.of(Items.IRON_SWORD, Items.IRON_AXE, Items.MACE, Items.WOODEN_SPEAR, Items.TRIDENT, Items.CROSSBOW)) {
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
            require((boolean)this.holdingWeapon.invoke(null, this.client), "Unrecognized weapon: " + item);
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.BOW));
        require((boolean)this.holdingWeapon.invoke(null, this.client), "Offhand bow was ignored");
        charge(-1.0F, "idle bow");
        player.startUsingItem(InteractionHand.OFF_HAND);
        charge(0.0F, "starting bow");
        useTicks(player, 10);
        charge(5.0F / 12.0F, "half-drawn bow");
        option("RANGED", 1);
        require(blits().size() == 3, "Drawing a bow did not show charge and track");
        useTicks(player, 30);
        charge(1.0F, "fully drawn bow");
        require(blits().stream().anyMatch(b -> b.color() == 0xFF55FF55), "Fully drawn bow missing ready bar");
        player.stopUsingItem();
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        player.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        useTicks(player, 10);
        charge(0.4F, "crossbow");
        require(blits().size() == 3, "Crossbow loading indicator missing");
        player.stopUsingItem();
        crossbow.enchant(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.QUICK_CHARGE), 3);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        useTicks(player, 10);
        charge(1.0F, "quick charge III");
        player.stopUsingItem();
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
        player.startUsingItem(InteractionHand.MAIN_HAND);
        useTicks(player, 5);
        charge(0.5F, "trident halfway");
        require(blits().size() == 3, "Trident charge indicator missing");
        useTicks(player, 10);
        charge(1.0F, "trident ready");
        player.stopUsingItem();
        charge(-1.0F, "released trident");
        option("RANGED", 0);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SHIELD));
        require(!(boolean)this.blocking.invoke(null, zombie), "Held shield counted as blocking");
        Method flag = LivingEntity.class.getDeclaredMethod("setLivingEntityFlag", int.class, boolean.class);
        flag.setAccessible(true);
        flag.invoke(zombie, 1, true);
        require(!(boolean)this.blocking.invoke(null, zombie), "Shield activation delay ignored");
        useTicks(zombie, 10);
        require((boolean)this.blocking.invoke(null, zombie), "Active shield not detected");
        this.client.crosshairPickEntity = zombie;
        option("SHIELD", 1);
        set("CritColorEnabled", true);
        part("SHIELD_CROSSHAIR", true, 0xF3AB21);
        part("SHIELD_BRACKETS", true, BRACKETS);
        render("blocking before crit", texturedPipeline, 0xFFF3AB21, BRACKETS);
        option("SHIELD", 0);
        set("CritColorEnabled", false);
        option("SPRINT_CUE", 1);
        player.setSprinting(true);
        hint(zombie, null);
        option("COACH", 1);
        player.attack(zombie);
        hint(null, "blocked");
        option("COACH", 0);
        hint(null, null);
        flag.invoke(zombie, 1, false);
        require(!(boolean)this.blocking.invoke(null, zombie), "Lowered shield still blocking");
        zombie.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        System.out.println("REDY_WEAPONS_OK cases=melee,offhand,bow,crossbow,quick-charge,trident,shield");
    }

    private void coach(Zombie zombie, Field cooldown) throws ReflectiveOperationException {
        var player = this.client.player;
        player.setSprinting(true);
        player.setOnGround(false);
        player.fallDistance = 1.0;
        cooldown.setInt(player, 100);
        option("SPRINT_CUE", 1);
        hint(zombie, "release");
        hint(null, null);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        hint(zombie, null);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
        player.startUsingItem(InteractionHand.MAIN_HAND);
        hint(zombie, null);
        player.stopUsingItem();
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.fallDistance = 0.0;
        hint(zombie, null);
        player.fallDistance = 1.0;
        cooldown.setInt(player, 0);
        hint(zombie, null);
        option("SPRINT_CUE", 0);
        cooldown.setInt(player, 100);
        hint(zombie, null);
        option("COACH", 1);
        player.attack(zombie);
        hint(null, "sprinting");
        player.setSprinting(false);
        player.attack(zombie);
        hint(null, "charge");
        cooldown.setInt(player, 100);
        player.fallDistance = 0.0;
        player.attack(zombie);
        hint(null, "early");
        cooldown.setInt(player, 100);
        player.setOnGround(true);
        player.attack(zombie);
        hint(null, "falling");
        cooldown.setInt(player, 100);
        player.setOnGround(false);
        player.fallDistance = 1.0;
        player.attack(zombie);
        hint(null, "ready");
        player.tickCount += 21;
        hint(null, null);
        option("TARGETS", 1);
        player.attack(zombie);
        hint(null, null);
        option("TARGETS", 0);
        option("COACH", 0);
        player.attack(zombie);
        hint(null, null);
        System.out.println("REDY_COACH_OK cases=release,shield,ranged,sprinting,charge,early,ground,ready,expiry,filters,disabled");
    }

    private void toggle() throws Exception {
        var file = FabricLoader.getInstance().getConfigDir().resolve("redycrosshair.properties");
        byte[] saved = Files.exists(file) ? Files.readAllBytes(file) : null;
        var keyboard = this.client.keyboardHandler;
        long window = this.client.getWindow().handle();
        var key = SmokeWidgets.keyEvent(InputConstants.KEY_F13);
        Method enabled = this.config.getMethod("enabled");
        try {
            keyboard.keyPress(window, InputConstants.PRESS, key);
            keyboard.keyPress(window, InputConstants.RELEASE, key);
            require((boolean)enabled.invoke(null), "Unbound key toggled Redy");
            option("TOGGLE_KEY", key.key());
            this.client.gui.setScreen(new OptionsScreen(null, this.client.options));
            try {
                keyboard.keyPress(window, InputConstants.PRESS, key);
                keyboard.keyPress(window, InputConstants.RELEASE, key);
                require((boolean)enabled.invoke(null), "Key toggled Redy inside a screen");
            } finally {
                this.client.gui.setScreen(null);
            }
            keyboard.keyPress(window, InputConstants.PRESS, key);
            require(!(boolean)enabled.invoke(null), "Toggle key did not disable Redy");
            keyboard.keyPress(window, InputConstants.REPEAT, key);
            require(!(boolean)enabled.invoke(null), "Held toggle key repeated");
            keyboard.keyPress(window, InputConstants.RELEASE, key);
            require(!(boolean)enabled.invoke(null), "Key release toggled Redy");
            set("Enabled", true);
            this.config.getMethod("load").invoke(null);
            require(!(boolean)enabled.invoke(null), "Toggle state was not persisted");
            keyboard.keyPress(window, InputConstants.PRESS, key);
            keyboard.keyPress(window, InputConstants.RELEASE, key);
            require((boolean)enabled.invoke(null), "Toggle key did not re-enable Redy");
        } finally {
            if (saved == null) {
                Files.deleteIfExists(file);
            } else {
                Files.write(file, saved);
            }
        }
        System.out.println("REDY_TOGGLE_OK cases=unbound,screen,press,repeat,release,persist,re-enable");
    }

    private void option(String name, int value) throws ReflectiveOperationException {
        this.optionType.getMethod("set", int.class).invoke(this.optionType.getField(name).get(null), value);
    }

    private static void useTicks(LivingEntity entity, int ticks) throws ReflectiveOperationException {
        field(LivingEntity.class, "useItemRemaining").setInt(entity, entity.getUseItem().getUseDuration(entity) - ticks);
    }

    private void charge(float expected, String name) throws ReflectiveOperationException {
        float actual = (float)this.rangedCharge.invoke(null, this.client);
        require(Math.abs(actual - expected) < 0.0001F, name + ": expected charge " + expected + ", got " + actual);
    }

    private void hint(Entity target, String expected) throws ReflectiveOperationException {
        Component text = (Component)this.hint.invoke(null, this.client, target);
        require(expected == null ? text == null : text != null && text.getContents() instanceof TranslatableContents translation
            && translation.getKey().equals("redycrosshair.coach." + expected),
            "Expected hint " + expected + ", got " + text);
    }

    private void target(Entity selected, Entity expected, String name) throws ReflectiveOperationException {
        this.client.crosshairPickEntity = selected;
        require(this.attackableTarget.invoke(null, this.client) == expected, "Targeting case failed: " + name);
    }

    private void critical(Entity target, boolean expected, String name) throws ReflectiveOperationException {
        require((boolean)this.canCriticalHit.invoke(null, this.client, target) == expected, "Critical case failed: " + name);
    }

    private List<BlitRenderState> blits() throws ReflectiveOperationException {
        GuiRenderState state = new GuiRenderState();
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(this.client, state, 0, 0);
        if (this.extractCrosshair.getParameterCount() == 1) {
            this.extractCrosshair.invoke(this.client.gui.hud, graphics);
        } else {
            this.extractCrosshair.invoke(this.client.gui.hud, graphics, DeltaTracker.ZERO);
        }
        List<BlitRenderState> blits = new ArrayList<>();
        state.forEachElement(element -> {
            require(element instanceof BlitRenderState, "Unexpected crosshair state: " + element.getClass().getName());
            blits.add((BlitRenderState)element);
        }, GuiRenderState.TraverseRange.ALL);
        return blits;
    }

    private List<BlitRenderState> render(String name, Object pipeline, int... colors) throws ReflectiveOperationException {
        List<BlitRenderState> blits = blits();
        require(blits.size() == colors.length, name + ": expected " + colors.length + " blits, got " + blits.size());
        for (int i = 0; i < colors.length; i++) {
            BlitRenderState blit = blits.get(i);
            Identifier spriteId = i == 0 ? Identifier.withDefaultNamespace("hud/crosshair")
                : Identifier.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");
            TextureAtlasSprite sprite = this.client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(spriteId);
            require(sprite.contents().name().equals(spriteId), name + ": missing sprite " + spriteId);
            require(blit.pipeline() == pipeline, name + ": wrong GUI pipeline");
            require(blit.color() == colors[i], name + ": wrong tint " + Integer.toHexString(blit.color()));
            require(blit.x0() == (client.getWindow().getGuiScaledWidth() - 15) / 2 && blit.y0() == (client.getWindow().getGuiScaledHeight() - 15) / 2
                && blit.x1() - blit.x0() == 15 && blit.y1() - blit.y0() == 15, name + ": wrong crosshair bounds");
            require(blit.u0() == sprite.getU0() && blit.u1() == sprite.getU1()
                && blit.v0() == sprite.getV0() && blit.v1() == sprite.getV1(), name + ": wrong atlas sprite");
        }
        return blits;
    }

    private void requireCenter(String name, List<BlitRenderState> blits, boolean trueCenter) {
        Window window = this.client.getWindow();
        int guiScale = window.getGuiScale();
        for (BlitRenderState blit : blits) {
            Vector2f topLeft = blit.pose().transformPosition(blit.x0(), blit.y0(), new Vector2f());
            if (!trueCenter) {
                require(topLeft.x == blit.x0() && topLeft.y == blit.y0(), name + ": crosshair moved off its vanilla position");
                continue;
            }
            float left = topLeft.x * guiScale;
            float top = topLeft.y * guiScale;
            float centerX = left + (blit.x1() - blit.x0()) * guiScale / 2.0F;
            float centerY = top + (blit.y1() - blit.y0()) * guiScale / 2.0F;
            require(Math.abs(centerX - window.getWidth() / 2.0F) <= 0.5F
                && Math.abs(centerY - window.getHeight() / 2.0F) <= 0.5F, name + ": crosshair center " + centerX + "," + centerY
                + " is not the framebuffer center of " + window.getWidth() + "x" + window.getHeight());
            require(Math.abs(left - Math.round(left)) < 1.0E-3F && Math.abs(top - Math.round(top)) < 1.0E-3F,
                name + ": crosshair edge " + left + "," + top + " is not on a framebuffer pixel");
        }
    }

    private void set(String name, Object value) throws ReflectiveOperationException {
        this.config.getMethod("set" + name, value instanceof Boolean ? boolean.class : int.class).invoke(null, value);
    }

    private void part(String name, boolean on, int rgb) throws ReflectiveOperationException {
        Object part = part(name);
        this.config.getMethod("setPart", part.getClass(), boolean.class, int.class).invoke(null, part, on, rgb);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object part(String name) throws ClassNotFoundException {
        return Enum.valueOf((Class)Class.forName("dev.redycrosshair.RedyCrosshairConfig$Part"), name);
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
