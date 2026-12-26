package dev.astralindustries.mixin.client;
import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** A left click on a rocket is a harmless missclick; right click is untouched. */
@Mixin(MultiPlayerGameMode.class)
public abstract class RocketAttackClientMixin {
    @Inject(method="attack",at=@At("HEAD"),cancellable=true)
    private void astral$ignoreRocketAttack(Player player,Entity target,CallbackInfo ci){
        if(target instanceof BoardableRocketEntity)ci.cancel();
    }
}
