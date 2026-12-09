package com.hiddendoors;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HiddenDoors.MODID);

    public static final RegistryObject<EntityType<HiddenDoorEntity>> CROSS_DOOR = register(DoorKind.CROSS);
    public static final RegistryObject<EntityType<HiddenDoorEntity>> TRIANGLE_DOOR = register(DoorKind.TRIANGLE);
    public static final RegistryObject<EntityType<HiddenDoorEntity>> SQUARE_DOOR = register(DoorKind.SQUARE);

    public static EntityType<HiddenDoorEntity> byKind(DoorKind kind) {
        return switch (kind) {
            case CROSS -> CROSS_DOOR.get();
            case TRIANGLE -> TRIANGLE_DOOR.get();
            case SQUARE -> SQUARE_DOOR.get();
        };
    }

    private static RegistryObject<EntityType<HiddenDoorEntity>> register(DoorKind kind) {
        return ENTITIES.register(kind.id, () -> EntityType.Builder
                .<HiddenDoorEntity>of((type, level) -> new HiddenDoorEntity(type, level, kind), MobCategory.MISC)
                .sized(2.0F, 3.0F)
                .clientTrackingRange(10)
                .updateInterval(20)
                .fireImmune()
                .build(HiddenDoors.MODID + ":" + kind.id));
    }
}
