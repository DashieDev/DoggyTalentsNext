package doggytalents.forge_imitate.network;

import java.util.function.Consumer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public class ForgeImitatePacketsClient {
    
    public static void init() {
        ForgeImitatePackets.initClient(new ForgeImitatePackets.ClientPacketHandlerRegisterer() {
            @Override
            public <T extends CustomPacketPayload> void accept(Type<T> type, Consumer<T> handler) {
                ClientPlayNetworking.registerGlobalReceiver(
                    type,
                    (payload, ctx) -> handler.accept(payload)
                );
            }
        });
    }

}
