package es.shiroh.leakSentinel.listeners;

/**
 * Proxy Mode Event Listener for LeakSentinel
 *
 * This listener handles nLogin authentication events in PROXY mode.
 * It intercepts login/register events, checks passwords against API,
 * and forwards security alerts to backend servers when needed.
 *
 * Key features:
 * - Listens for nLogin LoginEvent and RegisterEvent
 * - Validates passwords against compromised database via API
 * - Forwards alerts to backend servers through plugin messages
 * - Applies security effects (blindness, action bar warnings)
 * - Manages compromised player tracking across servers
 *
 * Connects to: ApiManager, LeakSentinel main class, Backend Bukkit plugins
 */

import com.nickuc.login.api.event.velocity.auth.LoginEvent;
import com.nickuc.login.api.event.velocity.auth.RegisterEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import es.shiroh.leakSentinel.ApiManager;
import es.shiroh.leakSentinel.LeakSentinel;
import es.shiroh.leakSentinel.utils.ChatUtils;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import java.util.Optional;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import java.util.concurrent.TimeUnit;

public class ProxyListener implements ConfigurableListener {
    private final LeakSentinel plugin;
    private final Logger logger;
    private final ProxyServer proxyServer;
    private final Map<String, Object> activeConfig;
    private ApiManager apiManager;

    public ProxyListener(LeakSentinel plugin, Logger logger, ProxyServer proxyServer, Map<String, Object> initialConfig) {
        this.plugin = plugin;
        this.logger = logger;
        this.proxyServer = proxyServer;
        this.activeConfig = initialConfig;
        initializeApiManager();
    }

    private void initializeApiManager() {
        String apiUrl = getConfigValue("url", "https://default.api.url/check");
        String apiUsername = getConfigValue("username", "default_user");
        String apiPassword = getConfigValue("password", "default_pass");
        boolean debugMode = getConfigValue("debug", false);

        this.apiManager = new ApiManager(apiUrl, apiUsername, apiPassword, this.logger, debugMode);
    }

    @SuppressWarnings("unchecked")
    private <T> T getConfigValue(String key, T defaultValue) {
        Object value = activeConfig.get(key);
        if (value == null) return defaultValue;

        try {
            if (defaultValue == null) return (T) value;
            if (defaultValue.getClass().isAssignableFrom(value.getClass())) return (T) value;
            if (defaultValue instanceof Integer && value instanceof Number) return (T) Integer.valueOf(((Number) value).intValue());
            if (defaultValue instanceof Long && value instanceof Number) return (T) Long.valueOf(((Number) value).longValue());
            if (defaultValue instanceof Float && value instanceof Number) return (T) Float.valueOf(((Number) value).floatValue());
            if (defaultValue instanceof Double && value instanceof Number) return (T) Double.valueOf(((Number) value).doubleValue());
            if (defaultValue instanceof String) return (T) String.valueOf(value);

            logger.warning("Config value for key '" + key + "' has unexpected type. Using default value.");
            return defaultValue;
        } catch (ClassCastException e) {
            logger.warning("Error casting config value for key '" + key + "': " + e.getMessage() + ". Using default value.");
            return defaultValue;
        }
    }

    @Subscribe
    public void onLogin(LoginEvent event) {
        checkUserCredentials(event.getPlayer(), event.getPassword());
    }

    @Subscribe
    public void onRegister(RegisterEvent event) {
        checkUserCredentials(event.getPlayer(), event.getPassword());
    }

