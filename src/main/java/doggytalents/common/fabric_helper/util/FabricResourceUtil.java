package doggytalents.common.fabric_helper.util;

import java.nio.file.Path;
import java.util.Optional;

import doggytalents.common.lib.Constants;
import net.fabricmc.loader.api.FabricLoader;

public class FabricResourceUtil {
    
    public static Optional<Path> getBundledModResource(String assetPath) {
        return getBundledModResource(Constants.MOD_ID, assetPath);
    }
    
    public static Optional<Path> getBundledModResource(String modId, String assetPath) {

        final var full_path = "assets/" + modId + "/" + assetPath;
    
        return FabricLoader.getInstance()
            .getModContainer(modId)
            .flatMap(container -> container.findPath(full_path));
    }

}
