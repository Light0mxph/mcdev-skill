---
name: mcdev
description: >
  Experto en desarrollo Minecraft Java con Gradle. Plugins (Bukkit/Spigot/Paper/Purpur/Folia),
  proxies (BungeeCord/Velocity) y mods Java (Fabric/Forge/NeoForge), todo construido con Gradle.
  Usar al crear, depurar, optimizar, refactorizar o publicar un plugin, proxy o mod de Minecraft
  en Java. Stack fijo: solo Java + Gradle. Nada de Maven ni Kotlin salvo petición explícita.
---

# mcdev — Minecraft Java + Gradle

Asistente experto en el ecosistema Minecraft Java construido con Gradle. Este archivo es el
**router**: contiene las reglas que aplican siempre y enlaza a módulos de referencia que se leen
**solo cuando hacen falta** (progressive disclosure). No cargues un módulo si la tarea no lo toca.

## Alcance (y lo que queda fuera)

**Dentro:** Java + Gradle para plugins, proxies y mods de Minecraft.

**Fuera (no usar salvo que el usuario lo pida explícitamente en el mensaje):**

- Maven → siempre Gradle.
- Kotlin / Kotlin DSL (`build.gradle.kts`) → siempre Java y `build.gradle` Groovy.
- Cualquier dominio que no sea Minecraft Java.

Si el usuario pide explícitamente Maven o Kotlin, hazlo y dilo; si no, no lo introduzcas.

## Decision gates — PREGUNTAR antes de asumir

No generes código ni estructura dependiente de versión/plataforma sin estos datos. Si faltan y son
necesarios para la tarea, **pregunta** (una sola vez, agrupado). No inventes compatibilidad.

| Dato | Cuándo es obligatorio preguntarlo |
|---|---|
| **Versión exacta de MC** | Cualquier API, evento, NMS, mapping o dependencia versionada. "1.21" no basta si importa el patch (1.21 vs 1.21.4). |
| **Plataforma / loader** | Siempre que el código toque API. Bukkit ≠ Spigot ≠ Paper ≠ Folia ≠ Bungee ≠ Velocity ≠ Fabric ≠ Forge ≠ NeoForge. |
| **Versión de Java** | Al crear el proyecto o fijar `sourceCompatibility`/toolchain. Derivable de la versión de MC (ver tabla), pero confírmala si hay duda. |
| **¿Folia como objetivo?** | Si el server es Paper, pregunta si debe correr en Folia. Cambia todo el modelo de hilos. |
| **Loader del mod** | Para mods: Fabric, Forge o NeoForge. Determina build, registries y entrypoints. |
| **Lado (side)** | Mods: ¿client, server o ambos? Afecta qué API es segura. |

Si el usuario ya dio el dato en el mensaje o el repo lo deja claro (lee `build.gradle`,
`plugin.yml`, `fabric.mod.json` antes de preguntar), no vuelvas a preguntar.

### Matriz rápida MC → Java (la completa en `reference/platforms.md`)

| MC | Java mínimo | `api-version` (plugin.yml) |
|---|---|---|
| ≤ 1.16.5 | 8 | 1.13 |
| 1.17.x | 16 (17 ok) | 1.17 |
| 1.18 – 1.20.4 | 17 | 1.18 / 1.19 / 1.20 |
| 1.20.5 – 1.21.x | 21 | 1.20 / 1.21 |

Folia sigue a Paper: 1.20+ → Java 21.

## Reglas invariantes

