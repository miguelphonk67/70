# Hidden Doors (Forge 1.20.1)

Puertas como entidades (2 de ancho x 3 de alto) que se abren con llaves.

| Puerta    | Entidad                      | Llave                 |
|-----------|------------------------------|-----------------------|
| X         | `hiddendoors:cross_door`     | `minecraft:bone`      |
| Triangulo | `hiddendoors:triangle_door`  | `minecraft:bone_meal` |
| Cuadrado  | `hiddendoors:square_door`    | `minecraft:string`    |

- Solo el team `blue` puede usar las llaves (config `requiredTeam`, vacio = cualquiera).
- Una vez abierta, cualquiera (de cualquier team) la abre y la cierra con clic derecho.
- Mientras no se ha abierto, flota el icono del mouse (clic derecho) delante de la puerta.
- Se colocan con los items de la pestana creativa "Puertas Ocultas" o con
  `/summon hiddendoors:cross_door ~ ~ ~ {Rotation:[0f,0f]}` (la rotacion se ajusta a 0/90/180/270).
- Crear el team: `/team add blue` y `/team join blue <jugador>`.
- Creativo: golpear una puerta la elimina. `/kill @e[type=hiddendoors:cross_door]` tambien sirve.
- Config en `config/hiddendoors-common.toml`: `requiredTeam`, `consumeKey`.

Requiere GeckoLib 4 (forge 1.20.1) en la carpeta mods.
