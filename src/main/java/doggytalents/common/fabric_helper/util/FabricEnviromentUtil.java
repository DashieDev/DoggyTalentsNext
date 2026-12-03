package doggytalents.common.fabric_helper.util;

import net.fabricmc.loader.api.FabricLoader;

public class FabricEnviromentUtil {
    
    public static boolean isDevEnv() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }
    
}