    private void checkUserCredentials(Player player, String password) {
        boolean debugMode = getConfigValue("debug", false);

        proxyServer.getScheduler().buildTask(plugin, () -> {
            try {
                List<String> compromisedPasswords = apiManager.getCompromisedPasswords(player.getUsername());
                boolean isCompromised = compromisedPasswords != null && password != null && !password.isEmpty() && compromisedPasswords.contains(password);

                if (isCompromised) {
                    if (debugMode) {
                        logger.warning(String.format("ALERTA: Usuario '%s' usando contraseña comprometida (UUID: %s, IP: %s, Filtraciones: %d)",
                            player.getUsername(), player.getUniqueId(),
                            player.getRemoteAddress().getAddress().getHostAddress(), compromisedPasswords.size()));
                    }

                    plugin.addCompromisedPlayer(player.getUniqueId());

                    boolean forwardingPossible = plugin.isForwardAlertsToBackend() && !plugin.getAlertTargetServers().isEmpty();

                    if (!forwardingPossible) {
                        sendBreachAlert(player);
                        if (debugMode) {
                            logger.info("Alerta enviada directamente a " + player.getUsername());
                        }
                    } else {
                        String currentServerName = player.getCurrentServer().map(s -> s.getServerInfo().getName()).orElse(null);

                        if (currentServerName != null && plugin.getAlertTargetServers().contains(currentServerName)) {
                            proxyServer.getScheduler().buildTask(plugin, () -> {
                                forwardAlertToBackend(player, true);

                                if (debugMode) {
                                    logger.info("Alerta reenviada a backend para " + player.getUsername());
                                }

                                JSONObject effectsPayload = new JSONObject();
                                effectsPayload.put("playerUuid", player.getUniqueId().toString());
                                effectsPayload.put("actionBarMessage", plugin.getActionBarMessageAlert());
                                effectsPayload.put("blindnessDurationSeconds", plugin.getBlindnessDurationAlert());

                                byte[] payloadBytes = effectsPayload.toString().getBytes(StandardCharsets.UTF_8);

                                Optional<RegisteredServer> targetServerOpt = proxyServer.getServer(currentServerName);
                                if (targetServerOpt.isPresent()) {
                                    targetServerOpt.get().sendPluginMessage(LeakSentinel.EFFECTS_CHANNEL, payloadBytes);
                                    if (debugMode) {
                                        logger.fine("Efectos enviados a " + player.getUsername() + " en " + currentServerName);
                                    }
                                }

                                plugin.removeCompromisedPlayer(player.getUniqueId());
                            }).delay(2500, TimeUnit.MILLISECONDS).schedule();
                        }
                    }
                }
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Error verificando credenciales de " + player.getUsername() + ": " + e.getMessage(), e);
            }
        }).schedule();
    }


