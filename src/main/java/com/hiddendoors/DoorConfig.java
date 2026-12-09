package com.hiddendoors;

import net.minecraftforge.common.ForgeConfigSpec;

public class DoorConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.ConfigValue<String> REQUIRED_TEAM;
    public static final ForgeConfigSpec.BooleanValue CONSUME_KEY;

    public static final ForgeConfigSpec.ConfigValue<String> DEFENDER_TEAM;
    public static final ForgeConfigSpec.ConfigValue<String> ATTACKER_TEAM;
    public static final ForgeConfigSpec.DoubleValue DEFEND_MIN_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue DEFEND_MAX_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue PRESS_STEP;
    public static final ForgeConfigSpec.IntValue COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<String> DEFENDER_EMOTE_COMMAND;
    public static final ForgeConfigSpec.ConfigValue<String> ATTACKER_EMOTE_COMMAND;
    public static final ForgeConfigSpec.ConfigValue<String> STOP_EMOTE_COMMAND;
    public static final ForgeConfigSpec.DoubleValue CAMERA_HEIGHT;
    public static final ForgeConfigSpec.DoubleValue CAMERA_DISTANCE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("keys");
        REQUIRED_TEAM = b.comment("Team (scoreboard) que puede usar las llaves para abrir por primera vez una puerta.",
                "Vacio = cualquiera puede usar las llaves.")
                .define("requiredTeam", "blue");
        CONSUME_KEY = b.comment("Si es true, la llave (bone / bone_meal / string) se gasta al abrir la puerta por primera vez.",
                "Los jugadores en creativo nunca la gastan.")
                .define("consumeKey", true);
        b.pop();

        b.push("struggle");
        DEFENDER_TEAM = b.comment("Team que defiende la puerta con la tecla G.").define("defenderTeam", "blue");
        ATTACKER_TEAM = b.comment("Team que forcejea contra el defensor (solo si ya hay un defensor).").define("attackerTeam", "red");
        DEFEND_MIN_DISTANCE = b.comment("Distancia minima (en bloques, desde la hitbox de la puerta) para poder pulsar G. Evita estar pegado a la puerta.")
                .defineInRange("defendMinDistance", 0.5D, 0.0D, 5.0D);
        DEFEND_MAX_DISTANCE = b.comment("Distancia maxima (en bloques, desde la hitbox de la puerta) para poder pulsar G.")
                .defineInRange("defendMaxDistance", 1.6D, 0.5D, 8.0D);
        PRESS_STEP = b.comment("Cuanto mueve la barra cada pulsacion de ESPACIO (1.0 = barra completa).")
                .defineInRange("pressStep", 0.035D, 0.005D, 0.5D);
        COOLDOWN_SECONDS = b.comment("Segundos que el perdedor del forcejeo no puede volver a intentarlo en esa puerta.")
                .defineInRange("cooldownSeconds", 3, 0, 600);
        b.pop();

        b.push("emotes");
        DEFENDER_EMOTE_COMMAND = b.comment("Comando que se ejecuta (como consola) cuando un azul empieza a defender. %player% = nombre del jugador.",
                "Ajustalo a la sintaxis real de morpher. Vacio = no ejecuta nada.")
                .define("defenderStartCommand", "morpher %player% play defend_door true forced");
        ATTACKER_EMOTE_COMMAND = b.comment("Igual, pero para el rojo que forcejea.")
                .define("attackerStartCommand", "morpher %player% play defend_door true forced");
        STOP_EMOTE_COMMAND = b.comment("Comando que se ejecuta cuando un jugador deja de defender / forcejear.")
                .define("stopCommand", "morpher %player% stop");
        b.pop();

        b.push("camera");
        CAMERA_HEIGHT = b.comment("Altura de la camara cenital sobre el centro de la puerta (solo cliente).")
                .defineInRange("cameraHeight", 4.2D, 1.0D, 16.0D);
        CAMERA_DISTANCE = b.comment("Distancia horizontal de la camara hacia el lado del defensor (solo cliente).")
                .defineInRange("cameraDistance", 2.6D, 0.0D, 16.0D);
        b.pop();

        SPEC = b.build();
    }
}
