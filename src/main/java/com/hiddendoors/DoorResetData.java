package com.hiddendoors;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Contador global de "resets": las puertas en chunks descargados se reinician cuando vuelven a cargar. */
public class DoorResetData extends SavedData {
    private int epoch;

    public static DoorResetData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(DoorResetData::load, DoorResetData::new, "hiddendoors_reset");
    }

    public static DoorResetData load(CompoundTag tag) {
        DoorResetData d = new DoorResetData();
        d.epoch = tag.getInt("Epoch");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("Epoch", epoch);
        return tag;
    }

    public int epoch() {
        return epoch;
    }

    public void bump() {
        epoch++;
        setDirty();
    }
}
