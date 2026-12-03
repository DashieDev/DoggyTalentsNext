package doggytalents.common.fabric_helper;

import doggytalents.forge_imitate.event.LivingHurtEvent;
import doggytalents.forge_imitate.event.OnDatapackSyncEvent;
import doggytalents.forge_imitate.event.PlayerInteractEvent;
import doggytalents.forge_imitate.event.ServerStoppedEvent;
import doggytalents.forge_imitate.event.ServerStoppingEvent;
import doggytalents.forge_imitate.event.ServerTickEvent;
import doggytalents.forge_imitate.event.TagsUpdatedEvent;
import doggytalents.forge_imitate.event.TagsUpdatedEvent.UpdateCause;
import doggytalents.forge_imitate.event.util.EventBus;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionResult;

public class FabricEventCallbackHandler {
    
    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            EventBus.COMMON_BUS.post(new ServerStoppingEvent(server));         
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            EventBus.COMMON_BUS.post(new ServerStoppedEvent(server));         
        });
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, x) -> {
            EventBus.COMMON_BUS.post(new OnDatapackSyncEvent(player));
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            EventBus.COMMON_BUS.post(new ServerTickEvent(server));      
        });
        CommonLifecycleEvents.TAGS_LOADED.register((registry, isClient) -> {
            EventBus.COMMON_BUS.post(new TagsUpdatedEvent(
                isClient ? UpdateCause.CLIENT_PACKET_RECEIVED
                : UpdateCause.SERVER));
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            var stack = player.getItemInHand(hand);
            var ret = EventBus.COMMON_BUS.post(new PlayerInteractEvent.EntityInteract(player, entity, stack));
            if (!ret.isCanceled())
                return InteractionResult.PASS;
            var res = ret.getCancelInteractionResult();
            if (res != null && res != InteractionResult.PASS)
                return res;
            return InteractionResult.FAIL;
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            var ret = EventBus.COMMON_BUS.post(new LivingHurtEvent(entity, source, amount));
            if (ret.isCanceled())
                return false;
            return true;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            var stack = player.getItemInHand(hand);
            var ret = EventBus.COMMON_BUS.post(new PlayerInteractEvent
                .RightClickBlock(player, hitResult.getBlockPos(), hitResult.getDirection(), stack,
                    hand, hitResult));
            if (!ret.isCanceled())
                return InteractionResult.PASS;
            var res = ret.getCancelInteractionResult();
            if (res != null && res != InteractionResult.PASS)
                return res;
            return InteractionResult.FAIL;
        });
    }

}
