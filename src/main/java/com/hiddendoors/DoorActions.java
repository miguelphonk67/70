package com.hiddendoors;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Team;

import java.util.List;
import java.util.UUID;

/** Logica del servidor para las teclas G y ESPACIO. */
public class DoorActions {

    public static String teamName(Player p) {
        Team t = p.getTeam();
        return t == null ? "" : t.getName();
    }

    public static void message(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.RED), true);
    }

    /** Ejecuta un comando de la config como consola. %player% = nombre del jugador. */
    public static void runCommand(String template, ServerPlayer p) {
        if (template == null || template.isBlank()) return;
        MinecraftServer server = p.getServer();
        if (server == null) return;
        String cmd = template.replace("%player%", p.getGameProfile().getName());
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd);
    }

    public static HiddenDoorEntity findParticipation(ServerPlayer p) {
        UUID id = p.getUUID();
        List<HiddenDoorEntity> doors = p.serverLevel().getEntitiesOfClass(HiddenDoorEntity.class, p.getBoundingBox().inflate(10.0D));
        for (HiddenDoorEntity d : doors) {
            if (id.equals(d.getDefender().orElse(null)) || id.equals(d.getAttacker().orElse(null))) return d;
        }
        return null;
    }

    public static void onKeyG(ServerPlayer p) {
        HiddenDoorEntity mine = findParticipation(p);
        if (mine != null) {
            mine.playerPressedG(p);
            return;
        }

        String team = teamName(p);
        boolean blue = team.equals(DoorConfig.DEFENDER_TEAM.get());
        boolean red = team.equals(DoorConfig.ATTACKER_TEAM.get());
        if (!blue && !red) return;

        double min = DoorConfig.DEFEND_MIN_DISTANCE.get();
        double max = DoorConfig.DEFEND_MAX_DISTANCE.get();

        HiddenDoorEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (HiddenDoorEntity d : p.serverLevel().getEntitiesOfClass(HiddenDoorEntity.class, p.getBoundingBox().inflate(max + 2.0D))) {
            if (!d.verticallyInRange(p)) continue;
            double dist = d.horizontalDistanceTo(p);
            if (dist < bestDist) {
                bestDist = dist;
                best = d;
            }
        }
        if (best == null || best.isOpen()) return;

        if (bestDist < min) {
            message(p, "message.hiddendoors.too_close");
            return;
        }
        if (bestDist > max) {
            message(p, "message.hiddendoors.too_far");
            return;
        }

        if (blue) best.tryDefend(p);
        else best.tryAttack(p);
    }

    public static void onSpace(ServerPlayer p) {
        HiddenDoorEntity d = findParticipation(p);
        if (d != null) d.pressSpace(p);
    }
}
