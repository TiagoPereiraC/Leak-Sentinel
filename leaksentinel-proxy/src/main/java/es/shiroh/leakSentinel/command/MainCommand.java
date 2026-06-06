package es.shiroh.leakSentinel.command;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import es.shiroh.leakSentinel.LeakSentinel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.List;

public class MainCommand implements SimpleCommand {
    private final LeakSentinel plugin;

    public MainCommand(LeakSentinel plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        String[] args = invocation.arguments();

        if (args.length == 0) {
            showHelp(invocation);
            return;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "status":
                executeStatus(invocation);
                break;
            case "reload":
                executeReload(invocation);
                break;
            default:
                showHelp(invocation);
                break;
        }
    }

    private void executeStatus(Invocation invocation) {
        if (!invocation.source().hasPermission("leaksentinel.status")) {
            invocation.source().sendMessage(plugin.getPluginPrefix().append(plugin.getNoPermissionMessage()));
            return;
        }

        String mode = plugin.isProxyMode() ? "PROXY" : "STANDALONE";
        Component statusModeText = Component.text("Running in " + mode + " mode.", NamedTextColor.GREEN);
        invocation.source().sendMessage(plugin.getPluginPrefix().append(statusModeText));

        invocation.source().sendMessage(Component.text("LeakSentinel Target Server Status:").color(NamedTextColor.YELLOW));

        List<String> targetServers = plugin.getAlertTargetServers();
        ProxyServer proxy = plugin.getProxyServer();

        if (targetServers == null || targetServers.isEmpty()) {
            invocation.source().sendMessage(Component.text("  No target servers configured.").color(NamedTextColor.GRAY));
        } else {
            for (String serverName : targetServers) {
                boolean isOnline = proxy.getServer(serverName).isPresent();
                Component serverStatusComponent;
                if (isOnline) {
                    serverStatusComponent = Component.text("  " + serverName + " - ").color(NamedTextColor.GRAY)
                            .append(Component.text("ONLINE").color(NamedTextColor.GREEN));
                } else {
                    serverStatusComponent = Component.text("  " + serverName + " - ").color(NamedTextColor.GRAY)
                            .append(Component.text("OFFLINE/NOT FOUND").color(NamedTextColor.RED));
                }
                invocation.source().sendMessage(serverStatusComponent);
            }
        }
    }

    private void executeReload(Invocation invocation) {
        if (!invocation.source().hasPermission("leaksentinel.reload")) {
            invocation.source().sendMessage(plugin.getPluginPrefix().append(plugin.getNoPermissionMessage()));
            return;
        }

        // Store values before reload
        String oldMode = plugin.isProxyMode() ? "PROXY" : "STANDALONE";
        boolean oldForwardAlerts = plugin.isForwardAlertsToBackend();
        int oldTargetServers = plugin.getAlertTargetServers().size();

        plugin.reloadPlugin();

        // Store values after reload
        String newMode = plugin.isProxyMode() ? "PROXY" : "STANDALONE";
        boolean newForwardAlerts = plugin.isForwardAlertsToBackend();
        int newTargetServers = plugin.getAlertTargetServers().size();

        invocation.source().sendMessage(plugin.getPluginPrefix().append(plugin.getReloadMessage()));

        Component changesComponent = Component.text("Changes applied:", NamedTextColor.YELLOW);
        invocation.source().sendMessage(plugin.getPluginPrefix().append(changesComponent));

        if (!oldMode.equals(newMode)) {
            Component modeChange = Component.text("  Mode: " + oldMode + " → " + newMode, NamedTextColor.AQUA);
            invocation.source().sendMessage(modeChange);
        } else {
            Component modeKeep = Component.text("  Mode: " + newMode, NamedTextColor.GRAY);
            invocation.source().sendMessage(modeKeep);
        }

        if (oldForwardAlerts != newForwardAlerts) {
            Component forwardChange = Component.text("  Forward alerts: " + oldForwardAlerts + " → " + newForwardAlerts, NamedTextColor.AQUA);
            invocation.source().sendMessage(forwardChange);
        } else {
            Component forwardKeep = Component.text("  Forward alerts: " + newForwardAlerts, NamedTextColor.GRAY);
            invocation.source().sendMessage(forwardKeep);
        }

        if (oldTargetServers != newTargetServers) {
            Component serversChange = Component.text("  Target servers: " + oldTargetServers + " → " + newTargetServers, NamedTextColor.AQUA);
            invocation.source().sendMessage(serversChange);
        } else {
            Component serversKeep = Component.text("  Target servers: " + newTargetServers, NamedTextColor.GRAY);
            invocation.source().sendMessage(serversKeep);
        }

        Component infoComponent = Component.text("  Listeners re-registered, API connections updated, memory cleared.", NamedTextColor.GREEN);
        invocation.source().sendMessage(infoComponent);
    }

    private void showHelp(Invocation invocation) {
        invocation.source().sendMessage(plugin.getPluginPrefix().append(Component.text("Available commands:", NamedTextColor.YELLOW)));
        invocation.source().sendMessage(Component.text("  /leak status - Show plugin status", NamedTextColor.GRAY));
        invocation.source().sendMessage(Component.text("  /leak reload - Reload plugin configuration", NamedTextColor.GRAY));
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("leaksentinel.status") ||
               invocation.source().hasPermission("leaksentinel.reload");
    }
}
