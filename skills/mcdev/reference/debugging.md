# Debugging y performance

## Leer un stacktrace del server

1. Ve al fondo: la última línea `Caused by:` suele ser la causa raíz real.
2. Atribuye el plugin: busca tu paquete (`com.example...`) en la traza. La primera línea con tu
   paquete es normalmente dónde se originó.
3. El server suele prefijar `[TuPlugin] ... ` y, en Paper, nombra el plugin culpable al cargar/tickear.
4. Reproduce con el caso mínimo. No adivines a ciegas.

## Errores comunes → causa → fix

| Error | Causa | Fix |
|---|---|---|
| `NoClassDefFoundError` / `ClassNotFoundException` de una lib tuya | la lib no se empaquetó | `implementation` + `shadowJar` con relocate (ver `gradle.md`) |
| `IllegalStateException: Asynchronous <...>!` | tocaste API de Bukkit (entidad/mundo) fuera del main thread | vuelve al main con `runTask` (Bukkit) o al scheduler de región/entidad (Folia) |
| `UnsupportedOperationException` desde `BukkitScheduler` | usaste el scheduler global de Bukkit en **Folia** | usa Region/Async/Entity scheduler (`folia.md`) |
| `IllegalPluginAccessException: ... while disabled` | agendaste una task durante `onDisable`/plugin deshabilitado | no agendes en disable; cancela ahí, no programes |
| `NullPointerException` en `getCommand("x")` | el comando no está en `plugin.yml` | declara `commands:` en `plugin.yml` |
| `Invalid plugin.yml` / no carga | falta `main`, `name`, o YAML mal indentado | valida `plugin.yml`; `main` = ruta completa de la clase |
| `NoSuchMethodError` / `NoSuchFieldError` | compilaste contra una API distinta a la del runtime | alinea la versión de `paper-api`/`spigot-api` con el server |
| `UnsupportedClassVersionError` (class file version 65.0) | jar compilado con Java más nuevo que el del server (65 = Java 21) | baja el toolchain o sube el JRE del server |
| `ClassCastException` con `CraftXxx` | mismatch de versión NMS / mappings | recompila contra la versión exacta; revisa paperweight |
| Evento "no dispara" | listener no registrado, clase de evento equivocada, o `ignoreCancelled` lo salta | `registerEvents`; verifica la clase y la priority |
| Mod: `NoClassDefFoundError net.minecraft.client...` en server | código de cliente en el lado común | aísla con entrypoint client / `@OnlyIn(Dist.CLIENT)` (`mods.md`) |
| `Plugin already initialized` / doble carga | instancia estática mal manejada o doble registro | un solo registro; cuidado con `static` y reloads |

## Reloads
`/reload` rompe muchos plugins (classloaders colgando, leaks, listeners duplicados). Para depurar,
**reinicia el server**, no uses `/reload`. Si un bug solo aparece tras `/reload`, casi siempre es el
reload, no tu plugin.

## Performance / lag

**Mide antes de optimizar.** Herramientas:
- **spark** (recomendado): `/spark profiler` (CPU sampling), `/spark tps`, `/spark health`,
  `/spark profiler --timeout 60`. Da el árbol de llamadas con el % real de tiempo.
- Paper timings v2 existió pero spark lo reemplaza en builds modernos.
- **Watchdog**: si ves `A single server tick took N seconds` / "Server thread dump" → el main thread
  se bloqueó. Casi siempre **I/O síncrona** (DB/HTTP/disco) o un loop infinito en un evento/task.

### Asesinos de TPS típicos
- I/O síncrona en el main thread (DB, HTTP, `File.save` por tick) → async (`plugins.md`/`folia.md`).
- Lookups por tick: recalcular lo mismo cada tick en vez de cachear.
- `world.getNearbyEntities` / `getEntities` en loops calientes o por jugador por tick.
- Reflection en hot path → cachea `Method`/`Field` o evítala.
- Eventos de alta frecuencia sin filtro temprano (`PlayerMoveEvent`, `BlockPhysicsEvent`).
- Logging por tick.
- Cargar chunks sin querer (`getBlockAt` en chunk no cargado fuerza carga síncrona).
- En Folia: contención por sincronización mal puesta entre regiones.

### Patrón de fix
1. `spark profiler` bajo carga real → identifica el método caro.
2. ¿Es I/O? → async. ¿Es recálculo? → cachea. ¿Es por-tick innecesario? → baja la frecuencia o
   dispara por evento.
3. Re-mide. Confirma que el TPS subió; no asumas.

## Más información cuando no alcanza
- Revisa `logs/latest.log` completo, no solo la línea final.
- Sube el nivel de log de tu plugin detrás de un flag de config (`debug: true`).
- Reproduce en un server limpio (`gradle runServer`) para descartar conflictos con otros plugins.
- Aísla quitando plugins hasta que el bug desaparezca (bisección).