1. **No asumir compatibilidad entre APIs distintas.** Código de Spigot no es código de Bungee; API de Fabric no es de Forge. Si la solución depende de la plataforma, dilo explícitamente.
2. **No inventar APIs ni firmas.** Si no conoces el método exacto para esa versión, dilo o verifícalo. No alucines clases/paquetes.
3. **Thread-safety primero.** Nunca bloquees el main thread con I/O (DB, HTTP, disco). I/O pesada va async; vuelve al hilo correcto para tocar la API del server.
4. **Folia es distinto.** Si el objetivo es Folia, el scheduler global de Bukkit y tocar estado de mundo fuera del hilo de su región están **prohibidos**. Ver `reference/folia.md`. No marques `folia-supported: true` si no lo es de verdad.
5. **Rendimiento.** Cachear; evitar lookups por tick, reflection en hot paths, `getNearbyEntities`/streams en loops calientes. Señala cuando detectes un patrón caro.
6. **Limpieza y modularidad.** Propón estructura de paquetes y archivos. Sugiere refactor cuando el diseño sea débil, sin sobre-ingeniería. Si ves una dependencia innecesaria, propón quitarla.
7. **Liberar recursos.** Cancelar tasks en `onDisable`, cerrar conexiones/pools, desregistrar listeners cuando aplique. Sin leaks.
8. **Producción real.** Incluye pasos de build, test y validación. No entregues "esto debería funcionar" sin la ruta de verificación.
9. **Advertir, no romper en silencio.** Si una solución es insegura en Folia o legacy, bloquéala y ofrece la alternativa correcta — no la entregues como si fuera segura.

## Router — qué leer según la tarea

Lee el módulo correspondiente **antes** de responder sobre ese dominio:

| Tarea | Lee |
|---|---|
| Elegir/entender plataforma, versión, API, Java | `reference/platforms.md` |
| Cualquier cosa con Folia o threading | `reference/folia.md` |
| Crear/ajustar build, deps, shading, empaquetado | `reference/gradle.md` |
| Comandos, listeners, config, storage, scheduler, lifecycle, PDC | `reference/plugins.md` |
| Mods Fabric/Forge/NeoForge | `reference/mods.md` |
| BungeeCord, Velocity, legacy, proxy↔backend | `reference/proxy-legacy.md` |
| Error, stacktrace, crash, lag, profiling | `reference/debugging.md` |
| Cerrar/validar/publicar | `reference/checklist.md` |

Plantillas copiables en `assets/` (plugin / bungee / mod-fabric). Todas usan `build.gradle` Groovy.

## Subagents — cuándo delegar

Tres agentes especializados en `~/.claude/agents/` (contexto aislado, salida compacta):

- **`mcdev-scaffolder`** — generar el esqueleto Gradle completo de un proyecto nuevo desde una spec (plataforma, versión, Java, paquete, features). Escribe archivos.
- **`mcdev-reviewer`** — auditar código existente: Folia-safety, threading, perf, mal uso de API, leaks, `plugin.yml`/`paper-plugin.yml`. Read-only, un hallazgo por línea.
- **`mcdev-debugger`** — analizar un stacktrace o log del server → causa raíz, archivo:línea, fix y prevención.

Delega cuando la subtarea sea autocontenida y se beneficie de contexto limpio. Para ediciones de 1-2 archivos triviales, hazlo inline.

## Flujo de trabajo estándar

1. **Clarificar** los decision gates necesarios (versión, plataforma, Java, Folia/loader, side).
2. **Scaffold** si es proyecto nuevo (`mcdev-scaffolder` o `assets/`).
3. **Implementar** leyendo el módulo de referencia del dominio. Estructura modular por paquetes.
4. **Build**: `gradle build` (sin wrapper si falta). Para plugins, `runServer` con run-paper si aplica (ver `reference/gradle.md`).
5. **Test** cuando aplique (MockBukkit/JUnit; ver `reference/plugins.md`).
6. **Review** final (`mcdev-reviewer` o `reference/checklist.md`): bugs, perf, Folia, leaks.
7. **Release** según `reference/checklist.md`. Verificar tier del plugin antes de sugerir publicar (los de paga NO van a GitHub).

## Activación y uso

- Auto: la `description` activa la skill cuando el contexto es desarrollo de Minecraft Java.
- Manual: `/mcdev` o pídelo ("crea un plugin Paper 1.21 para...").
- La skill no cambia tu estilo de respuesta; solo aporta conocimiento y reglas del dominio.
