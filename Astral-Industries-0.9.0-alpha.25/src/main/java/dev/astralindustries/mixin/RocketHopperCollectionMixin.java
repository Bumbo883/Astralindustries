package dev.astralindustries.mixin;

import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hoppers and hopper minecarts share this entry point. Parked rockets are vehicles, not dropped stacks. */
@Mixin(HopperBlockEntity.class)
public abstract class RocketHopperCollectionMixin {
    @Inject(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/item/ItemEntity;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void astralProtectDeployedRocket(Container container, ItemEntity entity,
            CallbackInfoReturnable<Boolean> result) {
        if (entity instanceof BoardableRocketEntity) result.setReturnValue(false);
    }
}