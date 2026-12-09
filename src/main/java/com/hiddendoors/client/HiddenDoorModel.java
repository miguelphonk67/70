package com.hiddendoors.client;

import com.hiddendoors.HiddenDoorEntity;
import com.hiddendoors.HiddenDoors;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class HiddenDoorModel extends GeoModel<HiddenDoorEntity> {
    @Override
    public ResourceLocation getModelResource(HiddenDoorEntity door) {
        return new ResourceLocation(HiddenDoors.MODID, "geo/entity/" + door.getKind().id + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(HiddenDoorEntity door) {
        return new ResourceLocation(HiddenDoors.MODID, "textures/entity/" + door.getKind().texture + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(HiddenDoorEntity door) {
        return new ResourceLocation(HiddenDoors.MODID, "animations/hidden_door.animation.json");
    }
}
