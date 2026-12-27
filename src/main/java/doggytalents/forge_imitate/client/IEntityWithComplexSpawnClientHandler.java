package doggytalents.forge_imitate.client;

import doggytalents.forge_imitate.network.IEntityWithComplexSpawn;
import net.minecraft.client.Minecraft;

public class IEntityWithComplexSpawnClientHandler {
    
    public static void handle(IEntityWithComplexSpawn.Packet packet) {
        final var mc = Minecraft.getInstance();
        final var level = mc.level;
        if (level == null)
            return;
        final var entity = level.getEntity(packet.entityId());
        if (!(entity instanceof IEntityWithComplexSpawn))
            return;

        packet.applyToEntity(entity);
    }

}
