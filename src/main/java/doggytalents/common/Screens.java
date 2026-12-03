package doggytalents.common;

import doggytalents.DoggyItems;
import doggytalents.DoggyTalents;
import doggytalents.api.inferface.AbstractDog;
import doggytalents.common.block.tileentity.FoodBowlTileEntity;
import doggytalents.common.entity.Dog;
import doggytalents.common.fabric_helper.entity.network.container_sync.FabricMenuProviderExtension;
import doggytalents.common.fabric_helper.entity.network.container_sync.data.IntArrayData;
import doggytalents.common.fabric_helper.entity.network.container_sync.data.IntData;
import doggytalents.common.fabric_helper.entity.network.container_sync.data.ItemAndSlotData;
import doggytalents.common.inventory.container.DogArmorContainer;
import doggytalents.common.inventory.container.DogInventoriesContainer;
import doggytalents.common.inventory.container.DoggyToolsMenu;
import doggytalents.common.inventory.container.PackPuppyContainer;
import doggytalents.common.inventory.container.TreatBagContainer;
import doggytalents.forge_imitate.network.NetworkHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class Screens {

    public static class PackPuppyContainerProvider implements MenuProvider {

        private AbstractDog dog;

        public PackPuppyContainerProvider(AbstractDog dogIn) {
            this.dog = dogIn;
        }

        @Override
        public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
            return new PackPuppyContainer(windowId, inventory, this.dog);
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("container.doggytalents.pack_puppy");
        }
    }

    public static class DogInventoriesContainerProvider implements MenuProvider, FabricMenuProviderExtension {

        private List<Dog> dogs;

        public DogInventoriesContainerProvider(List<Dog> dogIn) {
            this.dogs = dogIn;
        }

        @Override
        public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
            return new DogInventoriesContainer(windowId, inventory, this.dogs);
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("container.doggytalents.dog_inventories");
        }

        @Override
        public boolean shouldTriggerClientSideContainerClosingOnOpen() {
            return false;
        }
    }

    public static class TreatBagContainerProvider implements MenuProvider {

        private ItemStack stack;
        private int slotId;

        public TreatBagContainerProvider(ItemStack stackIn, int slotId) {
            this.stack = stackIn;
            this.slotId = slotId;
        }

        @Override
        public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
            return new TreatBagContainer(windowId, inventory, this.slotId, this.stack);
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("container.doggytalents.treat_bag");
        }
    }

    public static class DogArmorContainerProvider implements MenuProvider {

        private Dog dog;

        public DogArmorContainerProvider(Dog dog) {
            this.dog = dog;
        }

        @Override
        public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
            return new DogArmorContainer(windowId, inventory, dog);
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("container.doggytalents.dog_armor");
        }
    }

    public static class DoggyToolsMenuProvider implements MenuProvider {

        private Dog dog;

        public DoggyToolsMenuProvider(Dog dog) {
            this.dog = dog;
        }

        @Override
        public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
            return new DoggyToolsMenu(windowId, inventory, dog);
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("container.doggytalents.doggy_tools");
        }
    }

    public static void openPackPuppyScreen(ServerPlayer player, Dog dogIn) {
        if (!dogIn.canInteract(player))
            return;
        if (dogIn.isDoingFine()) {
            NetworkHooks.openScreen(player, new PackPuppyContainerProvider(dogIn), IntData.class, () -> {
                return new IntData(dogIn.getId());
            });
        }
    }

    public static void openDogInventoriesScreen(ServerPlayer player, List<Dog> dogIn, boolean doCloseContainer) {
        if (!dogIn.isEmpty()) {
            if (doCloseContainer)
                player.doCloseContainer();
            NetworkHooks.openScreen(player, new DogInventoriesContainerProvider(dogIn), IntArrayData.class, () -> {
                var list = new ArrayList<Integer>(dogIn.size());
                for (Dog dog : dogIn) {
                    list.add(dog.getId());
                }
                return new IntArrayData(list);
            });
        }
    }

    public static void openFoodBowlScreen(ServerPlayer player, FoodBowlTileEntity foodBowl) {
        NetworkHooks.openScreen(player, foodBowl, foodBowl.getBlockPos());
    }

    public static void openTreatBagScreen(ServerPlayer player, ItemStack stackIn, int slotId) {
        if (stackIn.getItem() == DoggyItems.TREAT_BAG.get()) {
            NetworkHooks.openScreen(player, new TreatBagContainerProvider(stackIn, slotId), ItemAndSlotData.class, () -> {
                return new ItemAndSlotData(stackIn, slotId);
            });
        }
    }

    public static void openArmorScreen(ServerPlayer player, Dog dogIn) {
        if (!dogIn.canInteract(player))
            return;
        if (dogIn.isDoingFine() && dogIn.getDogLevel(DoggyTalents.DOGGY_ARMOR) > 0) {
            NetworkHooks.openScreen(player, new DogArmorContainerProvider(dogIn), IntData.class, () -> {
                return new IntData(dogIn.getId());
            });
        }
    }

    public static void openDoggyToolsScreen(ServerPlayer player, Dog dogIn) {
        if (!dogIn.canInteract(player))
            return;
        if (dogIn.isDoingFine() && dogIn.getDogLevel(DoggyTalents.DOGGY_TOOLS) > 0) {
            NetworkHooks.openScreen(player, new DoggyToolsMenuProvider(dogIn), IntData.class, () -> {
                return new IntData(dogIn.getId());
            });
        }
    }

}
