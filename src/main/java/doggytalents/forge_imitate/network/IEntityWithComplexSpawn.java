package doggytalents.forge_imitate.network;

import java.util.function.Supplier;

import doggytalents.common.network.DTNNetworkHandler;
import doggytalents.common.network.IPacket;
import doggytalents.common.util.Util;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;

public interface IEntityWithComplexSpawn {
    
    void writeSpawnData(RegistryFriendlyByteBuf buf);
    void readSpawnData(RegistryFriendlyByteBuf buf);

    public static record Packet(int entityId, byte[] rawData) implements CustomPacketPayload {

        public static final IPacket<Packet> CODEC_AND_HANDLE = new IPacket<Packet>() {
            @Override
            public void encode(Packet data, FriendlyByteBuf buf) {
                buf.writeVarInt(data.entityId());
                buf.writeByteArray(data.rawData());
            }

            @Override
            public Packet decode(FriendlyByteBuf buf) {
                final int entity_id = buf.readVarInt();
                final byte[] raw_data = buf.readByteArray();
                return new Packet(entity_id, raw_data);
            }

            @Override
            public void handle(Packet data, Supplier<DTNNetworkHandler.NetworkEvent.Context> ctx) {
                //Handled from outside here.
                ctx.get().setPacketHandled(true);
            }
        };

        public static final CustomPacketPayload.Type<IEntityWithComplexSpawn.Packet> TYPE = 
            new CustomPacketPayload.Type<>(Util.getResource("fabric_custom_spawn_data"));

        public static Packet fromEntity(Entity entity) {
            if (!(entity instanceof IEntityWithComplexSpawn spawn_writer))
                throw new IllegalArgumentException("Entity is not IEntityWithComplexSpawn");
            final int id = entity.getId();
            final var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), entity.registryAccess());
            byte[] write_result = null; 
            try {
                spawn_writer.writeSpawnData(buf);
                
                buf.readerIndex(0);
                final byte[] bytes = new byte[buf.readableBytes()];
                buf.readBytes(bytes);
                write_result = bytes;
            } finally {
                buf.release();
            }

            return new Packet(id, write_result);
        }

        public void applyToEntity(Entity entity) {
            if (!(entity instanceof IEntityWithComplexSpawn spawn_reader))
                throw new IllegalArgumentException("Entity is not IEntityWithComplexSpawn");
            
            final var buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(this.rawData()), entity.registryAccess());
            try {
                buf.readerIndex(0);
                spawn_reader.readSpawnData(buf);
            } finally {
                buf.release();
            }
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

}
