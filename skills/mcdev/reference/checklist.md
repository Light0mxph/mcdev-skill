# Checklist de validación y release

Antes de dar por terminado un proyecto, recorre lo que aplique. CLAUDE.md exige una revisión final
de bugs y rendimiento al cerrar cualquier proyecto.

## Build

- [ ] `gradle clean build` pasa sin errores ni warnings nuevos.
- [ ] Toolchain de Java alineado con la versión de MC objetivo (`platforms.md`).
- [ ] Si hay libs embebidas: `shadowJar` con **relocate** de cada una; jar final correcto en `build/libs/`.
- [ ] API del server en `compileOnly` (no empaquetada).
- [ ] Sin dependencias muertas ni repos inútiles en `build.gradle`.

## Manifest

- [ ] `plugin.yml`/`paper-plugin.yml`/`bungee.yml`/`fabric.mod.json` con `main`/entrypoint correcto.
- [ ] `api-version` acorde a la build (plugins).
- [ ] `depend`/`softdepend` declarados; el plugin degrada con gracia si falta un opcional.
- [ ] Comandos y permisos declarados y con defaults sanos.
- [ ] `folia-supported: true` **solo** si cumple de verdad las reglas de `folia.md`.

## Correctness

- [ ] No se asume compatibilidad entre APIs de plataformas distintas.
- [ ] No hay APIs/firmas inventadas; lo dudoso se verificó.
- [ ] Tasks canceladas en `onDisable`; pools/conexiones cerrados; listeners sin duplicar.
- [ ] Inputs de config validados (tipos, rangos, nulls).
- [ ] GUIs cancelan clicks; identificación por `InventoryHolder`, no por título/slot.

## Threading

- [ ] Toda I/O (DB/HTTP/disco frecuente) fuera del main thread.
- [ ] Se vuelve al hilo correcto antes de tocar la API del server (main en Bukkit; región/entidad en Folia).
- [ ] Folia: sin scheduler global de Bukkit; sin tocar estado de otra región; estado compartido es concurrente.

## Performance

- [ ] Sin lookups/recalcs por tick evitables (se cachea).
- [ ] Eventos de alta frecuencia filtran temprano.
- [ ] Sin reflection en hot paths.
- [ ] Perfilado con spark bajo carga si hay sospecha de lag; TPS confirmado.

## Test

- [ ] Lógica de negocio en POJOs testeables (no enterrada en listeners).
- [ ] Tests MockBukkit/JUnit donde aporten; pasan.
- [ ] Probado en server real (`gradle runServer`) en la versión/plataforma objetivo.
- [ ] Si soporta Folia y Paper: probado en **ambos**.

## Release

- [ ] Versión bumpeada (`gradle.properties`).
- [ ] **Verificar tier del plugin antes de publicar.** Los de **paga NO van a GitHub**; solo los GRATIS (CLAUDE.md). Comprobar antes de hacer push o sugerir publicar.
- [ ] Reutilización: ¿debería ir/usar algo de **AztrixInnovations** (lib compartida)? Revisar la copia local primero.
- [ ] Jar de distribución es el remapeado/shaded correcto, no el `-dev`/`-sources`.
- [ ] Mods: dependencias del loader y rango de versión de MC declarados (Modrinth/CurseForge).

## Nota de mantenimiento

- Esta skill es **viva**: actualiza la matriz de `platforms.md` cuando salga una versión nueva de MC
  (Java mínimo, `api-version`) y las versiones de plugins de Gradle en `gradle.md` (shadow, run-paper,
  paperweight) cuando cambien.
- Si una API que aquí se documenta cambia o se deprecia, corrige el módulo afectado — no dejes
  ejemplos obsoletos.
- Mantén los ejemplos de `assets/` compilando contra una versión soportada; son la fuente que copia
  el scaffolder.
- No agregues dominios fuera de Minecraft Java + Gradle. Si se necesita Maven/Kotlin puntual, que sea
  excepción explícita, no parte del núcleo de la skill.
