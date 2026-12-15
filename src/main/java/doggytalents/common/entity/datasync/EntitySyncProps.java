package doggytalents.common.entity.datasync;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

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

        private final List<SyncEntry<?>> entries = new ArrayList<>();

        public <T> Builder entry(EntitySyncCodec<T> codec, Supplier<T> initialValue) {
            final int id = this.entries.size();
            this.entries.add(new SyncEntry<>(codec, initialValue, id));
            return this;
        }

        public EntitySyncProps build() {
            return new EntitySyncProps(this.entries.toArray(SyncEntry<?>[]::new));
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
    }
}