    private void forwardAlertToBackend(Player player, boolean isCompromised) {
        JSONObject payload = new JSONObject();
        payload.put("playerUuid", player.getUniqueId().toString());
        payload.put("playerName", player.getUsername());
        payload.put("compromised", isCompromised);

        Component titleComponent = ChatUtils.translateLegacyColorCodes(plugin.getAlertTitle());
        payload.put("alertTitle", MiniMessage.miniMessage().serialize(titleComponent));

        Component subtitleComponent = ChatUtils.translateLegacyColorCodes(plugin.getAlertSubtitle());
        payload.put("alertSubtitle", MiniMessage.miniMessage().serialize(subtitleComponent));

        List<String> breachMessages = plugin.getAlertBreachMessage();
        List<String> miniMessageStrings = new ArrayList<>();
        if (breachMessages != null && !breachMessages.isEmpty()) {
            for (String item : breachMessages) {
                Component itemComponent = ChatUtils.translateLegacyColorCodes(item);
                miniMessageStrings.add(MiniMessage.miniMessage().serialize(itemComponent));
            }
        } else {
            Component defaultComp = ChatUtils.translateLegacyColorCodes("&cYour username was found in a data breach. Please consider changing your password for security.");
            miniMessageStrings.add(MiniMessage.miniMessage().serialize(defaultComp));
        }
        payload.put("alertMessages", miniMessageStrings);
        payload.put("alertSound", plugin.getAlertSound().trim());
        payload.put("soundSource", plugin.getAlertSoundSource().toUpperCase());
        payload.put("soundVolume", plugin.getAlertSoundVolume());
        payload.put("soundPitch", plugin.getAlertSoundPitch());

        // Serializar el prefix correctamente para enviarlo al plugin Bukkit
        Component prefixComponent = plugin.getPluginPrefix();
        payload.put("plugin-prefix", MiniMessage.miniMessage().serialize(prefixComponent));

        String jsonPayload = payload.toString();
        byte[] payloadBytes = jsonPayload.getBytes(StandardCharsets.UTF_8);

        List<String> targetServers = plugin.getAlertTargetServers();

        for (String serverName : targetServers) {
            Optional<RegisteredServer> optServer = proxyServer.getServer(serverName);
            if (optServer.isPresent()) {
                RegisteredServer targetServer = optServer.get();
                targetServer.sendPluginMessage(LeakSentinel.ALERT_CHANNEL, payloadBytes);
                logger.fine("Forwarded alert for player " + player.getUsername() + " to server " + serverName);
            } else {
                logger.warning("Target server for alert forwarding not found: " + serverName);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void sendBreachAlert(Player player) {
        proxyServer.getScheduler().buildTask(plugin, () -> {
            List<Component> messageComponents = new ArrayList<>();
            List<String> breachMessages = plugin.getAlertBreachMessage();

            if (breachMessages != null && !breachMessages.isEmpty()) {
                for (String item : breachMessages) {
                    messageComponents.add(ChatUtils.translateLegacyColorCodes(item));
                }
            } else {
                messageComponents.add(ChatUtils.translateLegacyColorCodes("&cYour username was found in a data breach. Please consider changing your password for security."));
            }

            Component mainTitle = ChatUtils.translateLegacyColorCodes(plugin.getAlertTitle());
            Component subtitle = ChatUtils.translateLegacyColorCodes(plugin.getAlertSubtitle());

            Title.Times times = Title.Times.times(
                    Duration.ofMillis(plugin.getAlertTitleFadeInTicks() * 50),
                    Duration.ofMillis(plugin.getAlertTitleStayTicks() * 50),
                    Duration.ofMillis(plugin.getAlertTitleFadeOutTicks() * 50)
            );
            Title velocityTitle = Title.title(mainTitle, subtitle, times);
            player.showTitle(velocityTitle);

            String soundName = plugin.getAlertSound().trim();
            if (!soundName.equalsIgnoreCase("NONE") && !soundName.isEmpty()) {
                String resourceKey = soundName.replace("_", ".").toLowerCase();
                if (!resourceKey.contains(":")) {
                    resourceKey = "minecraft:" + resourceKey;
                }
                try {
                    Sound.Source soundSource = Sound.Source.valueOf(plugin.getAlertSoundSource().toUpperCase());
                    float volume = plugin.getAlertSoundVolume();
                    float pitch = plugin.getAlertSoundPitch();
                    net.kyori.adventure.sound.Sound velocitySound = net.kyori.adventure.sound.Sound.sound(Key.key(resourceKey), soundSource, volume, pitch);
                    player.playSound(velocitySound);
                } catch (Exception e) {
                    logger.warning("Invalid sound configuration or error playing sound '" + soundName + "' (tried as '" + resourceKey + "'): " + e.getMessage());
                }
            }

            Component pluginPrefixComponent = plugin.getPluginPrefix();

            for (Component messageLine : messageComponents) {
                player.sendMessage(pluginPrefixComponent.append(messageLine));
            }
        }).schedule();
    }

    public void updateApiManager() {
        String apiUrl = getConfigValue("url", "http://default.api.url/check");
        String apiUsername = getConfigValue("username", "default_user");
        String apiPassword = getConfigValue("password", "default_pass");
        boolean debugMode = getConfigValue("debug", false);

        this.apiManager = new ApiManager(apiUrl, apiUsername, apiPassword, this.logger, debugMode);
    }

    @Subscribe
    public void onServerPostConnect(ServerPostConnectEvent event) {
        Player player = event.getPlayer();

        if (plugin.isPlayerCompromised(player.getUniqueId())) {
            String serverName = player.getCurrentServer().map(s -> s.getServerInfo().getName()).orElse(null);
            boolean debugMode = getConfigValue("debug", false);

            // Solo log esencial - sin timestamp redundante
            if (debugMode) {
                logger.info("Usuario comprometido '" + player.getUsername() + "' conectado a servidor '" + serverName + "'");
            }

            if (serverName != null && plugin.getAlertTargetServers().contains(serverName)) {
                proxyServer.getScheduler().buildTask(plugin, () -> {
                    if (plugin.isForwardAlertsToBackend()) {
                        forwardAlertToBackend(player, true);
                        if (debugMode) {
                            logger.info("Alerta reenviada a backend para " + player.getUsername());
                        }
                    }

                    JSONObject effectsPayload = new JSONObject();
                    effectsPayload.put("playerUuid", player.getUniqueId().toString());

                    String actionBarMessage = plugin.getActionBarMessageAlert();
                    int blindnessDuration = plugin.getBlindnessDurationAlert();

                    effectsPayload.put("actionBarMessage", actionBarMessage);
                    effectsPayload.put("blindnessDurationSeconds", blindnessDuration);

                    byte[] payloadBytes = effectsPayload.toString().getBytes(StandardCharsets.UTF_8);

                    Optional<RegisteredServer> targetServerOpt = proxyServer.getServer(serverName);
                    if (targetServerOpt.isPresent()) {
                        targetServerOpt.get().sendPluginMessage(LeakSentinel.EFFECTS_CHANNEL, payloadBytes);
                        if (debugMode) {
                            logger.fine("Efectos aplicados a " + player.getUsername());
                        }
                    } else {
                        logger.warning("Servidor objetivo no encontrado: " + serverName + " para " + player.getUsername());
                    }

                    plugin.removeCompromisedPlayer(player.getUniqueId());

                }).delay(2500, TimeUnit.MILLISECONDS).schedule();
            } else if (debugMode) {
                logger.info("Usuario comprometido " + player.getUsername() + " en servidor no objetivo: " + serverName);
            }
        }
    }
}
