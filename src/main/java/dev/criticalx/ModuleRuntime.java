package dev.criticalx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.entity.LivingEntity;

public final class ModuleRuntime {
    private static int chestStealerTicks;
    private static boolean hadFlyPermission;
    private static boolean hadFlyWasFlying;
    private static boolean hadFlyEnabled;

    private ModuleRuntime() {}

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            restoreFly(client);
            return;
        }
        var player = client.player;

        if (ModuleState.AUTO_SPRINT.enabled && player.input.hasForwardImpulse()
                && !player.isShiftKeyDown()) player.setSprinting(true);

        if (ModuleState.SPEED.enabled && (player.input.hasForwardImpulse() || player.input.leftImpulse != 0)) {
            // Avoid multiplying the already-boosted velocity every tick (which compounds exponentially).
            double multiplier = Math.max(1.0, Math.min(2.0, setting(ModuleState.SPEED, "Speed", 1.0)));
            Vec3 v = player.getDeltaMovement();
            double horizontal = Math.sqrt(v.x * v.x + v.z * v.z);
            double target = Math.min(0.42, 0.22 * multiplier);
            if (horizontal > 1.0E-4 && horizontal < target) {
                double scale = target / horizontal;
                player.setDeltaMovement(v.x * scale, v.y, v.z * scale);
            }
        }

        if (ModuleState.FLY.enabled) {
            if (!hadFlyEnabled) {
                hadFlyPermission = player.getAbilities().mayfly;
                hadFlyWasFlying = player.getAbilities().flying;
                hadFlyEnabled = true;
            }
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        } else restoreFly(client);

        if (ModuleState.SPIDER.enabled && player.horizontalCollision) {
            double climb = Math.min(0.2, setting(ModuleState.SPIDER, "Speed", 1.0) * 0.08);
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, Math.max(v.y, climb), v.z);
        }

        if (ModuleState.NO_FALL.enabled && player.fallDistance > 2.5f) player.fallDistance = 0;
        tickAutoCrit(client);
        tickChestStealer(client);
    }

    private static void tickAutoCrit(Minecraft client) {
        if (!ModuleState.AUTO_CRIT.enabled || client.gameMode == null
                || !(client.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || !target.isAlive() || target == client.player
                || target.isRemoved()) {
            autoCritCooldownTicks = 0;
            return;
        }

        double attackRange = setting(ModuleState.AUTO_CRIT, "Attack range (blocks)", 3.0);
        double detectRange = setting(ModuleState.AUTO_CRIT, "Target detect range", 5.0);
        double distance = client.player.distanceTo(target);
        if (distance > Math.min(attackRange, detectRange)) return;

        if (autoCritCooldownTicks > 0) {
            autoCritCooldownTicks--;
            return;
        }

        // Only attacks when the vanilla critical-hit conditions are already met.
        // No silent rotation or target snapping is performed.
        boolean criticalWindow = !client.player.onGround()
                && client.player.fallDistance > 0.0f
                && !client.player.isInWater()
                && !client.player.onClimbable()
                && !client.player.isPassenger()
                && !client.player.isSprinting();
        if (!criticalWindow || client.player.getAttackStrengthScale(0.0f) < 1.0f) return;

        client.gameMode.attack(client.player, target);
        client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        int delayMs = (int) setting(ModuleState.AUTO_CRIT, "Hit delay (ms)", 250);
        autoCritCooldownTicks = Math.max(0, (int) Math.ceil(delayMs / 50.0));
    }

    private static void tickChestStealer(Minecraft client) {
        if (!ModuleState.CHEST_STEALER.enabled
                || !(client.screen instanceof AbstractContainerScreen<?> screen)
                || client.gameMode == null || client.player == null) {
            chestStealerTicks = 0;
            return;
        }
        int delayMs = (int) setting(ModuleState.CHEST_STEALER, "Transfer delay (ms)", 100);
        int tickDelay = Math.max(1, (int) Math.ceil(delayMs / 50.0));
        if (++chestStealerTicks < tickDelay) return;
        chestStealerTicks = 0;

        var menu = screen.getMenu();
        int containerSlots = Math.max(0, menu.slots.size() - 36);
        for (int i = 0; i < containerSlots; i++) {
            Slot slot = menu.slots.get(i);
            if (slot.hasItem()) {
                client.gameMode.handleInventoryMouseClick(menu.containerId, i, 0,
                        ClickType.QUICK_MOVE, client.player);
                return;
            }
        }
        if (settingBoolean(ModuleState.CHEST_STEALER, "Close when empty", true))
            client.player.closeContainer();
    }

    private static void restoreFly(Minecraft client) {
        if (!hadFlyEnabled) return;
        if (client.player != null) {
            client.player.getAbilities().flying = hadFlyWasFlying && hadFlyPermission;
            client.player.getAbilities().mayfly = hadFlyPermission;
            client.player.onUpdateAbilities();
        }
        hadFlyEnabled = false;
    }

    private static double setting(ModuleState module, String name, double fallback) {
        for (ModuleSetting s : module.settings)
            if (s.name.equals(name) && s.type == ModuleSetting.Type.NUMBER) return s.number;
        return fallback;
    }

    private static boolean settingBoolean(ModuleState module, String name, boolean fallback) {
        for (ModuleSetting s : module.settings)
            if (s.name.equals(name) && s.type == ModuleSetting.Type.BOOLEAN) return s.bool;
        return fallback;
    }
}
