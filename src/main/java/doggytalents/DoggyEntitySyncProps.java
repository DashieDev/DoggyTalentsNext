package doggytalents;

import java.util.function.Supplier;

import doggytalents.common.entity.Dog;
import doggytalents.common.entity.datasync.EntitySyncProps;
import doggytalents.common.lib.Constants;
import doggytalents.forge_imitate.registry.DeferredRegister;

public class DoggyEntitySyncProps {
    
    public static final DeferredRegister<EntitySyncProps> ENTITY_SYNC_PROPS = DeferredRegister.create(() -> DoggyRegistries.ENTITY_SYNC_PROPS.get(), Constants.MOD_ID);
    
    public static final Supplier<EntitySyncProps> DOG = register("dog", () -> Dog.SYNC_PROPS);

    private static <T> Supplier<EntitySyncProps> register(final String name, final Supplier<EntitySyncProps> getter) {
        return ENTITY_SYNC_PROPS.register(name, getter);
    }

}
