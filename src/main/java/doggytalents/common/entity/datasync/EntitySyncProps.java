package doggytalents.common.entity.datasync;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;

import net.minecraft.network.FriendlyByteBuf;

public final class EntitySyncProps {

    private final SyncEntry<?>[] entries;

    private EntitySyncProps(SyncEntry<?>[] entries) {
        this.entries = entries;
    }

    public static Builder builder() {
        return new Builder();
    }

    public int size() {
        return this.entries.length;
    }

    public SyncEntry<?> byId(int id) {
        final boolean in_range = 0 <= id && id < this.entries.length;
        if (!in_range) {
            throw new IndexOutOfBoundsException(
                "SyncEntry id %d out of range for EntitySyncProps (size: %d). Possible client/server mismatch."
                    .formatted(id, this.entries.length)
            );
        }
        return this.entries[id];
    }

    public Stream<MutableSyncValueTriple<?>> createInitialValues() {
        return Arrays.stream(this.entries)
            .map(MutableSyncValueTriple::createInitial);
    }

    public static final class SyncEntry<T> {

        private final EntitySyncCodec<T> codec;
        private final Supplier<T> initialValue;
        private final int id;

        private SyncEntry(EntitySyncCodec<T> codec, Supplier<T> initial_value, int id) {
            this.codec = codec;
            this.initialValue = initial_value;
            this.id = id;
        }

        public int id() {
            return this.id;
        }

        public EntitySyncCodec<T> codec() {
            return this.codec;
        }

        public Supplier<T> initialValue() {
            return this.initialValue;
        }
    }

    public static final class Builder {

        private List<SyncEntry<?>> entries = new ArrayList<>();

        public <T> SyncEntry<T> entry(EntitySyncCodec<T> codec, Supplier<T> initialValue) {
            if (this.entries == null) {
                throw new IllegalStateException("Cannot add entries after EntitySyncProps has been built");
            }
            final int id = this.entries.size();
            final var entry = new SyncEntry<>(codec, initialValue, id);
            this.entries.add(entry);
            return entry;
        }

        public EntitySyncProps buildAndConsume() {
            if (this.entries == null) {
                throw new IllegalStateException("EntitySyncProps cannot be built twice");
            }
            final var built_entries = this.entries.toArray(SyncEntry<?>[]::new);
            this.entries = null;
            return new EntitySyncProps(built_entries);
        }
    }

    public static final class MutableSyncValueTriple<T> {
        public final SyncEntry<T> syncEntry;
        public T value;
        public boolean isDirty = false;

        private MutableSyncValueTriple(SyncEntry<T> syncEntry, T value) {
            this.syncEntry = syncEntry;
            this.value = value;
        }

        public static <T> MutableSyncValueTriple<T> createInitial(SyncEntry<T> entry) {
            return new MutableSyncValueTriple<T>(entry, entry.initialValue().get());
        }

        public boolean isDirty() {
            return this.isDirty;
        }

        public void resetDirty() {
            this.isDirty = false;
        }

        public ImmutableSyncPair<T> snapshot() {
            return new ImmutableSyncPair<T>(syncEntry, syncEntry.codec().snapshot(value));
        }
    }

    public static record ImmutableSyncPair<T>(SyncEntry<T> syncEntry, T value) {
        
        public void toNetwork(FriendlyByteBuf buf) {
            
            final var sync_entry = this.syncEntry();
            buf.writeVarInt(sync_entry.id());
            sync_entry.codec().encode(buf, this.value());
        }

        public static ImmutableSyncPair<?> fromNetwork(
            IntFunction<SyncEntry<?>> entryGetter, FriendlyByteBuf buf) {

            final int id = buf.readVarInt();
            final var sync_entry = entryGetter.apply(id);
            
            return decodeEntry(sync_entry, buf);
        }

        private static <A> ImmutableSyncPair<A> decodeEntry(SyncEntry<A> entry, FriendlyByteBuf buf) {
            final var value = entry.codec().decode(buf);
            return new ImmutableSyncPair<A>(entry, value);
        }
    }
}