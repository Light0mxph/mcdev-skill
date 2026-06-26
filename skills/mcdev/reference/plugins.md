# Plugins Bukkit/Spigot/Paper

Si el objetivo es Folia, cruza cada sección con `folia.md` (scheduler y thread-safety cambian).

## Clase principal y lifecycle

```java
public final class ExamplePlugin extends JavaPlugin {
    @Override public void onLoad()   { /* antes de cargar mundos */ }
    @Override public void onEnable() { /* registrar comandos, listeners, abrir storage */ }
    @Override public void onDisable(){ /* cancelar tasks, cerrar pools, flush */ }
}
```
Una sola instancia. **No** hagas god-class: la principal solo orquesta (registra y cablea). La
lógica vive en paquetes `command/ listener/ config/ storage/ service/ util/`.

## Comandos + tab completion

**Clásico (portable, Bukkit/Spigot/Paper):** declara en `plugin.yml` y cablea en `onEnable`.
```java
public final class HealCommand implements CommandExecutor, TabCompleter {
    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (!(s instanceof Player p)) { s.sendMessage("Solo jugadores."); return true; }
        if (!p.hasPermission("example.heal")) { p.sendMessage("Sin permiso."); return true; }
        p.setHealth(20.0);
        return true; // false = muestra el usage de plugin.yml
    }
    @Override public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        return a.length == 1 ? List.of("self", "all") : Collections.emptyList();
    }
}
// onEnable:
getCommand("heal").setExecutor(new HealCommand());
getCommand("heal").setTabCompleter(new HealCommand());
```
**Brigadier (Paper 1.20.6+):** registro vía `getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, ...)`.
Da argumentos tipados y mejor tab-complete, pero es Paper-only y atado a versión. Úsalo solo si lo
piden o si el tipado complejo lo justifica; si no, el clásico es más portable.

## Listeners y eventos

```java
public final class JoinListener implements Listener {
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onJoin(PlayerJoinEvent e) {
        e.getPlayer().sendMessage(Component.text("Bienvenido"));
    }
}
// onEnable:
getServer().getPluginManager().registerEvents(new JoinListener(), this);
```
- `priority`: LOWEST→MONITOR. **MONITOR es solo para observar**, no modifiques el evento ahí.
- `ignoreCancelled = true` para saltarte eventos ya cancelados.
- No hagas trabajo pesado en eventos de alta frecuencia (`PlayerMoveEvent`, `BlockPhysicsEvent`):
  filtra temprano (ej. ignora si `from.block == to.block`) y caché lo que puedas.

## Config

`config.yml` va en `src/main/resources/`. En `onEnable`:
```java
saveDefaultConfig();                 // copia el config.yml si no existe
int radius = getConfig().getInt("radius", 5);   // siempre default
// recargar:
reloadConfig();
```
Para varios archivos:
```java
File f = new File(getDataFolder(), "data.yml");
YamlConfiguration data = YamlConfiguration.loadConfiguration(f);
data.set("key", value);
data.save(f);     // I/O en disco → hazlo async si es frecuente
```
Valida tipos y rangos al leer; no confíes en que el admin puso valores correctos.

## Persistencia / storage

| Opción | Cuándo | Cuidado |
|---|---|---|
| YAML | poca data, config-like | I/O síncrona: async si es frecuente; no para alta concurrencia |
| **PDC** | data atada a item/entidad/bloque/chunk/world | persiste con el objeto; no para datos globales |
| SQLite | single-server, relacional | un solo writer; serializa escrituras |
| MySQL/MariaDB + HikariCP | multi-server, relacional | **siempre async**; shade+relocate Hikari |

**Toda DB I/O fuera del main thread.** Patrón Bukkit:
```java
getServer().getScheduler().runTaskAsynchronously(this, () -> {
    var rows = repo.load(uuid);                                  // async: DB
    getServer().getScheduler().runTask(this, () -> apply(rows)); // main: API de Bukkit
});
```
En Folia, sustituye por `AsyncScheduler` + `EntityScheduler`/`RegionScheduler` (ver `folia.md`).

### PDC (PersistentDataContainer)
```java
NamespacedKey key = new NamespacedKey(this, "uses");
ItemMeta meta = item.getItemMeta();
meta.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, 3);
item.setItemMeta(meta);
int uses = meta.getPersistentDataContainer()
    .getOrDefault(key, PersistentDataType.INTEGER, 0);
```
Sobrevive a reinicios. Ideal para marcar items/entidades sin un storage externo.

## Scheduler y tareas async (Bukkit, NO Folia)

```java
BukkitTask task = getServer().getScheduler().runTaskTimer(this, () -> tick(), 0L, 20L); // 20 ticks = 1s
// SIEMPRE cancelar en onDisable:
task.cancel();
```
- API de Bukkit (mundo/entidades) **solo** en el main thread. Async únicamente para I/O/cálculo.
- Guarda los `BukkitTask`/IDs y cancélalos en `onDisable` para no dejar tareas colgando.

## Inventories / GUIs

Identifica tus menús con un `InventoryHolder` propio, **no** por título ni por slot:
```java
public final class MenuHolder implements InventoryHolder {
    private Inventory inv;
    @Override public Inventory getInventory() { return inv; }
}
// en InventoryClickEvent:
if (e.getInventory().getHolder() instanceof MenuHolder) { e.setCancelled(true); /* ... */ }
```
Cancela el click en GUIs para evitar que se roben items. No guardes estado del jugador en los slots.

## Permisos

Declara en `plugin.yml` (`permissions:` con `default: op|true|false` y `children`). Chequea con
`sender.hasPermission("example.heal")`. Nodos jerárquicos (`example.*`). Default sano: acciones
peligrosas → `op`.

## Dependencias entre plugins

`plugin.yml`: `depend:` (obligatoria, carga después) / `softdepend:` (opcional). En código:
```java
if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) { /* hook */ }
```
Para servicios (Vault, economía): `getServer().getServicesManager().getRegistration(Economy.class)`.
Nunca asumas que un plugin opcional está presente; degrada con gracia.

## Logging

- `getLogger().info(...)` — `java.util.logging`, portable.
- Paper: `getComponentLogger()` (Adventure) o `getSLF4JLogger()`. Sin códigos de color en logs.
- No spamees el log por tick. Nivel `FINE`/debug detrás de un flag de config.

## Testing

- **MockBukkit** + JUnit 5 para lógica que no necesita server real:
  `org.mockbukkit.mockbukkit:mockbukkit-v1.21:<ver>` (`testImplementation`).
  `MockBukkit.mock()` / `MockBukkit.load(ExamplePlugin.class)` / `MockBukkit.unmock()`.
- Integración real: `gradle runServer` (run-paper) y probar en vivo.
- Extrae la lógica de negocio a clases POJO testeables; no la entierres en listeners.

## plugin.yml vs paper-plugin.yml

`plugin.yml` clásico funciona en todos. `paper-plugin.yml` (Paper 1.20.5+) habilita carga moderna y
lifecycle API, pero **es Paper-only**. Si apuntas a Spigot, usa `plugin.yml`. No declares ambos con
contenido contradictorio. Ejemplos en `assets/plugin/`.
