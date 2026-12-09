package com.hiddendoors;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HiddenDoors.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static final byte ACTION_KEY_G = 0;
    public static final byte ACTION_SPACE = 1;

    public static void register() {
        CHANNEL.registerMessage(0, ActionPacket.class, ActionPacket::encode, ActionPacket::decode, ActionPacket::handle);
    }

    /** Cliente -> servidor: el jugador pulso G o ESPACIO. */
    public static class ActionPacket {
        private final byte action;

        public ActionPacket(byte action) {
            this.action = action;
        }

        public static void encode(ActionPacket msg, FriendlyByteBuf buf) {
            buf.writeByte(msg.action);
        }

        public static ActionPacket decode(FriendlyByteBuf buf) {
            return new ActionPacket(buf.readByte());
        }

        public static void handle(ActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                if (msg.action == ACTION_KEY_G) DoorActions.onKeyG(player);
                else if (msg.action == ACTION_SPACE) DoorActions.onSpace(player);
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
