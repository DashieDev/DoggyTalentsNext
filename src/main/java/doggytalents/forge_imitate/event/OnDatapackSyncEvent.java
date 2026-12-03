package doggytalents.forge_imitate.event;

import java.util.stream.Stream;

import net.minecraft.server.level.ServerPlayer;

public class OnDatapackSyncEvent extends Event {

    private final ServerPlayer targetPlayer;

    public OnDatapackSyncEvent(ServerPlayer targetPlayer) {
        this.targetPlayer = targetPlayer;
    }


    public Stream<ServerPlayer> getRelevantPlayers() {
        return Stream.of(this.targetPlayer);
    }
}
