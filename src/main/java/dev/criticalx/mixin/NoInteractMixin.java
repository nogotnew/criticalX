package dev.criticalx.mixin;

import dev.criticalx.ModuleState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class NoInteractMixin {
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void criticalx$blockEntityInteract(Player player, Entity target, InteractionHand hand,
                                                CallbackInfoReturnable<InteractionResult> cir) {
        if (ModuleState.NO_INTERACT.enabled) cir.setReturnValue(InteractionResult.PASS);
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void criticalx$blockBlockInteract(Player player, InteractionHand hand, BlockHitResult hit,
                                               CallbackInfoReturnable<InteractionResult> cir) {
        if (!ModuleState.NO_INTERACT.enabled || player.level().isClientSide() == false) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        boolean ignoreContainers = true;
        for (ModuleSetting setting : ModuleState.NO_INTERACT.settings) {
            if (setting.name.equals("Ignore containers") && setting.type == ModuleSetting.Type.BOOLEAN)
                ignoreContainers = setting.bool;
        }
        BlockState state = player.level().getBlockState(hit.getBlockPos());
        if (ignoreContainers && state.hasBlockEntity()) return;
        cir.setReturnValue(InteractionResult.PASS);
    }
}
