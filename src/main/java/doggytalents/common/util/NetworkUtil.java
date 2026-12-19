package doggytalents.common.util;

import doggytalents.DoggyRegistries;
import doggytalents.DoggyTalents;
import doggytalents.api.DoggyTalentsAPI;
import doggytalents.api.registry.Accessory;
import doggytalents.api.registry.TalentOption;
import doggytalents.api.registry.Talent;
import doggytalents.common.entity.datasync.EntitySyncProps;
import doggytalents.common.variant.DogVariant;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public class NetworkUtil {
    
    // public static StreamCodec
    //     <RegistryFriendlyByteBuf, Talent> 
    //     TALENT_STREAM_CODEC = ByteBufCodecs.registry(DoggyRegistries.Keys.TALENTS_REGISTRY);

    // public static StreamCodec
    //     <RegistryFriendlyByteBuf, Accessory> 
    //     ACCESSORY_CODEC = ByteBufCodecs.registry(DoggyRegistries.Keys.ACCESSORIES_REGISTRY);

    // public static StreamCodec
    //     <RegistryFriendlyByteBuf, DogVariant> 
    //     DOG_VARIANT_CODEC = ByteBufCodecs.registry(DoggyRegistries.Keys.DOG_VARIANT);
    
    // public static StreamCodec
    //     <RegistryFriendlyByteBuf, TalentOption<?>> 
    //     TALENT_OPTION_CODEC = ByteBufCodecs.registry(DoggyRegistries.Keys.TALENT_OPTION);

    // public static StreamCodec
    //     <RegistryFriendlyByteBuf, SoundEvent> 
    //     SOUND_EVENT_CODEC = ByteBufCodecs.registry(Registries.SOUND_EVENT);

    // public static StreamCodec
    //     <RegistryFriendlyByteBuf, EntitySyncProps> 
    //     ENTITY_SYNC_PROPS_CODEC = ByteBufCodecs.registry(DoggyRegistries.Keys.ENTITY_SYNC_PROPS);

    public static void writeTalentToBuf(FriendlyByteBuf buf, Talent val) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // TALENT_STREAM_CODEC.encode(reg_buf, val);
        buf.writeRegistryIdUnsafe(DoggyTalentsAPI.TALENTS.get(), val);
    }

    public static Talent readTalentFromBuf(FriendlyByteBuf buf) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // return TALENT_STREAM_CODEC.decode(reg_buf);
        return buf.readRegistryIdUnsafe(DoggyTalentsAPI.TALENTS.get());
    }

    public static void writeAccessoryToBuf(FriendlyByteBuf buf, Accessory val) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // ACCESSORY_CODEC.encode(reg_buf, val);
        buf.writeRegistryIdUnsafe(DoggyTalentsAPI.ACCESSORIES.get(), val);
    }

    public static Accessory readAccessoryFromBuf(FriendlyByteBuf buf) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // return ACCESSORY_CODEC.decode(reg_buf);
        return buf.readRegistryIdUnsafe(DoggyTalentsAPI.ACCESSORIES.get());
    }

    public static void writeTalentOptionToBuf(FriendlyByteBuf buf, TalentOption<?> val) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // TALENT_OPTION_CODEC.encode(reg_buf, val);
        buf.writeRegistryIdUnsafe(DoggyTalentsAPI.TALENT_OPTIONS.get(), val);
    }

    public static TalentOption<?> readTalentOptionFromBuf(FriendlyByteBuf buf) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // return TALENT_OPTION_CODEC.decode(reg_buf);
        return buf.readRegistryIdUnsafe(DoggyTalentsAPI.TALENT_OPTIONS.get());
    }

    public static void writeItemToBuf(FriendlyByteBuf buf, ItemStack stack) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // ItemStack.OPTIONAL_STREAM_CODEC.encode(reg_buf, stack);
        buf.writeItemStack(stack, true);
    }

    public static ItemStack readItemFromBuf(FriendlyByteBuf buf) {  
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // return ItemStack.OPTIONAL_STREAM_CODEC.decode(reg_buf);
        return buf.readItem();
    }

    // public static <T> void writeRegistryId(FriendlyByteBuf buf, ResourceKey<Registry<T>> regKey, T val) {
    //     var regBuf = (RegistryFriendlyByteBuf) buf;
    //     var reg = regBuf.registryAccess().registryOrThrow(regKey);
    //     int id = reg.getIdOrThrow(val);
    //     regBuf.writeInt(id);
    // }

    // public static <T> T readRegistryId(FriendlyByteBuf buf, ResourceKey<Registry<T>> regKey) {
    //     var regBuf = (RegistryFriendlyByteBuf) buf;
    //     var reg = regBuf.registryAccess().registryOrThrow(regKey);
    //     int id = regBuf.readInt();

    //     return reg.byIdOrThrow(id);
    // }

    public static void writeDogVariantToBuf(FriendlyByteBuf buf, DogVariant val) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // DOG_VARIANT_CODEC.encode(reg_buf, val);
        buf.writeRegistryIdUnsafe(DoggyRegistries.DOG_VARIANT.get(), val);
    }

    public static DogVariant readDogVariantFromBuf(FriendlyByteBuf buf) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // return DOG_VARIANT_CODEC.decode(reg_buf);
        return buf.readRegistryIdUnsafe(DoggyRegistries.DOG_VARIANT.get());
    }

    public static void writeSoundEventToBuf(FriendlyByteBuf buf, SoundEvent val) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // SOUND_EVENT_CODEC.encode(reg_buf, val);
        buf.writeRegistryIdUnsafe(ForgeRegistries.SOUND_EVENTS, val);
    }

    public static SoundEvent readSoundEventFromBuf(FriendlyByteBuf buf) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // return SOUND_EVENT_CODEC.decode(reg_buf);
        return buf.readRegistryIdUnsafe(ForgeRegistries.SOUND_EVENTS);
    }

    public static void writeEntitySyncPropsToBuf(FriendlyByteBuf buf, EntitySyncProps val) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // ENTITY_SYNC_PROPS_CODEC.encode(reg_buf, val);
        buf.writeRegistryIdUnsafe(DoggyRegistries.ENTITY_SYNC_PROPS.get(), val);
    }

    public static EntitySyncProps readEntitySyncPropsFromBuf(FriendlyByteBuf buf) {
        // var reg_buf = (RegistryFriendlyByteBuf) buf;
        // return ENTITY_SYNC_PROPS_CODEC.decode(reg_buf);
        return buf.readRegistryIdUnsafe(DoggyRegistries.ENTITY_SYNC_PROPS.get());
    }

}
