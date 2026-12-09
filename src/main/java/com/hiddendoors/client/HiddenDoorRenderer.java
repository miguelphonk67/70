package com.hiddendoors.client;

import com.hiddendoors.HiddenDoorEntity;
import com.hiddendoors.HiddenDoors;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class HiddenDoorRenderer extends GeoEntityRenderer<HiddenDoorEntity> {
    private static final ResourceLocation MOUSE_ICON = new ResourceLocation(HiddenDoors.MODID, "textures/misc/right_click.png");
    private static final ResourceLocation G_ICON = new ResourceLocation(HiddenDoors.MODID, "textures/misc/g.png");

    public HiddenDoorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HiddenDoorModel());
        this.shadowRadius = 0.0F;
    }

    /** Rotacion propia: la puerta siempre se orienta segun su yaw (0/90/180/270), sea o no un LivingEntity. */
    @Override
    protected void applyRotations(HiddenDoorEntity door, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        float yaw = Mth.rotLerp(partialTick, door.yRotO, door.getYRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
    }

    @Override
    public void render(HiddenDoorEntity door, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        super.render(door, entityYaw, partialTick, poseStack, buffer, packedLight);
        if (door.isDefended()) {
            renderIcon(door, partialTick, poseStack, buffer, G_ICON);        // forcejeo: aparece la G
        } else if (!door.isUnlocked()) {
            renderIcon(door, partialTick, poseStack, buffer, MOUSE_ICON);    // sin abrir: clic derecho
        }
    }

    /** Icono flotando delante de la puerta, del lado de quien la mira. */
    private void renderIcon(HiddenDoorEntity door, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                            ResourceLocation texture) {
        Vec3 cam = this.entityRenderDispatcher.camera.getPosition();
        double ex = Mth.lerp(partialTick, door.xo, door.getX());
        double ez = Mth.lerp(partialTick, door.zo, door.getZ());
        double dx = cam.x - ex;
        double dz = cam.z - ez;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4D) return;
        dx /= len;
        dz /= len;

        float age = door.tickCount + partialTick;
        float scale = 0.55F + 0.04F * Mth.sin(age * 0.15F);

        poseStack.pushPose();
        poseStack.translate(dx * 0.75D, 1.5D + 0.05D * Mth.sin(age * 0.1F), dz * 0.75D);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(scale, scale, scale);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        vertex(vc, m, n, -0.5F, -0.5F, 0.0F, 1.0F);
        vertex(vc, m, n, 0.5F, -0.5F, 1.0F, 1.0F);
        vertex(vc, m, n, 0.5F, 0.5F, 1.0F, 0.0F);
        vertex(vc, m, n, -0.5F, 0.5F, 0.0F, 0.0F);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float u, float v) {
        vc.vertex(m, x, y, 0.0F)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(n, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
