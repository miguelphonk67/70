package com.hiddendoors;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HiddenDoors.MODID)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("hiddendoors")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("summon")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[]{"cross", "triangle", "square"}, b))
                                .then(Commands.argument("rotation", IntegerArgumentType.integer(0, 270))
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[]{"0", "90", "180", "270"}, b))
                                        .executes(c -> summon(c, c.getSource().getPosition()))
                                        .then(Commands.argument("pos", Vec3Argument.vec3())
                                                .executes(c -> summon(c, Vec3Argument.getVec3(c, "pos")))))))
                .then(Commands.literal("reset")
                        .executes(c -> reset(c, -1.0D))
                        .then(Commands.argument("radius", DoubleArgumentType.doubleArg(0.5D))
                                .executes(c -> reset(c, DoubleArgumentType.getDouble(c, "radius"))))));
    }

    private static int summon(CommandContext<CommandSourceStack> ctx, Vec3 pos) {
        String type = StringArgumentType.getString(ctx, "type").toLowerCase();
        int rotation = IntegerArgumentType.getInteger(ctx, "rotation");

        DoorKind kind;
        switch (type) {
            case "cross", "x" -> kind = DoorKind.CROSS;
            case "triangle" -> kind = DoorKind.TRIANGLE;
            case "square" -> kind = DoorKind.SQUARE;
            default -> {
                ctx.getSource().sendFailure(Component.translatable("command.hiddendoors.bad_type"));
                return 0;
            }
        }
        if (rotation % 90 != 0) {
            ctx.getSource().sendFailure(Component.translatable("command.hiddendoors.bad_rotation"));
            return 0;
        }

        ServerLevel level = ctx.getSource().getLevel();
        HiddenDoorEntity door = ModEntities.byKind(kind).create(level);
        if (door == null) return 0;
        door.moveTo(pos.x, pos.y, pos.z, rotation, 0.0F);
        level.addFreshEntity(door);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.hiddendoors.summoned"), true);
        return 1;
    }

    /** radius < 0 = todas las puertas (tambien las de chunks descargados, que se reinician al cargar). */
    private static int reset(CommandContext<CommandSourceStack> ctx, double radius) {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();
        boolean all = radius < 0.0D;
        if (all) DoorResetData.get(server).bump();

        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            if (!all && level != source.getLevel()) continue;
            for (Entity e : level.getAllEntities()) {
                if (e instanceof HiddenDoorEntity door) {
                    if (!all && door.position().distanceToSqr(source.getPosition()) > radius * radius) continue;
                    door.resetState();
                    count++;
                }
            }
        }
        final int total = count;
        source.sendSuccess(() -> Component.translatable("command.hiddendoors.reset", total), true);
        return total;
    }
}
