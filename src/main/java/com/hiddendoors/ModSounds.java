package com.hiddendoors;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HiddenDoors.MODID);

    public static final RegistryObject<SoundEvent> DOOR_OPEN = register("door_open");
    public static final RegistryObject<SoundEvent> DOOR_CLOSE = register("door_close");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(HiddenDoors.MODID, name)));
    }
}
