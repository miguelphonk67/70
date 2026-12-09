package com.hiddendoors;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum DoorKind {
    CROSS("cross_door", "hiddendoorcross", Items.BONE),
    TRIANGLE("triangle_door", "hiddendoortriangle", Items.BONE_MEAL),
    SQUARE("square_door", "hiddendoorsquare", Items.STRING);

    public final String id;
    public final String texture;
    public final Item key;

    DoorKind(String id, String texture, Item key) {
        this.id = id;
        this.texture = texture;
        this.key = key;
    }
}
