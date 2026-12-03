package doggytalents;

import doggytalents.forge_imitate.event.FabricTempEventFinishRegisterFix;
import net.fabricmc.api.DedicatedServerModInitializer;

public class DoggyTalentsNextEntryDedicatedServer implements DedicatedServerModInitializer {

    @Override
    public void onInitializeServer() {
        FabricTempEventFinishRegisterFix.onFinish();
    }
    
}
