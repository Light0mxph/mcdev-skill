# Mods Java con Gradle (Fabric / Forge / NeoForge)

Un mod **no** es un plugin: corre con un mod loader, puede tocar lógica interna del juego y, según
el caso, el cliente. Pregunta siempre **loader**, **versión de MC** y **side** antes de generar código.

## Elegir loader

| Loader | Gradle plugin | Versiones típicas | Manifest | Entrypoint |
|---|---|---|---|---|
| **Fabric** | `fabric-loom` | todas las modernas | `fabric.mod.json` | `ModInitializer` / `ClientModInitializer` |
| **Forge** | `ForgeGradle` o **ModDevGradle** | ≤ 1.20.1 (clásico) | `META-INF/mods.toml` | `@Mod` + event bus |
| **NeoForge** | **ModDevGradle** o NeoGradle | 1.20.2+ | `META-INF/neoforge.mods.toml` | `@Mod` + event bus |

No mezclar API entre loaders: código de Fabric no compila ni corre en Forge/NeoForge y viceversa.
NeoForge es el sucesor de Forge post-1.20.1; su API diverge de Forge aunque comparten raíces.

## Mappings

- **Yarn** — mappings comunitarios de Fabric (default en Loom).
- **Mojmap** — nombres oficiales de Mojang. Usable en Fabric y obligatorio de facto en Forge/Neo modernos.
- **Parchment** — mojmap + nombres de parámetros (mejor DX). Se añade sobre mojmap.
- **MCP/SRG** — Forge legacy.

El mapping determina los nombres de clases/métodos del juego en tu código. Fijarlo mal = no compila.

## Fabric (loader recomendado para empezar; `build.gradle` Groovy)

`fabric.mod.json` declara id, entrypoints y dependencias. Entrypoints separan lados:
```json
"entrypoints": {
  "main":   ["com.example.mod.ExampleMod"],
  "client": ["com.example.mod.ExampleModClient"]
}
```
Inicializador común vs cliente:
```java
public final class ExampleMod implements ModInitializer {           // ambos lados
    public static final String MODID = "examplemod";
    @Override public void onInitialize() { /* registrar contenido, eventos comunes */ }
}
public final class ExampleModClient implements ClientModInitializer { // SOLO cliente
    @Override public void onInitializeClient() { /* render, keybinds, HUD */ }
}
```
**Registro de contenido (1.19.3+):**
```java
public static final Item RUBY = Registry.register(
    Registries.ITEM,
    Identifier.of(MODID, "ruby"),
    new Item(new Item.Settings()));
```
Build file y `fabric.mod.json` completos en `assets/mod-fabric/`. Mixins (parcheo de clases del
juego) van en `<modid>.mixins.json` referenciado desde `fabric.mod.json` (`"mixins": [...]`).

## Forge / NeoForge (patrón estable; build vía MDK oficial)

Los `build.gradle` de Forge/NeoForge dependen del MDK y de la versión exacta; **no los escribas a
mano de memoria** — parte del **MDK oficial** (NeoForge MDK / Forge MDK) y ajústalo. Hoy
**ModDevGradle (MDG)** unifica el build para Forge y NeoForge en Gradle. Lo estable y portable es el
patrón de registro:
```java
@Mod(ExampleMod.MODID)
public final class ExampleMod {
    public static final String MODID = "examplemod";
    public static final DeferredRegister.Items ITEMS =
        DeferredRegister.createItems(MODID);                 // NeoForge
    public static final DeferredItem<Item> RUBY =
        ITEMS.registerSimpleItem("ruby");

    public ExampleMod(IEventBus modBus) {                    // NeoForge inyecta el bus
        ITEMS.register(modBus);
        modBus.addListener(this::commonSetup);
    }
    private void commonSetup(final FMLCommonSetupEvent e) { }
}
```
(En Forge clásico el `DeferredRegister` se obtiene con `DeferredRegister.create(ForgeRegistries.ITEMS, MODID)`
y se registra contra el `FMLJavaModLoadingContext` bus — confirma según versión.)

## Side (client vs server) — crítico

| | Fabric | Forge / NeoForge |
|---|---|---|
| Marcar client-only | entrypoint `client` / `@Environment(EnvType.CLIENT)` | `Dist.CLIENT` / `@OnlyIn(Dist.CLIENT)` / `DistExecutor` |
| Código común | `main` / `onInitialize` | `commonSetup` |
| Mod solo-server | sin entrypoint client | declarar side server en el manifest |

Llamar a clases de render/cliente (`MinecraftClient`, `net.minecraft.client.*`) desde código común
**crashea el servidor dedicado** (`NoClassDefFoundError`/`ClassNotFoundException`). Aísla todo lo de
cliente detrás del entrypoint/dist correcto.

## Recursos (assets/data)

`src/main/resources/`:
- `assets/<modid>/` — texturas, modelos, lang, sonidos (cliente).
- `data/<modid>/` — recipes, loot tables, tags, advancements (servidor).
- Genera lo repetitivo con **data generation** (datagen) en vez de escribir JSON a mano.

## Build, empaquetado y distribución

- `gradle build` → jar **remapeado** en `build/libs/` (Loom/MDG hacen el remap a mappings de runtime).
  Despliega ese, **no** el `-dev`/`-sources`.
- Distribución: Modrinth / CurseForge. Declara dependencias del loader y rango de versión de MC.

## Errores comunes (más en `debugging.md`)

- `ClassNotFoundException net.minecraft.client...` en server → código de cliente en el lado común.
- Mismatch de mappings/versión → no compila o crashea al cargar.
- Registro tardío (fuera del momento correcto del ciclo de registro) → contenido ausente o crash.
- Mezclar API de Forge y NeoForge → no compila.
