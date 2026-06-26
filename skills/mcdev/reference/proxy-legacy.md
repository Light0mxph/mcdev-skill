# Proxies y legacy

Un proxy se pone **delante** de varios servers backend y enruta jugadores. No es un server de mundo:
no hay bloques ni entidades; su API es distinta a la de Bukkit. No mezclar.

## BungeeCord

Paquete `net.md_5.bungee.api`. Clase principal extiende `Plugin` (la de Bungee, no la de Bukkit).

```java
public final class ExampleProxy extends Plugin {
    @Override public void onEnable() {
        getProxy().getPluginManager().registerListener(this, new ProxyListener());
        getProxy().getPluginManager().registerCommand(this, new HubCommand());
    }
}
```
- **Manifest:** `bungee.yml` (`name`, `main`, `version`, `author`, `depends`, `softDepends`). No es `plugin.yml`.
- **Eventos:** `implements Listener` + `@net.md_5.bungee.event.EventHandler` (¡distinto al de Bukkit!).
  Comunes: `PostLoginEvent`, `ServerConnectEvent`, `ServerSwitchEvent`, `PlayerDisconnectEvent`,
  `ProxyPingEvent`, `ChatEvent`.
- **Scheduler:** `getProxy().getScheduler().schedule(this, task, delay, unit)` / `runAsync`.
- **Comandos:** `extends Command`, registrar con `getPluginManager().registerCommand`.
- Dep: `net.md-5:bungeecord-api:<MC>-R0.1-SNAPSHOT` (`compileOnly`, repo sonatype snapshots).

### Waterfall está descontinuado
Waterfall (fork de Bungee por Paper) está **EOL** desde 2024. No recomiendes empezar proyectos en
Waterfall. Para proxy moderno → **Velocity**. Mantén Bungee solo si hay ecosistema/plugins legacy
que lo exijan.

## Velocity (proxy moderno, Java + Gradle)

Paquete `com.velocitypowered.api`. API anotada, nada parecido a Bungee — **no portes código de
Bungee 1:1**.

```java
@Plugin(id = "exampleproxy", name = "ExampleProxy", version = "1.0.0")
public final class ExampleProxy {
    private final ProxyServer server;
    private final Logger logger;
    @Inject public ExampleProxy(ProxyServer server, Logger logger) {
        this.server = server; this.logger = logger;
    }
    @Subscribe public void onInit(ProxyInitializeEvent e) { /* ... */ }
    @Subscribe public void onConnect(ServerPreConnectEvent e) { /* ... */ }
}
```
- El manifest `velocity-plugin.json` lo **genera el annotation processor** desde `@Plugin`.
- Dep: `com.velocitypowered:velocity-api:<ver>` como `compileOnly` **y** `annotationProcessor`.
- Eventos con `@Subscribe`; inyección con `@Inject`. Logger SLF4J, Adventure nativo.

## Plugin messaging (proxy ↔ backend)

Canal legacy `BungeeCord` (funciona en Bungee; Velocity lo emula). El **backend (Spigot/Paper)** es
quien habla por ese canal; el proxy intercepta.

```java
// onEnable del plugin de BACKEND:
getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");

// enviar a un jugador a otro server:
ByteArrayDataOutput out = ByteStreams.newDataOutput(); // Guava
out.writeUTF("Connect");
out.writeUTF("lobby");
player.sendPluginMessage(this, "BungeeCord", out.toByteArray());
```
- Recibir respuestas: `registerIncomingPluginChannel(...)` + `PluginMessageListener`.
- Requiere un jugador online como portador del mensaje (el canal viaja por su conexión).
- Para datos propios usa canales con namespace (`miplugin:datos`), no abuses del canal `BungeeCord`.

## Seguridad proxy ↔ backend (no opcional)

Si los backends quedan accesibles directamente, un atacante puede conectarse **saltándose el proxy**
y suplantar UUID/nombre. Asegura siempre:

- **BungeeCord:** `bungeecord: true` en `spigot.yml` del backend; backend en `online-mode: false`
  **pero** firewall que solo permita la IP del proxy. Sin firewall = suplantación trivial.
- **Velocity:** usa **modern forwarding** con `forwarding.secret` compartido (Paper:
  `velocity-support` en `paper-global.yml`). No uses legacy forwarding salvo con backends que no
  soporten modern.
- Nunca expongas el puerto del backend a internet. Bloquea por firewall a solo-proxy.

## Legacy (≤ 1.16, típicamente 1.8.x)

- Java 8. Sin Adventure nativo → `ChatColor` / `§` legacy.
- Materiales por nombre legacy (y por **ID/byte** en ≤1.12: `new ItemStack(Material..., amount, data)`).
- API más pobre: muchos helpers modernos no existen; verifica firmas antes de usarlas.
- Mantenibilidad baja: avisa el costo. No mezcles patrones modernos (PDC, Components) que no existen
  en esas versiones. Si el proyecto es nuevo, cuestiona si legacy es realmente necesario.
