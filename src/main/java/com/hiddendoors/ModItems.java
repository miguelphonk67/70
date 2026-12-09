package com.hiddendoors;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HiddenDoors.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HiddenDoors.MODID);

    public static final RegistryObject<Item> CROSS_PLACER = ITEMS.register("cross_door_placer",
            () -> new DoorPlacerItem(new Item.Properties(), ModEntities.CROSS_DOOR));
    public static final RegistryObject<Item> TRIANGLE_PLACER = ITEMS.register("triangle_door_placer",
            () -> new DoorPlacerItem(new Item.Properties(), ModEntities.TRIANGLE_DOOR));
    public static final RegistryObject<Item> SQUARE_PLACER = ITEMS.register("square_door_placer",
            () -> new DoorPlacerItem(new Item.Properties(), ModEntities.SQUARE_DOOR));

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.hiddendoors"))
            .icon(() -> new ItemStack(CROSS_PLACER.get()))
            .displayItems((params, out) -> {
                out.accept(CROSS_PLACER.get());
                out.accept(TRIANGLE_PLACER.get());
                out.accept(SQUARE_PLACER.get());
            })
            .build());
}
