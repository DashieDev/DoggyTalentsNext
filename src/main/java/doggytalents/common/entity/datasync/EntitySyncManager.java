package doggytalents.common.entity.datasync;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import doggytalents.client.event.ClientEventHandler;
import doggytalents.common.entity.datasync.EntitySyncProps.MutableSyncValueTriple;
import doggytalents.common.entity.datasync.EntitySyncProps.SyncEntry;
import doggytalents.common.lib.Constants;
import doggytalents.common.network.DTNNetworkHandler.NetworkEvent.Context;
import doggytalents.common.util.NetworkUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import doggytalents.common.network.IPacket;
import doggytalents.common.network.PacketDistributor;
import doggytalents.common.network.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class EntitySyncManager {

    public static final Logger LOGGER = LogManager.getLogger(Constants.MOD_ID + "/entitySync"); 

    private final Entity entity;
    private final EntitySyncProps props;

    private final MutableSyncValueTriple<Object>[] values;
    private boolean isDirty = false;

    @Nullable
    private final SyncEntryUpdateCallback onDataUpdated;

    @SuppressWarnings("unchecked")
    private EntitySyncManager(
            Entity entity,
            EntitySyncProps props,
            SyncEntryUpdateCallback on_data_updated) {
        this.entity = entity;
        this.props = props;
        this.values = props.createInitialValues()
                .toArray(MutableSyncValueTriple[]::new);
        this.onDataUpdated = on_data_updated;
    }

    public static EntitySyncManager create(Entity entity, EntitySyncProps props) {
        return new EntitySyncManager(entity, props, null);
    }

    public static EntitySyncManager create(
            Entity entity,
            EntitySyncProps props,
            SyncEntryUpdateCallback on_data_updated) {
        return new EntitySyncManager(entity, props, on_data_updated);
    }

    @SuppressWarnings("unchecked")
    private <T> MutableSyncValueTriple<T> getEntry(EntitySyncProps.SyncEntry<T> entry) {
        final int id = entry.id();
        final boolean owned_this_entry = 
            0 <= id && id < this.values.length 
            && this.values[id].syncEntry == entry;
        if (!owned_this_entry) {
            throw new IllegalArgumentException("SyncEntry does not belong to this entity's EntitySyncProps");
        }
        return (MutableSyncValueTriple<T>) this.values[entry.id()];
    }

    public <T> T get(EntitySyncProps.SyncEntry<T> entry) {
        return getEntry(entry).value;
    }

    //It doesn't make any sense for the client to call this (and forceUpdate) anyway as they
    //are strictly the observer of the source of truth, which the mutation strictly belongs to the server
    //We already do proper update on decodeNetworkSnapshotAndApply, which strictly merge the data
    //to the client's storage without triggering any wierd side effects.
    public <T> void set(EntitySyncProps.SyncEntry<T> entry, T value) {
        if (this.entity.level().isClientSide) 
            return;

        final var wrapper = this.getEntry(entry);

        final Object old_value = wrapper.value;
        if (Objects.equals(old_value, value))
            return;

        wrapper.value = value;
        wrapper.isDirty = true;
        this.isDirty = true;

        if (this.onDataUpdated != null)
            this.onDataUpdated.accept(Set.of(entry)); //Server callback, one at a time. Many mid tick
    }

    public void forceUpdate(EntitySyncProps.SyncEntry<?> entry) {
        if (this.entity.level().isClientSide)
            return;

        final var wrapper = this.getEntry(entry);

        wrapper.isDirty = true;
        this.isDirty = true;

        if (this.onDataUpdated != null)
            this.onDataUpdated.accept(Set.of(entry)); //Server callback, one at a time. Many mid tick
    }

    public void tick() {
        if (this.entity.level().isClientSide)
            return;

        if (this.isDirty) {
            flushDirtyEntriesToTracking();
        }
    }

    public void onStartSeenByPlayer(ServerPlayer player) {
        sendAllEntriesTo(player);
    }

    private void flushDirtyEntriesToTracking() {
        final var dirty_packet = captureNetworkSnapshot(true);
        
        this.isDirty = false;
        Arrays.stream(this.values)
            .filter(MutableSyncValueTriple::isDirty)
            .forEach(MutableSyncValueTriple::resetDirty);
        
        dirty_packet.ifPresent(x -> {
            PacketHandler.send(
                PacketDistributor.TRACKING_ENTITY.with(() -> this.entity), x); 
        });
    }

    private void sendAllEntriesTo(ServerPlayer seenBy) {
        if (this.props.size() <= 0)
            return;
        final var packet = captureNetworkSnapshot(false);
        packet.ifPresent(x -> {
            PacketHandler.send(
                PacketDistributor.PLAYER.with(() -> seenBy), x);
        });
    }

    private Optional<NetworkPacket> captureNetworkSnapshot(boolean onlyDirty) {
        final var buf = createTempByteBuf(Unpooled.buffer());
        byte[] to_encode = null;
        try {
            final var dirty_entries = Arrays.stream(this.values)
                .filter(e -> onlyDirty ? e.isDirty() : true)
                .toList();
            if (dirty_entries.isEmpty()) 
                return Optional.empty();
            buf.writeVarInt(dirty_entries.size());
            dirty_entries.forEach(value -> {
                final var sync_entry = value.syncEntry;
                final var sync_value = value.value;
                buf.writeVarInt(sync_entry.id());
                sync_entry.codec().encode(buf, sync_value);
            });
            to_encode = ByteBufUtil.getBytes(buf, 0, buf.writerIndex());
        } catch (Exception e) {
            LOGGER.error("Error encoding sync data", e);
        } finally {
            buf.release();
        }
        return Optional.ofNullable(to_encode)
            .map(x -> new NetworkPacket(this.entity.getId(), x));
    }

    private Set<SyncEntry<?>> decodeNetworkSnapshotAndApply(NetworkPacket packet) {
        final var raw_bytes = packet.rawData();
        final var temp_buf = createTempByteBuf(Unpooled.wrappedBuffer(raw_bytes));
        final var updated_entries = new HashSet<SyncEntry<?>>();
        try {
            final int size = temp_buf.readVarInt();
            for (int i = 0; i < size; ++i) {
                final int entry_id = temp_buf.readVarInt();
                final var entry = this.props.byId(entry_id);
                tryDecodeAndApplyEntry(entry, temp_buf);
                updated_entries.add(entry);
            } 
        }catch (Exception e) {
            LOGGER.error("Error decoding sync data", e);
        } finally {
            temp_buf.release();
        }
        return updated_entries;
    }

    private <T> void tryDecodeAndApplyEntry(SyncEntry<T> entry, FriendlyByteBuf buf) {
        getEntry(entry).value = entry.codec().decode(buf);
    }

    private FriendlyByteBuf createTempByteBuf(ByteBuf buf) {
        return NetworkUtil.createTempByteBuf(buf, this.entity::registryAccess);
    }

    public void onClientRecievedUpdate(NetworkPacket entries) {
        final var updated_entries = this.decodeNetworkSnapshotAndApply(entries);
        if (!updated_entries.isEmpty() && this.onDataUpdated != null)
            this.onDataUpdated.accept(updated_entries);
    }

    @FunctionalInterface
    public interface SyncEntryUpdateCallback
        extends Consumer<Set<EntitySyncProps.SyncEntry<?>>> {}

    public static record NetworkPacket(
        int entityId,
        byte[] rawData
    ) {
        public static final IPacket<NetworkPacket> CODEC_AND_HANDLE = new IPacket<EntitySyncManager.NetworkPacket>() {
            @Override
            public void encode(NetworkPacket data, FriendlyByteBuf buf) {
                buf.writeInt(data.entityId);
                buf.writeByteArray(data.rawData());
            }

            @Override
            public NetworkPacket decode(FriendlyByteBuf buf) {
                final int entity_id = buf.readInt();
                final byte[] raw_data = buf.readByteArray();
                return new NetworkPacket(entity_id, raw_data); 
            }

            @Override
            public void handle(NetworkPacket data, Supplier<Context> ctx) {
                //Redirect to a class in the client dedicated package so that it can query
                //the entity via the Minecraft instance, and then redirect the data back to
                //onClientRecievedUpdate here at that entity's EntitySyncManager queried via the interface.
                ctx.get().enqueueWork(() -> {
                    if (!ctx.get().isClientRecipent())
                        return;
                    ClientEventHandler.onEntityDataSyncUpdated(data);
                });
                ctx.get().setPacketHandled(true);
            }
        };
    }
}
