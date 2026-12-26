package dev.astralindustries.mixin;
import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Boardable rockets deliberately subclass ItemEntity. Vanilla's invalid-attack
 * kick is appropriate for ordinary dropped items, not for rocket hulls. Ignore
 * only a hull attack after the vanilla main-thread gate, before its kick path. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class RocketAttackPacketMixin {
    @Shadow public ServerPlayer player;
    @Inject(method="handleAttack", at=@At(value="INVOKE",target="Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",shift=At.Shift.AFTER),cancellable=true)
    private void astral$ignoreRocketAttack(ServerboundAttackPacket packet,CallbackInfo ci) {
        if(player.level().getEntityOrPart(packet.entityId()) instanceof BoardableRocketEntity){
            player.resetLastActionTime();
            ci.cancel();
        }
    }
}
