# Plataformas, versiones y compatibilidad

## Árbol de plataformas (servidor)

```
Bukkit (API)          ← solo API, sin implementación usable hoy
 └─ CraftBukkit (impl) ← implementación base (obsoleta de facto)
     └─ Spigot         ← CraftBukkit + parches/optimizaciones + Spigot API
         └─ Paper      ← fork de Spigot: más API, async chunks, Adventure, PDC, lifecycle API
             ├─ Purpur     ← fork de Paper: más config/features de gameplay. API-compatible con Paper
             ├─ Pufferfish ← fork de Paper enfocado en rendimiento
             └─ Folia      ← fork de Paper: multithreading regionizado (modelo de hilos DISTINTO)
```

**Regla de herencia de API:** un plugin de Bukkit corre en Spigot/Paper/Purpur. Uno que usa API de
Paper **no** corre en Spigot puro. Folia comparte la API de Paper pero **cambia el contrato de
hilos** (ver `folia.md`). Apunta a la API más baja que cubra lo que necesitas; sube a Paper solo si
usas algo exclusivo (Adventure nativo, lifecycle API, async chunk, mejor PDC).

## plugin vs mod vs proxy

| Tipo | Corre en | API | Carga |
|---|---|---|---|
| **Plugin** | Server (Bukkit/Spigot/Paper/Folia...) | Bukkit/Paper API | El server carga el jar en runtime. No modifica el cliente. |
| **Mod** | Cliente y/o server con mod loader | Fabric/Forge/NeoForge API | Loader inyecta en el juego. Puede tocar lógica interna y, a veces, el cliente. |
| **Proxy** | Delante de los servers (BungeeCord/Velocity) | Bungee/Velocity API | Enruta jugadores entre backends. No es un server de mundo. |

No mezclar API: un plugin Bukkit **no** corre en un proxy ni en un mod loader, y viceversa. Si el
usuario dice "plugin" pero describe algo que toca el cliente, aclara plugin vs mod antes de seguir.

## Matriz versión / Java / API

| MC | Java mínimo | `api-version` | Notas |
|---|---|---|---|
| 1.8 – 1.16.5 | 8 | 1.13 (desde 1.13) | Legacy. Materiales por ID/byte en ≤1.12. Sin Adventure nativo. |
| 1.17 – 1.17.1 | 16 | 1.17 | Java saltó a 16. |
| 1.18 – 1.18.2 | 17 | 1.18 | |
| 1.19 – 1.19.4 | 17 | 1.19 | |
| 1.20 – 1.20.4 | 17 | 1.20 | |
| 1.20.5 – 1.20.6 | 21 | 1.20 | Paper userdev pasa a **Mojang mappings** (mojmap) en runtime. |
| 1.21 – 1.21.x | 21 | 1.21 | |

`api-version` en `plugin.yml` declara contra qué API se compiló el comportamiento; ponlo acorde a la
build objetivo. Paper 1.20.5+ recomienda `paper-plugin.yml` (ver `plugins.md`).

## Coordenadas Maven de las API (repos en `gradle.md`)

- **Paper:** `io.papermc.paper:paper-api:<MC>-R0.1-SNAPSHOT` (ej. `1.21.4-R0.1-SNAPSHOT`).
- **Spigot:** `org.spigotmc:spigot-api:<MC>-R0.1-SNAPSHOT`.
- **Folia:** `dev.folia:folia-api:<MC>-R0.1-SNAPSHOT`.
- **BungeeCord:** `net.md-5:bungeecord-api:<MC>-R0.1-SNAPSHOT`.
- **Velocity:** `com.velocitypowered:velocity-api:<ver>` (ej. `3.4.0-SNAPSHOT`).

Verifica la versión exacta disponible en el repo antes de fijarla; no inventes patches que no
existen. Para EssentialsX, FAWE, Geyser, PlaceholderAPI, etc., confirma compatibilidad con la
versión objetivo antes de asumirla.

## Mappings (resumen; detalle de mods en `mods.md`)

- **Spigot mappings:** nombres ofuscados parcialmente remapeados. NMS bajo `net.minecraft.server`.
- **Mojang mappings (mojmap):** nombres oficiales de Mojang. Paper userdev los usa desde 1.20.5.
- Tocar NMS ata el plugin a una versión exacta y a un set de mappings. Evítalo salvo necesidad real
  (CLAUDE.md: evitar multi-version NMS pesado). Si hay que tocar NMS, usa `paperweight-userdev`
  (ver `gradle.md`) y avisa del costo de mantenimiento por versión.

## Cómo decidir la plataforma objetivo (preguntar si no está claro)

1. ¿Modifica el cliente o registra contenido nuevo (bloques/items/entidades)? → **mod**.
2. ¿Enruta jugadores entre servers? → **proxy**.
3. ¿Extiende un server con comandos/eventos/gameplay sin tocar el cliente? → **plugin**.
4. Para plugin: ¿Spigot (máxima compat) o Paper (más API)? ¿Debe correr en Folia?
