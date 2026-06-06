package es.shiroh.leaksentinel_bukkit.commands;

// Comando de recarga para Bukkit - Permite recargar la configuración del plugin

import es.shiroh.leaksentinel_bukkit.LeakSentinelBukkit;
import es.shiroh.leaksentinel_bukkit.utils.ChatUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class ReloadCommand implements CommandExecutor {

    private final LeakSentinelBukkit plugin;

    public ReloadCommand(LeakSentinelBukkit plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("leaksentinel.reload")) {
            Component prefix = ChatUtils.translateLegacyColorCodes(plugin.getConfig().getString("plugin-prefix", "[LeakSentinel] "));
            Component noPermMessage = ChatUtils.translateLegacyColorCodes("&cYou do not have permission to use this command.");
            sender.sendMessage(prefix.append(noPermMessage));
            return true;
        }

        plugin.reloadPluginConfig();

        Component prefix = ChatUtils.translateLegacyColorCodes(plugin.getConfig().getString("plugin-prefix", "[LeakSentinel] "));
        Component reloadMessage = ChatUtils.translateLegacyColorCodes("&aConfiguration reloaded successfully.");
        sender.sendMessage(prefix.append(reloadMessage));

        return true;
    }
}
