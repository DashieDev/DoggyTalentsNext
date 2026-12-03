package doggytalents.forge_imitate.event;

import java.util.stream.Stream;

import doggytalents.forge_imitate.event.util.ModBusEvent;
import net.minecraft.server.level.ServerPlayer;

public class OnDatapackSyncEvent extends Event implements ModBusEvent {

    private final ServerPlayer targetPlayer;

    public OnDatapackSyncEvent(ServerPlayer targetPlayer) {
        this.targetPlayer = targetPlayer;
    }


    public Stream<ServerPlayer> getRelevantPlayers() {
        return Stream.of(this.targetPlayer);
    }
}
