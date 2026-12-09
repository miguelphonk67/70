package com.hiddendoors.client;

import com.hiddendoors.HiddenDoors;
import com.hiddendoors.ModEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = HiddenDoors.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final KeyMapping DEFEND_KEY = new KeyMapping("key.hiddendoors.defend",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.hiddendoors");

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CROSS_DOOR.get(), HiddenDoorRenderer::new);
        event.registerEntityRenderer(ModEntities.TRIANGLE_DOOR.get(), HiddenDoorRenderer::new);
        event.registerEntityRenderer(ModEntities.SQUARE_DOOR.get(), HiddenDoorRenderer::new);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(DEFEND_KEY);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("struggle", (gui, graphics, partialTick, width, height) ->
                StruggleClient.renderHud(graphics, width, height));
    }
}
