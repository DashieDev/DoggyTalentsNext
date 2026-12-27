package doggytalents.forge_imitate.network;

import java.util.function.Consumer;

import doggytalents.forge_imitate.client.IEntityWithComplexSpawnClientHandler;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class ForgeImitatePackets {
    
    public static void init() {

        final StreamCodec
            <FriendlyByteBuf, IEntityWithComplexSpawn.Packet> 
            entity_spawn_codec = 
            StreamCodec.of(
                (buf, payload) -> IEntityWithComplexSpawn.Packet.CODEC_AND_HANDLE.encode(payload, buf), 
                IEntityWithComplexSpawn.Packet.CODEC_AND_HANDLE::decode
            );
        
        PayloadTypeRegistry.playC2S().register(IEntityWithComplexSpawn.Packet.TYPE, entity_spawn_codec);
        PayloadTypeRegistry.playS2C().register(IEntityWithComplexSpawn.Packet.TYPE, entity_spawn_codec);
    }

    public static void initClient(ClientPacketHandlerRegisterer handlerRegisterer) {
        handlerRegisterer.accept(
            IEntityWithComplexSpawn.Packet.TYPE,
            IEntityWithComplexSpawnClientHandler::handle);
    }

    public static interface ClientPacketHandlerRegisterer {

        public <T extends CustomPacketPayload> void accept(CustomPacketPayload.Type<T> type, Consumer<T> handler);

    }

}
