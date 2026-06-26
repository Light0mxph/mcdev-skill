package com.example.proxy;

import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.event.EventHandler;

/**
 * Plugin de proxy BungeeCord de ejemplo generado por mcdev.
 *
 * OJO: la API de Bungee NO es la de Bukkit. 'Plugin', 'Listener' y '@EventHandler' son los de
 * net.md_5.bungee, no los de org.bukkit. Para proxy nuevo, considera Velocity (ver
 * reference/proxy-legacy.md). Asegura el forwarding proxy↔backend (no opcional).
 */
public final class ExampleProxyPlugin extends Plugin implements Listener {

    @Override
    public void onEnable() {
        getProxy().getPluginManager().registerListener(this, this);
        getLogger().info("ExampleProxy habilitado");
    }

    @EventHandler
    public void onPostLogin(PostLoginEvent event) {
        ProxiedPlayer player = event.getPlayer();
        getLogger().info("Conectado al proxy: " + player.getName());
    }
}
