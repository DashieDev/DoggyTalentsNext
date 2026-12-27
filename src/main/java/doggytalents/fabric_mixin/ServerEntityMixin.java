package doggytalents.fabric_mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import doggytalents.forge_imitate.network.IEntityWithComplexSpawn;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {

    @Accessor("entity")
    abstract public Entity dtn__getEntity();
    
    @Inject(
        method = "addPairing(Lnet/minecraft/server/level/ServerPlayer;)V", 
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;startSeenByPlayer(Lnet/minecraft/server/level/ServerPlayer;)V",
            ordinal = 0,
            shift = At.Shift.AFTER
        )
    )
    public void dtn__addPairing(ServerPlayer player, CallbackInfo info) {
        final var self = (ServerEntityMixin)(Object) this;
        final var entity = self.dtn__getEntity();

        if (!(entity instanceof IEntityWithComplexSpawn))
            return;

        final var packet = IEntityWithComplexSpawn.Packet.fromEntity(entity); 
        ServerPlayNetworking.send(player, packet);
    }

}  
