package com.hiddendoors.client;

import com.hiddendoors.DoorConfig;
import com.hiddendoors.HiddenDoorEntity;
import com.hiddendoors.HiddenDoors;
import com.hiddendoors.ModNetwork;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Estado del cliente mientras el jugador defiende o forcejea una puerta. */
public class StruggleClient {
    private static final ResourceLocation SPACE = new ResourceLocation(HiddenDoors.MODID, "textures/misc/space.png");
    private static final ResourceLocation SPACE_PRESS = new ResourceLocation(HiddenDoors.MODID, "textures/misc/space_press.png");

    private static HiddenDoorEntity door;
    private static boolean iAmDefender;
    private static ArmorStand cameraEntity;
    private static boolean cameraActive;
    private static CameraType savedCameraType;
    private static int pressTicks;
    private static float lockYaw;

    public static boolean isActive() {
        return door != null;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null) {
            door = null;
            cameraActive = false;
            cameraEntity = null;
            return;
        }

        door = findMyDoor(mc, player);
        if (door == null) {
            deactivateCamera(mc);
            return;
        }

        UUID me = player.getUUID();
        iAmDefender = me.equals(door.getDefender().orElse(null));

        // mirar a la puerta y no poder girar
        Vec3 c = door.position();
        lockYaw = (float) (Mth.atan2(c.z - player.getZ(), c.x - player.getX()) * (180.0D / Math.PI)) - 90.0F;
        player.setYRot(lockYaw);
        player.setXRot(0.0F);
        player.yRotO = lockYaw;
        player.xRotO = 0.0F;
        player.yHeadRot = lockYaw;
        player.yHeadRotO = lockYaw;
        player.yBodyRot = lockYaw;
        player.yBodyRotO = lockYaw;

        updateCamera(mc, player);

        // ESPACIO (o la tecla de salto reasignada): duelo
        if (pressTicks > 0) pressTicks--;
        while (mc.options.keyJump.consumeClick()) {
            if (door.isStruggling()) {
                ModNetwork.CHANNEL.sendToServer(new ModNetwork.ActionPacket(ModNetwork.ACTION_SPACE));
                pressTicks = 4;
            }
        }
    }

    private static HiddenDoorEntity findMyDoor(Minecraft mc, LocalPlayer player) {
        UUID me = player.getUUID();
        List<HiddenDoorEntity> doors = mc.level.getEntitiesOfClass(HiddenDoorEntity.class, player.getBoundingBox().inflate(8.0D));
        for (HiddenDoorEntity d : doors) {
            if (me.equals(d.getDefender().orElse(null)) || me.equals(d.getAttacker().orElse(null))) return d;
        }
        return null;
    }

    // ---------------------------------------------------------------- camara

    private static void updateCamera(Minecraft mc, LocalPlayer player) {
        if (cameraEntity == null || cameraEntity.level() != mc.level) {
            cameraEntity = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            cameraEntity.setInvisible(true);
        }

        // el lado del defensor define desde donde se ve la escena
        Vec3 c = door.position().add(0.0D, 1.2D, 0.0D);
        boolean alongX = Math.abs(Mth.sin(door.getYRot() * Mth.DEG_TO_RAD)) < 0.5F;
        double nx = alongX ? 0.0D : 1.0D;
        double nz = alongX ? 1.0D : 0.0D;

        Player defender = door.getDefender().map(id -> mc.level.getPlayerByUUID(id)).orElse(player);
        if (defender == null) defender = player;
        double side = (defender.getX() - c.x) * nx + (defender.getZ() - c.z) * nz;
        double s = side >= 0.0D ? 1.0D : -1.0D;

        double dist = DoorConfig.CAMERA_DISTANCE.get();
        double height = DoorConfig.CAMERA_HEIGHT.get();
        double cx = c.x + nx * s * dist;
        double cy = c.y + height;
        double cz = c.z + nz * s * dist;

        double dx = c.x - cx;
        double dz = c.z - cz;
        double dy = c.y - cy;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(-dx, dz) * (180.0D / Math.PI));
        float pitch = (float) (-(Mth.atan2(dy, Math.max(horiz, 1.0E-4D)) * (180.0D / Math.PI)));

        cameraEntity.moveTo(cx, cy - cameraEntity.getEyeHeight(), cz, yaw, pitch);

        if (!cameraActive) {
            savedCameraType = mc.options.getCameraType();
            cameraActive = true;
        }
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.gameRenderer.setRenderHand(false);
        if (mc.getCameraEntity() != cameraEntity) mc.setCameraEntity(cameraEntity);
    }

    private static void deactivateCamera(Minecraft mc) {
        if (!cameraActive) return;
        cameraActive = false;
        mc.setCameraEntity(mc.player);
        mc.gameRenderer.setRenderHand(true);
        if (savedCameraType != null) mc.options.setCameraType(savedCameraType);
    }

    // ------------------------------------------------------------------- HUD

    public static void renderHud(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (door == null || mc.player == null || mc.options.hideGui) return;

        if (!door.isStruggling()) {
            if (iAmDefender) {
                g.drawCenteredString(mc.font, Component.translatable("hud.hiddendoors.defending"), w / 2, h / 2 + 30, 0xFFFFFFFF);
            }
            return;
        }

        int bw = 180;
        int bh = 12;
        int x = (w - bw) / 2;
        int y = h / 2 + 30;
        float progress = door.getProgress();
        int blueW = Mth.clamp(Math.round(bw * progress), 0, bw);

        g.fill(x - 2, y - 2, x + bw + 2, y + bh + 2, 0xFF000000);
        g.fill(x, y, x + blueW, y + bh, 0xFF3B7BFF);
        g.fill(x + blueW, y, x + bw, y + bh, 0xFFE23B3B);
        g.fill(x + bw / 2 - 1, y - 4, x + bw / 2 + 1, y + bh + 4, 0xAAFFFFFF);

        g.drawString(mc.font, Component.translatable("hud.hiddendoors.blue"), x, y - 14, 0xFF6FA0FF, true);
        Component red = Component.translatable("hud.hiddendoors.red");
        g.drawString(mc.font, red, x + bw - mc.font.width(red), y - 14, 0xFFFF6F6F, true);
        g.drawCenteredString(mc.font, Component.translatable("hud.hiddendoors.press_space"), w / 2, y - 14, 0xFFFFFFFF);

        // tecla ESPACIO, ampliada x1.5; se hunde unos ticks tras cada pulsacion
        boolean pressed = pressTicks > 0;
        ResourceLocation tex = pressed ? SPACE_PRESS : SPACE;
        int tw = pressed ? 90 : 74;
        int th = pressed ? 26 : 17;
        int dw = Math.round(tw * 1.5F);
        int dh = Math.round(th * 1.5F);
        g.blit(tex, (w - dw) / 2, y + bh + 8, dw, dh, 0.0F, 0.0F, tw, th, tw, th);
    }
}
