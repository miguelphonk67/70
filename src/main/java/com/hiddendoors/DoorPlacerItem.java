package com.hiddendoors;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

/** Coloca una puerta como entidad. La puerta queda perpendicular a la direccion en que mira el jugador. */
public class DoorPlacerItem extends Item {
    private final RegistryObject<EntityType<HiddenDoorEntity>> type;

    public DoorPlacerItem(Properties props, RegistryObject<EntityType<HiddenDoorEntity>> type) {
        super(props);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;

        Player player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        int quarter = player == null ? 0 : Math.floorMod(Math.round(player.getYRot() / 90.0F), 4);
        float yaw = quarter * 90.0F;
        boolean alongX = quarter % 2 == 0;

        // la puerta mide 2 de ancho: se centra en el borde entre dos bloques
        Vec3 hit = ctx.getClickLocation();
        double x = alongX ? Math.round(hit.x) : pos.getX() + 0.5D;
        double z = alongX ? pos.getZ() + 0.5D : Math.round(hit.z);

        HiddenDoorEntity door = type.get().create(level);
        if (door == null) return InteractionResult.FAIL;
        door.moveTo(x, pos.getY(), z, yaw, 0.0F);
        level.addFreshEntity(door);

        if (player == null || !player.getAbilities().instabuild) {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }
}
