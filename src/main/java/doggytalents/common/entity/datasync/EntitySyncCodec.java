package doggytalents.common.entity.datasync;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;

public interface EntitySyncCodec<T> {

    void encode(FriendlyByteBuf buf, T val);
    T decode(FriendlyByteBuf buf);
    T snapshot(T data);

    public static <T> EntitySyncCodec<T> of(
        BiConsumer<FriendlyByteBuf, T> encoder, 
        Function<FriendlyByteBuf, T> decoder,
        UnaryOperator<T> extractEncode
    ) {
        
        return new EntitySyncCodec<T>() {
            @Override
            public void encode(FriendlyByteBuf buf, T val) {
                encoder.accept(buf, val);
            }

            @Override
            public T decode(FriendlyByteBuf buf) {
                return decoder.apply(buf);
            }

            @Override
            public T snapshot(T data) {
                return extractEncode.apply(data);
            }
        };
    }

    public static <T> EntitySyncCodec<T> wrap(EntityDataSerializer<T> serializer) {
        return of(
            (buf, val) -> {
                serializer.codec().encode((RegistryFriendlyByteBuf) buf, val);
            },
            (buf) -> serializer.codec().decode((RegistryFriendlyByteBuf) buf),
            data -> serializer.copy(data)
        );
    }

    public static final EntitySyncCodec<Byte> BYTE = wrap(EntityDataSerializers.BYTE);
    public static final EntitySyncCodec<Integer> INT = wrap(EntityDataSerializers.INT);
    public static final EntitySyncCodec<Long> LONG = wrap(EntityDataSerializers.LONG);
    public static final EntitySyncCodec<Float> FLOAT = wrap(EntityDataSerializers.FLOAT);
    public static final EntitySyncCodec<String> STRING = wrap(EntityDataSerializers.STRING);
    public static final EntitySyncCodec<Component> COMPONENT = wrap(EntityDataSerializers.COMPONENT);
    

}
