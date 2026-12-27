package doggytalents.forge_imitate.event;

import doggytalents.DoggyTalentsNextEntry;
import doggytalents.common.network.DTNNetworkHandler;
import doggytalents.forge_imitate.atrrib.ForgeMod;
import doggytalents.forge_imitate.network.ForgeImitatePackets;

public class ForgeCommonSetup {
    
    public static void init() {
        DTNNetworkHandler.init();
        ForgeImitatePackets.init();
        EventHandlerRegisterer.init();
        DoggyTalentsNextEntry.MOD_BUS.finishRegister();
        FabricTempEventFinishRegisterFix.onFinish();
        ForgeMod.init();
        fireServerReloadListenerRegisterEvent();
        fireAttributeEvent();
    }

    public static void fireServerReloadListenerRegisterEvent() {
        DoggyTalentsNextEntry.MOD_BUS.post(new AddReloadListenerEvent());
    }

    public static void fireAttributeEvent() {
        DoggyTalentsNextEntry.MOD_BUS.post(new EntityAttributeCreationEvent());
    }

}
