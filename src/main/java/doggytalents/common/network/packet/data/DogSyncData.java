package doggytalents.common.network.packet.data;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import doggytalents.api.registry.AccessoryInstance;
import doggytalents.api.registry.TalentInstance;

public record DogSyncData(
    int dogId,
    Optional<List<TalentInstance>> talents,
    Optional<List<AccessoryInstance>> accessories,
    Optional<List<TalentInstance>> refreshOptions
) {
    
    public static DogSyncData of(int dogId, @Nullable List<TalentInstance> talents,
        @Nullable List<AccessoryInstance> accessories, @Nullable List<TalentInstance> refreshOptions) {
        return new DogSyncData(
            dogId, 
            Optional.ofNullable(talents), 
            Optional.ofNullable(accessories), 
            Optional.ofNullable(refreshOptions)
        );
    }
}
