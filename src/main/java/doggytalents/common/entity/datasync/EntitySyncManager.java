package doggytalents.common.entity.datasync;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import doggytalents.client.event.ClientEventHandler;
import doggytalents.common.entity.datasync.EntitySyncProps.ImmutableSyncPair;
import doggytalents.common.entity.datasync.EntitySyncProps.MutableSyncValueTriple;
import doggytalents.common.entity.datasync.EntitySyncProps.SyncEntry;
import doggytalents.common.lib.Constants;
import doggytalents.common.network.DTNNetworkHandler.NetworkEvent.Context;
import doggytalents.common.util.NetworkUtil;
import doggytalents.common.network.IPacket;
import doggytalents.common.network.PacketDistributor;
import doggytalents.common.network.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class EntitySyncManager {

    public static final Logger LOGGER = LogManager.getLogger(Constants.MOD_ID + "/entitySync"); 

    private final Entity entity;
    private final EntitySyncProps props;

    private final MutableSyncValueTriple<?>[] values;
    private boolean isDirty = false;

    @Nullable
    private final SyncEntryUpdateCallback onDataUpdated;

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
            this.onDataUpdated.accept(Set.of(entry));
    }

    public void forceUpdate(EntitySyncProps.SyncEntry<?> entry) {
        if (this.entity.level().isClientSide)
            return;

        final var wrapper = this.getEntry(entry);

        wrapper.isDirty = true;
        this.isDirty = true;

        if (this.onDataUpdated != null)
            this.onDataUpdated.accept(Set.of(entry));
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
        final var dirty_entries = Arrays.stream(this.values)
            .filter(e -> onlyDirty ? e.isDirty() : true)
            .<ImmutableSyncPair<?>>/*You don't understand the nightmarish wildcard capture invariant/covariant 
            rabbit hole I just went down to just to add this to be able to shove
            this list in the packet.... */map(MutableSyncValueTriple::immutable)
            .toList(); 
        
        return Optional.of(dirty_entries)
            .filter(x -> !x.isEmpty())
            .map(x -> new NetworkPacket(this.entity.getId(), this.props, x));
    }

    private Set<SyncEntry<?>> decodeNetworkSnapshotAndApply(NetworkPacket packet) {
        final var entries = packet.entries();
        entries.forEach(this::tryDecodeAndApplyEntry);
        
        return entries.stream().map(ImmutableSyncPair::syncEntry)
            .collect(Collectors.toSet());
    }

    private <T> void tryDecodeAndApplyEntry(ImmutableSyncPair<T> fromPacket) {
        getEntry(fromPacket.syncEntry()).value = fromPacket.value();
    }

    public void onClientRecievedUpdate(NetworkPacket packet) {
        if (packet.syncProps() != this.props) {
            LOGGER.error(
                "Mismatched EntitySyncProps for entity {} ({}): expected {}, got {}",
                this.entity.getId(), this.entity.getType(), this.props, packet.syncProps()
            );
            return;
        }
        final var updated_entries = this.decodeNetworkSnapshotAndApply(packet);
        if (!updated_entries.isEmpty() && this.onDataUpdated != null)
            this.onDataUpdated.accept(updated_entries);
    }

    @FunctionalInterface
    public interface SyncEntryUpdateCallback
        extends Consumer<Set<EntitySyncProps.SyncEntry<?>>> {}

    public static record NetworkPacket(
        int entityId,
        EntitySyncProps syncProps,
        List<ImmutableSyncPair<?>> entries
    ) {
        public static final IPacket<NetworkPacket> CODEC_AND_HANDLE = new IPacket<EntitySyncManager.NetworkPacket>() {
            @Override
            public void encode(NetworkPacket data, FriendlyByteBuf buf) {
                buf.writeInt(data.entityId());
                NetworkUtil.writeEntitySyncPropsToBuf(buf, data.syncProps());
                buf.writeCollection(data.entries(), (target, entry) -> {
                    entry.toNetwork(target);
                });
            }

            @Override
            public NetworkPacket decode(FriendlyByteBuf buf) {
                final int entity_id = buf.readInt();
                final var sync_props = NetworkUtil.readEntitySyncPropsFromBuf(buf);
                final var entries = buf.
                    <ImmutableSyncPair<?>, List<ImmutableSyncPair<?>>>
                    readCollection(ArrayList::new, (target) -> {
                        return ImmutableSyncPair.fromNetwork(sync_props::byId, target);
                    });
                return new NetworkPacket(entity_id, sync_props, entries);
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
