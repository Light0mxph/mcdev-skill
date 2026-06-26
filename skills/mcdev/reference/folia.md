# Folia — threading regionizado

Folia parte el mundo en **regiones independientes**, cada una con su propio hilo de tick. **No hay
un único main thread.** Esto invalida casi todo el código que asume el modelo single-thread de
Bukkit. Si el objetivo incluye Folia, estas reglas son obligatorias.

## La regla central

**Solo puedes leer/escribir el estado (chunks, entidades, bloques) que pertenece a la región que se
está ticando en tu hilo actual.** Tocar estado de otra región desde el hilo equivocado = data race
o crash. Para actuar sobre una `Location` o entidad, **agenda en el scheduler correcto** y deja que
Folia ejecute tu tarea en el hilo dueño de esa región.

## Los cuatro schedulers

| Scheduler | Obtener con | Para qué | Unidad de tiempo |
|---|---|---|---|
| **GlobalRegionScheduler** | `Bukkit.getGlobalRegionScheduler()` | Estado global del juego: hora, clima, daylight cycle | ticks |
| **RegionScheduler** | `Bukkit.getRegionScheduler()` | Tareas atadas a una `Location`/chunk concreto | ticks |
| **AsyncScheduler** | `Bukkit.getAsyncScheduler()` | Trabajo off-region thread-safe (I/O, cálculo puro) | `TimeUnit` |
| **EntityScheduler** | `entity.getScheduler()` | Tareas atadas a una entidad (la entidad cambia de región) | ticks |

### GlobalRegionScheduler
```java
Bukkit.getGlobalRegionScheduler().run(plugin, task -> {
    world.setStorm(true); // estado global del mundo
});
Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> tick(), 1L, 20L);
```

### RegionScheduler — por Location o por chunk
```java
Bukkit.getRegionScheduler().execute(plugin, location, () -> {
    location.getBlock().setType(Material.STONE); // corre en el hilo dueño de esa región
});
Bukkit.getRegionScheduler().runDelayed(plugin, world, chunkX, chunkZ, t -> {...}, 20L);
```

### AsyncScheduler — I/O y cómputo, nunca toca API de mundo
```java
Bukkit.getAsyncScheduler().runNow(plugin, task -> {
    String data = db.query();                 // off-thread: OK
    // volver a la región de la entidad/location para tocar la API:
    player.getScheduler().run(plugin, t -> player.sendMessage(data), null);
});
// fixed rate usa TimeUnit, NO ticks:
Bukkit.getAsyncScheduler().runAtFixedRate(plugin, t -> flush(), 5, 5, TimeUnit.SECONDS);
```

### EntityScheduler — el `retired` no es opcional
```java
entity.getScheduler().run(plugin, task -> {
    entity.setVelocity(vec);
}, () -> { /* retired: la entidad se removió antes de ejecutar */ });
```
El callback `retired` corre si la entidad deja de existir antes de la tarea. Manéjalo (o `null` si
no hay nada que limpiar), no lo ignores por defecto.

## Prohibido en Folia

- ❌ `Bukkit.getScheduler()` (BukkitScheduler global) y `new BukkitRunnable().runTask*` → Folia lanza
  `UnsupportedOperationException` en la mayoría de sus métodos. **No existe** el scheduler global de Bukkit.
- ❌ Tocar bloques/entidades/chunks de una región distinta a la que ticka tu hilo.
- ❌ Estado mutable compartido entre regiones sin sincronización (mapas, colas, contadores estáticos).
- ❌ `entity.teleport(loc)` síncrono cruzando regiones → usa **`entity.teleportAsync(loc)`** (devuelve `CompletableFuture<Boolean>`).
- ❌ Asumir que un `@EventHandler` corre en "el main thread": corre en el hilo de la región dueña del chunk/entidad del evento.

## Alternativas correctas (mapeo Bukkit → Folia)

| Bukkit | Folia |
|---|---|
| `getScheduler().runTask(p, r)` | `getRegionScheduler().execute(p, location, r)` o `getGlobalRegionScheduler().execute(p, r)` |
| `runTaskLater(p, r, d)` | `getRegionScheduler().runDelayed(p, loc, t->r, d)` |
| `runTaskTimer(p, r, d, period)` | `getRegionScheduler().runAtFixedRate(p, loc, t->r, d, period)` |
| `runTaskAsynchronously(p, r)` | `getAsyncScheduler().runNow(p, t->r)` |
| tarea sobre una entidad | `entity.getScheduler().run(p, t->r, retired)` |
| `player.teleport(loc)` | `player.teleportAsync(loc)` |

## Detectar Folia en runtime (para soporte dual)
```java
public static boolean isFolia() {
    try {
        Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
        return true;
    } catch (ClassNotFoundException e) {
        return false;
    }
}
```
Para un plugin que debe correr en Paper **y** Folia, abstrae el scheduling detrás de una interfaz y
elige implementación según `isFolia()`. No dupliques lógica de negocio.

## Estado compartido seguro

Usa estructuras concurrentes (`ConcurrentHashMap`, `AtomicInteger`, colas concurrentes) para datos
tocados desde varias regiones, o confina cada dato a una sola región. Nunca un `HashMap` plano
mutado desde varios hilos de región.

## Declarar soporte

`folia-supported: true` en `plugin.yml` / `paper-plugin.yml`. **Solo** si de verdad cumple todo lo
anterior. Declararlo en falso provoca corrupción de estado y crashes intermitentes difíciles de
depurar. Ante la duda, no lo declares y dilo.
