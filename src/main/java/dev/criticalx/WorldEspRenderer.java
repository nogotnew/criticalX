package dev.criticalx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** World-space player boxes and tracer lines. Runs only on the client renderer. */
public final class WorldEspRenderer {
    private WorldEspRenderer() {}

    public static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        boolean boxes = ModuleState.PLAYER_ESP.enabled;
        boolean tags = ModuleState.NAMETAGS.enabled;
        boolean tracers = ModuleState.TRACERS.enabled;
        if (!boxes && !tags && !tracers) return;

        PoseStack matrices = context.matrices();
        if (matrices == null) return;
        Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
        MultiBufferSource consumers = context.consumers();
        if (consumers == null) return;

        matrices.pushPose();
        matrices.translate(-camera.x, -camera.y, -camera.z);
        try {
            var lines = consumers.getBuffer(RenderTypes.LINES);
            for (Player other : mc.level.players()) {
                if (other == mc.player || other.isRemoved() || !other.isAlive()) continue;
                double distance = mc.player.distanceTo(other);
                if (!withinEnabledRange(distance, boxes, tags, tracers)) continue;
                if (!shouldDrawForWalls(mc.player, other, boxes, tags, tracers)) continue;

                float r = 0.32f, g = 0.84f, b = 1.0f, a = 0.95f;
                if (boxes) {
                    AABB bb = other.getBoundingBox().inflate(0.035);
                    LevelRenderer.renderLineBox(matrices, lines, bb, r, g, b, a);
                }
                if (tracers) {
                    Vec3 start = camera.add(0, -0.12, 0);
                    Vec3 end = other.position().add(0, other.getBbHeight() * 0.55, 0);
                    var pose = matrices.last().pose();
                    lines.addVertex(pose, (float) start.x, (float) start.y, (float) start.z).setColor(0.32f, 0.84f, 1.0f, 0.9f);
                    lines.addVertex(pose, (float) end.x, (float) end.y, (float) end.z).setColor(0.32f, 0.84f, 1.0f, 0.9f);
                }
            }
        } finally {
            matrices.popPose();
        }
    }

    private static boolean withinEnabledRange(double distance, boolean boxes, boolean tags, boolean tracers) {
        boolean accepted = false;
        if (boxes) accepted |= distance <= setting(ModuleState.PLAYER_ESP, "Detection range (blocks)", 64);
        if (tags) accepted |= distance <= setting(ModuleState.NAMETAGS, "Detection range (blocks)", 64);
        if (tracers) accepted |= distance <= setting(ModuleState.TRACERS, "Detection range (blocks)", 64);
        return accepted;
    }

    private static boolean shouldDrawForWalls(Player viewer, Player target,
                                               boolean boxes, boolean tags, boolean tracers) {
        boolean visible = viewer.hasLineOfSight(target);
        // Current line render layer is depth-tested; only draw targets with line of sight.
        return visible;
    }

    private static double setting(ModuleState module, String name, double fallback) {
        for (ModuleSetting s : module.settings)
            if (s.name.equals(name) && s.type == ModuleSetting.Type.NUMBER) return s.number;
        return fallback;
    }

    private static boolean bool(ModuleState module, String name) {
        for (ModuleSetting s : module.settings)
            if (s.name.equals(name) && s.type == ModuleSetting.Type.BOOLEAN) return s.bool;
        return false;
    }
}
