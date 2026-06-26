package com.example.plugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Plugin de ejemplo (mínimo y autocontenido) generado por mcdev.
 *
 * En un proyecto real, separa el comando y el listener en paquetes command/ y listener/
 * (ver reference/plugins.md). Aquí van juntos solo para que el ejemplo sea un único archivo.
 *
 * Si el objetivo es Folia, NO uses el scheduler de Bukkit: revisa reference/folia.md.
 */
public final class ExamplePlugin extends JavaPlugin implements Listener, CommandExecutor {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        getCommand("example").setExecutor(this);
        getLogger().info("Habilitado. saludo=" + getConfig().getString("saludo"));
    }

    @Override
    public void onDisable() {
        getServer().getScheduler().cancelTasks(this); // liberar tasks pendientes
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().sendMessage(getConfig().getString("saludo", "Hola"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Solo jugadores.");
            return true;
        }
        if (!player.hasPermission("example.use")) {
            player.sendMessage("Sin permiso.");
            return true;
        }
        player.sendMessage("Ejecutado /example");
        return true;
    }
}
