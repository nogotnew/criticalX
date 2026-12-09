package dev.criticalx;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.glfw.GLFW;

public final class CriticalXClient implements ClientModInitializer {
    public static final String MOD_ID = "criticalx";
    private static KeyMapping openGuiKey;
    private static KeyMapping toggleHudKey;
    private static final List<BlockPos> nearbyChests = new ArrayList<>();
    private static int chestScanTicks;

    @Override
    public void onInitializeClient() {
        CriticalXConfig.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main")
        );

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.criticalx.open_gui", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, category
        ));
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.criticalx.toggle_hud", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_H, category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ModuleRuntime.tick(client);
            if (client.player != null && client.level != null && ModuleState.CHEST_ESP.enabled
                    && ++chestScanTicks >= 10) {
                chestScanTicks = 0;
                scanNearbyChests(client);
            } else if (!ModuleState.CHEST_ESP.enabled) nearbyChests.clear();
            if (client.getWindow() != null) {
                long window = client.getWindow().handle();
                for (ModuleState module : ModuleState.values()) {
                    boolean down = false;
                    if (module.keyCode != GLFW.GLFW_KEY_UNKNOWN)
                        down |= InputConstants.isKeyDown(window, module.keyCode);
                    if (module.mouseButton >= 0)
                        down |= GLFW.glfwGetMouseButton(window, module.mouseButton) == GLFW.GLFW_PRESS;
                    if (down && !module.wasDown && client.screen == null) module.toggle();
                    module.wasDown = down;
                }
            }

            while (openGuiKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new CriticalXScreen());
                else if (client.screen instanceof CriticalXScreen) client.setScreen(null);
            }
            while (toggleHudKey.consumeClick()) ModuleState.HUD.toggle();
        });

        WorldRenderEvents.AFTER_ENTITIES.register(WorldEspRenderer::render);

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "overlay"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player == null || client.options.hideGui || !ModuleState.HUD.enabled) return;

                    int x = 8;
                    int y = 8;
                    // Compact client badge.
                    graphics.fill(x, y, x + 112, y + 25, 0xB80B111D);
                    graphics.fill(x, y, x + 3, y + 25, 0xFF52D6FF);
                    graphics.drawString(client.font, "CRITICAL", x + 10, y + 5, 0xFFF1F6FC, true);
                    graphics.drawString(client.font, "X", x + 62, y + 5, 0xFF52D6FF, true);
                    graphics.drawString(client.font, "2.0", x + 82, y + 6, 0xFF8192A8, false);
                    y += 31;

                    if (ModuleState.COORDS.enabled) {
                        String coords = String.format("XYZ  %.1f  /  %.1f  /  %.1f",
                                client.player.getX(), client.player.getY(), client.player.getZ());
                        drawHudLine(graphics, client, x, y, coords);
                        y += 15;
                    }
                    if (ModuleState.FPS.enabled) {
                        drawHudLine(graphics, client, x, y, "FPS  " + client.getFps());
                        y += 15;
                    }

                    if (ModuleState.POTION_HUD.enabled) {
                        var effects = client.player.getActiveEffects();
                        if (!effects.isEmpty()) {
                            int potionX = graphics.guiWidth() - 166;
                            int potionY = 8;
                            int visible = 0;
                            for (var effect : effects) {
                                if (visible >= 10) break;
                                String effectName = effect.getEffect().value().getDisplayName().getString();
                                int amplifier = effect.getAmplifier() + 1;
                                String level = amplifier > 1 ? " " + toRoman(amplifier) : "";
                                String duration = effect.isInfiniteDuration() ? "∞" : formatDuration(effect.getDuration());
                                String line = effectName + level + "  " + duration;
                                int rowWidth = Math.min(158, client.font.width(line) + 12);
                                graphics.fill(potionX, potionY, potionX + rowWidth, potionY + 14, 0xB80B111D);
                                graphics.fill(potionX, potionY, potionX + 2, potionY + 14, 0xFFB58CFF);
                                graphics.drawString(client.font, line, potionX + 7, potionY + 3, 0xFFEAF4FC, true);
                                potionY += 16;
                                visible++;
                            }
                        }
                    }

                    if (ModuleState.ARMOR_HUD.enabled) {
                        int armorY = graphics.guiHeight() - 34;
                        int armorX = graphics.guiWidth() / 2 - 90;
                        graphics.fill(armorX - 5, armorY - 4, armorX + 5 * 36 + 5, armorY + 31, 0x990B111D);
                        int slot = 0;
                        for (var stack : client.player.getInventory().armor) {
                            graphics.renderItem(stack, armorX + (3 - slot) * 36, armorY);
                            if (!stack.isEmpty() && stack.getMaxDamage() > 0) {
                                int remaining = stack.getMaxDamage() - stack.getDamageValue();
                                String durability = Integer.toString((int) Math.round(remaining * 100.0 / stack.getMaxDamage()));
                                graphics.drawString(client.font, durability, armorX + (3 - slot) * 36 + 2,
                                        armorY + 19, 0xFFEAF4FC, true);
                            }
                            slot++;
                        }
                    }

                    if (ModuleState.KEYSTROKES.enabled) {
                        int keyX = 8;
                        int keyY = graphics.guiHeight() - 72;
                        drawKey(graphics, client, keyX + 22, keyY, client.options.keyUp, "W");
                        drawKey(graphics, client, keyX, keyY + 22, client.options.keyLeft, "A");
                        drawKey(graphics, client, keyX + 22, keyY + 22, client.options.keyDown, "S");
                        drawKey(graphics, client, keyX + 44, keyY + 22, client.options.keyRight, "D");
                        drawKey(graphics, client, keyX, keyY + 44, client.options.keyJump, "JUMP");
                    }

                    // Player ESP / Nametags / Tracers use a lightweight HUD list. This is
                    // deliberately a 2D client overlay, not a wallhack or server-side feature.
                    if (ModuleState.PLAYER_ESP.enabled || ModuleState.NAMETAGS.enabled
                            || ModuleState.TRACERS.enabled) {
                        int panelX = graphics.guiWidth() - 166;
                        int panelY = 42;
                        List<String> rows = new ArrayList<>();
                        for (var other : client.level.players()) {
                            if (other == client.player || other.isRemoved()) continue;
                            double distance = client.player.distanceTo(other);
                            boolean inRange = (ModuleState.PLAYER_ESP.enabled && distance <= setting(ModuleState.PLAYER_ESP, "Detection range (blocks)", 64))
                                    || (ModuleState.NAMETAGS.enabled && distance <= setting(ModuleState.NAMETAGS, "Detection range (blocks)", 64))
                                    || (ModuleState.TRACERS.enabled && distance <= setting(ModuleState.TRACERS, "Detection range (blocks)", 64));
                            if (!inRange) continue;
                            boolean wallRestricted = (ModuleState.PLAYER_ESP.enabled && !settingBoolean(ModuleState.PLAYER_ESP, "Show through walls", false))
                                    || (ModuleState.NAMETAGS.enabled && !settingBoolean(ModuleState.NAMETAGS, "Show through walls", false))
                                    || (ModuleState.TRACERS.enabled && !settingBoolean(ModuleState.TRACERS, "Show through walls", false));
                            if (wallRestricted && !client.player.hasLineOfSight(other)) continue;
                            String name = other.getName().getString();
                            if (ModuleState.NAMETAGS.enabled || ModuleState.PLAYER_ESP.enabled) {
                                boolean distanceEnabled = (ModuleState.PLAYER_ESP.enabled && settingBoolean(ModuleState.PLAYER_ESP, "Show distance", true))
                                        || (ModuleState.NAMETAGS.enabled && settingBoolean(ModuleState.NAMETAGS, "Show distance", true));
                                rows.add(name + (distanceEnabled ? "  " + Math.round(distance) + "m" : ""));
                            } else if (ModuleState.TRACERS.enabled) rows.add(directionTo(client.player, other) + "  " + name);
                        }
                        if (!rows.isEmpty()) {
                            int h = Math.min(rows.size(), 8) * 14 + 8;
                            graphics.fill(panelX, panelY, panelX + 158, panelY + h, 0xA80B111D);
                            graphics.fill(panelX, panelY, panelX + 2, panelY + h, 0xFF52D6FF);
                            for (int i = 0; i < Math.min(rows.size(), 8); i++)
                                graphics.drawString(client.font, rows.get(i), panelX + 8, panelY + 5 + i * 14, 0xFFEAF4FC, true);
                        }
                    }

                    if (ModuleState.CHEST_ESP.enabled && !nearbyChests.isEmpty()) {
                        int chestX = 8;
                        int chestY = graphics.guiHeight() / 2 - 35;
                        graphics.fill(chestX, chestY, chestX + 150,
                                chestY + Math.min(nearbyChests.size(), 6) * 14 + 8, 0xA80B111D);
                        graphics.fill(chestX, chestY, chestX + 2,
                                chestY + Math.min(nearbyChests.size(), 6) * 14 + 8, 0xFFFFC857);
                        graphics.drawString(client.font, "Nearby chests", chestX + 8,
                                chestY + 4, 0xFFFFD98A, true);
                        for (int i = 0; i < Math.min(nearbyChests.size(), 6); i++) {
                            BlockPos pos = nearbyChests.get(i);
                            graphics.drawString(client.font, pos.getX() + ", " + pos.getY() + ", " + pos.getZ(),
                                    chestX + 8, chestY + 17 + i * 14, 0xFFEAF4FC, true);
                        }
                    }

                    if (ModuleState.ARRAY_LIST.enabled) {
                        int right = graphics.guiWidth() - 8;
                        int listY = 8;
                        for (ModuleState module : ModuleState.values()) {
                            if (module.enabled && module.showInArrayList && module != ModuleState.HUD
                                    && module != ModuleState.ARRAY_LIST) {
                                String label = module.displayName;
                                int textW = client.font.width(label);
                                int rowW = textW + 15;
                                graphics.fill(right - rowW, listY, right, listY + 13, 0xB80B111D);
                                graphics.fill(right - 2, listY, right, listY + 13, 0xFF52D6FF);
                                graphics.drawString(client.font, label, right - textW - 7,
                                        listY + 3, 0xFFEAF4FC, true);
                                listY += 15;
                            }
                        }
                    }
                });
    }
    private static String formatDuration(int ticks) {
        int seconds = Math.max(0, ticks) / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static String toRoman(int value) {
        String[] numerals = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return value >= 1 && value <= 10 ? numerals[value] : Integer.toString(value);
    }

    private static boolean showDistance() {
        ModuleState source = ModuleState.PLAYER_ESP.enabled ? ModuleState.PLAYER_ESP : ModuleState.NAMETAGS;
        for (ModuleSetting setting : source.settings)
            if (setting.name.equals("Show distance") && setting.type == ModuleSetting.Type.BOOLEAN)
                return setting.bool;
        return true;
    }

    private static double setting(ModuleState module, String name, double fallback) {
        for (ModuleSetting setting : module.settings)
            if (setting.name.equals(name) && setting.type == ModuleSetting.Type.NUMBER)
                return setting.number;
        return fallback;
    }

    private static String directionTo(net.minecraft.client.player.LocalPlayer from,
                                      net.minecraft.client.player.AbstractClientPlayer to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double bearing = Math.toDegrees(Math.atan2(-dx, dz)) - from.getYRot();
        int sector = Math.floorMod((int) Math.round(bearing / 45.0), 8);
        return new String[]{"S", "SW", "W", "NW", "N", "NE", "E", "SE"}[sector];
    }

    private static boolean settingBoolean(ModuleState module, String name, boolean fallback) {
        for (ModuleSetting setting : module.settings)
            if (setting.name.equals(name) && setting.type == ModuleSetting.Type.BOOLEAN)
                return setting.bool;
        return fallback;
    }

    private static void scanNearbyChests(Minecraft client) {
        nearbyChests.clear();
        int radius = Math.max(4, Math.min(16, (int) setting(ModuleState.CHEST_ESP,
                "Detection range (blocks)", 16)));
        BlockPos center = client.player.blockPosition();
        boolean trapped = settingBoolean(ModuleState.CHEST_ESP, "Show trapped chests", true);
        boolean ender = settingBoolean(ModuleState.CHEST_ESP, "Show ender chests", false);
        for (int x = -radius; x <= radius; x++) {
            for (int y = -8; y <= 8; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    var state = client.level.getBlockState(pos);
                    boolean match = state.is(Blocks.CHEST);
                    if (trapped && state.is(Blocks.TRAPPED_CHEST)) match = true;
                    if (ender && state.is(Blocks.ENDER_CHEST)) match = true;
                    if (match && nearbyChests.size() < 32) nearbyChests.add(pos.immutable());
                }
            }
        }
    }

    private static void drawKey(net.minecraft.client.gui.GuiGraphics graphics, Minecraft client,
                                int x, int y, KeyMapping mapping, String label) {
        boolean pressed = mapping.isDown();
        int fill = pressed ? 0xDD167DA0 : 0xB80B111D;
        graphics.fill(x, y, x + 20, y + 20, fill);
        graphics.fill(x, y, x + 20, y + 1, 0xFF52D6FF);
        int textWidth = client.font.width(label);
        graphics.drawString(client.font, label, x + (20 - textWidth) / 2, y + 6,
                0xFFEAF4FC, true);
    }

    private static void drawHudLine(net.minecraft.client.gui.GuiGraphics graphics, Minecraft client,
                                    int x, int y, String text) {
        int width = client.font.width(text) + 12;
        graphics.fill(x, y, x + width, y + 13, 0xB80B111D);
        graphics.fill(x, y, x + 2, y + 13, 0xFF52D6FF);
        graphics.drawString(client.font, text, x + 7, y + 3, 0xFFEAF4FC, true);
    }

}
