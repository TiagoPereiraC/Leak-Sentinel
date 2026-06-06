package es.shiroh.leakSentinel;

/**
 * LeakSentinel Main Plugin Class for Velocity Proxy
 *
 * This is the core plugin class that manages the entire LeakSentinel system.
 * It handles plugin initialization, configuration loading, and coordinates
 * between different operational modes (PROXY/STANDALONE).
 *
 * Core responsibilities:
 * - Plugin lifecycle management (startup/shutdown)
 * - Configuration file loading and parsing
 * - Event listener registration based on mode
 * - Command registration and management
 * - Plugin message channel setup
 * - API manager coordination with listeners
 *
 * Connects to: ProxyListener, VelocityStandaloneListener, MainCommand, ApiManager
 */

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.ProxyServer;
import es.shiroh.leakSentinel.command.MainCommand;
import es.shiroh.leakSentinel.listeners.ConfigurableListener;
import es.shiroh.leakSentinel.listeners.ProxyListener;
import es.shiroh.leakSentinel.listeners.VelocityStandaloneListener;
import es.shiroh.leakSentinel.utils.ChatUtils;
import net.kyori.adventure.text.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

@Plugin(id = "leaksentinel", name = "LeakSentinel", version = "1.2",
        description = "Detects and prevents player credential leaks.", authors = {"srshiroh"})
public class LeakSentinel {
    private final ProxyServer proxyServer;
    private final Logger originalLogger;
    private final Logger logger;
    private final Path dataDirectory;

    private Component pluginPrefixComponent;
    private Component reloadMessageComponent;
    private Component noPermissionMessageComponent;
    private ConfigurableListener leakListener;
    private boolean isProxyMode;
    private Map<String, Object> config;
    private boolean forwardAlertsToBackend;
    private List<String> alertTargetServers;
    private final Set<UUID> compromisedPlayers = new HashSet<>();

    private String actionBarMessageAlert;
    private int blindnessDurationAlert;
    private String alertTitle;
    private String alertSubtitle;
    private String alertSound;
    private String alertSoundSource;
    private float alertSoundVolume;
    private float alertSoundPitch;
    private long alertTitleFadeInTicks;
    private long alertTitleStayTicks;
    private long alertTitleFadeOutTicks;
    private List<String> alertBreachMessage;

    public static final MinecraftChannelIdentifier ALERT_CHANNEL = MinecraftChannelIdentifier.create("leaksentinel", "alerts");
    public static final MinecraftChannelIdentifier EFFECTS_CHANNEL = MinecraftChannelIdentifier.create("leaksentinel", "effects");

    @Inject
    public LeakSentinel(ProxyServer proxyServer, Logger logger, @DataDirectory Path dataDirectory) {
        this.proxyServer = proxyServer;
        this.originalLogger = logger;
        this.logger = Logger.getLogger("LeakSentinel");
        this.dataDirectory = dataDirectory;
    }

    public void sendConsoleMessage(String message) {
        proxyServer.getConsoleCommandSource().sendMessage(
            net.kyori.adventure.text.Component.text("[LeakSentinel] " + message)
                .color(net.kyori.adventure.text.format.NamedTextColor.WHITE)
        );
    }

    public void sendConsoleMessage(String message, net.kyori.adventure.text.format.NamedTextColor color) {
        proxyServer.getConsoleCommandSource().sendMessage(
            net.kyori.adventure.text.Component.text("[LeakSentinel] " + message)
                .color(color)
        );
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        loadConfiguration();
        loadConfigValues();
        setupProxyMode();

        if (isProxyMode) {
            leakListener = new ProxyListener(this, logger, proxyServer, this.config);
            proxyServer.getEventManager().register(this, leakListener);
        } else {
            try {
                Class.forName("com.nickuc.login.api.event.velocity.auth.LoginEvent");
                leakListener = new VelocityStandaloneListener(this, logger, proxyServer, this.config);
                proxyServer.getEventManager().register(this, leakListener);
            } catch (ClassNotFoundException e) {
                sendConsoleMessage("nLogin API (Velocity) not found! Standalone mode features will NOT work.", net.kyori.adventure.text.format.NamedTextColor.RED);
                sendConsoleMessage("Please install nLogin or switch to PROXY mode in config.yml.", net.kyori.adventure.text.format.NamedTextColor.RED);
            }
        }

        proxyServer.getCommandManager().register(proxyServer.getCommandManager().metaBuilder("leak").aliases("l").build(), new MainCommand(this));

        proxyServer.getChannelRegistrar().register(ALERT_CHANNEL);
        proxyServer.getChannelRegistrar().register(EFFECTS_CHANNEL);

        sendConsoleMessage("Plugin enabled in " + (isProxyMode ? "PROXY" : "STANDALONE") + " mode", net.kyori.adventure.text.format.NamedTextColor.GREEN);
        sendConsoleMessage("Developed by @srshiroh", net.kyori.adventure.text.format.NamedTextColor.BLUE);
    }

    private void loadConfiguration() {
        try {
            if (!dataDirectory.toFile().exists()) {
                dataDirectory.toFile().mkdirs();
            }
            File configFile = dataDirectory.resolve("config.yml").toFile();
            if (!configFile.exists()) {
                sendConsoleMessage("config.yml not found, creating a default one...", net.kyori.adventure.text.format.NamedTextColor.YELLOW);
                try (InputStream in = getClass().getClassLoader().getResourceAsStream("config.yml")) {
                    if (in == null) {
                        sendConsoleMessage("Default config.yml not found in plugin resources!", net.kyori.adventure.text.format.NamedTextColor.RED);
                        return;
                    }
                    try (OutputStream out = new FileOutputStream(configFile)) {
                        byte[] buf = new byte[1024];
                        int len;
                        while ((len = in.read(buf)) > 0) {
                            out.write(buf, 0, len);
                        }
                    }
                }
            }
            Yaml yaml = new Yaml();
            try (FileInputStream fis = new FileInputStream(configFile)) {
                this.config = yaml.load(fis);
                if (this.config == null) {
                    this.config = Map.of();
                    sendConsoleMessage("config.yml is empty or invalid. Using default values.", net.kyori.adventure.text.format.NamedTextColor.YELLOW);
                }
            }
        } catch (IOException e) {
            sendConsoleMessage("Could not load or create config.yml!", net.kyori.adventure.text.format.NamedTextColor.RED);
            e.printStackTrace();
            this.config = Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    private <T> T getFromConfig(String path, T defaultValue) {
        if (config == null) return defaultValue;
        String[] keys = path.split("\\.");
        Object value = config;
        for (String key : keys) {
            if (value instanceof Map) {
                value = ((Map<String, Object>) value).get(key);
            } else {
                return defaultValue;
            }
        }
        return value != null ? (T) value : defaultValue;
    }

    private void setupProxyMode() {
        String configMode = getFromConfig("server-mode", "STANDALONE").toString().toUpperCase();
        if (!configMode.equals("PROXY") && !configMode.equals("STANDALONE")) {
            sendConsoleMessage("Invalid server-mode in config. Using STANDALONE mode.", net.kyori.adventure.text.format.NamedTextColor.YELLOW);
            configMode = "STANDALONE";
        }
        isProxyMode = configMode.equals("PROXY");
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        sendConsoleMessage("Plugin disabled.", net.kyori.adventure.text.format.NamedTextColor.GRAY);
    }

    public void reloadPlugin() {
        loadConfiguration();
        loadConfigValues();
        setupProxyMode();

        // Re-register listener with new configuration
        if (leakListener != null) {
            proxyServer.getEventManager().unregisterListener(this, leakListener);
            leakListener = null;
        }

        if (isProxyMode) {
            leakListener = new ProxyListener(this, logger, proxyServer, this.config);
            proxyServer.getEventManager().register(this, leakListener);
            sendConsoleMessage("Listener reloaded in PROXY mode", net.kyori.adventure.text.format.NamedTextColor.BLUE);
        } else {
            try {
                Class.forName("com.nickuc.login.api.event.velocity.auth.LoginEvent");
                leakListener = new VelocityStandaloneListener(this, logger, proxyServer, this.config);
                proxyServer.getEventManager().register(this, leakListener);
                sendConsoleMessage("Listener reloaded in STANDALONE mode", net.kyori.adventure.text.format.NamedTextColor.BLUE);
            } catch (ClassNotFoundException e) {
                sendConsoleMessage("nLogin API not found! Standalone mode disabled.", net.kyori.adventure.text.format.NamedTextColor.RED);
            }
        }

        compromisedPlayers.clear();

        sendConsoleMessage("Plugin configuration reloaded successfully.", net.kyori.adventure.text.format.NamedTextColor.GREEN);
        sendConsoleMessage("Mode: " + (isProxyMode ? "PROXY" : "STANDALONE") +
                         " | Forward alerts: " + forwardAlertsToBackend +
                         " | Target servers: " + alertTargetServers.size(),
                         net.kyori.adventure.text.format.NamedTextColor.GRAY);
    }

    public void updateApiManagerInListeners() {
        if (leakListener != null) {
            leakListener.updateApiManager();
        }
    }

    public void loadConfigValues() {
        String rawPrefix = getFromConfig("plugin-prefix", "LeakSentinel");

        if (rawPrefix == null || rawPrefix.trim().isEmpty()) {
            rawPrefix = "LeakSentinel";
        }

        this.pluginPrefixComponent = ChatUtils.translateLegacyColorCodes(rawPrefix);

        String rawReloadMessage = getFromConfig("reload-message", "&aConfiguration reloaded successfully.");
        this.reloadMessageComponent = ChatUtils.translateLegacyColorCodes(rawReloadMessage);

        String rawNoPermissionMessage = getFromConfig("no-permission-message", "&cYou do not have permission to use this command.");
        this.noPermissionMessageComponent = ChatUtils.translateLegacyColorCodes(rawNoPermissionMessage);

        forwardAlertsToBackend = getFromConfig("forward-alerts-to-backend", false);
        alertTargetServers = getFromConfig("alert-target-servers", new ArrayList<String>());

        this.actionBarMessageAlert = getFromConfig("alert.actionbar-message", "&cYour account may be compromised! Change your password!");
        this.blindnessDurationAlert = getFromConfig("alert.blindness-duration-seconds", 10);

        this.alertTitle = getFromConfig("alert.title", "&4Security Alert");
        this.alertSubtitle = getFromConfig("alert.subtitle", "");
        this.alertSound = getFromConfig("alert.sound", "BLOCK_ANVIL_PLACE");
        this.alertSoundSource = getFromConfig("alert.sound-source", "MASTER");

        Object vol = getFromConfig("alert.sound-volume", 1.0F);
        this.alertSoundVolume = (vol instanceof Number) ? ((Number) vol).floatValue() : 1.0F;
        Object pitch = getFromConfig("alert.sound-pitch", 1.0F);
        this.alertSoundPitch = (pitch instanceof Number) ? ((Number) pitch).floatValue() : 1.0F;
        Object fadeIn = getFromConfig("alert.title-fade-in-ticks", 10L);
        this.alertTitleFadeInTicks = (fadeIn instanceof Number) ? ((Number) fadeIn).longValue() : 10L;
        Object stay = getFromConfig("alert.title-stay-ticks", 70L);
        this.alertTitleStayTicks = (stay instanceof Number) ? ((Number) stay).longValue() : 70L;
        Object fadeOut = getFromConfig("alert.title-fade-out-ticks", 20L);
        this.alertTitleFadeOutTicks = (fadeOut instanceof Number) ? ((Number) fadeOut).longValue() : 20L;
        this.alertBreachMessage = getFromConfig("alert.breach-message", List.of("&cYour username was found in a data breach.", "&cPlease consider changing your password for security."));
    }

    public Component getPluginPrefix() {
        return pluginPrefixComponent;
    }

    public Component getReloadMessage() {
        return reloadMessageComponent;
    }

    public Component getNoPermissionMessage() {
        return noPermissionMessageComponent;
    }

    public String getApiUrl() {
        return getFromConfig("url", "API Url");
    }

    public String getApiUsername() {
        return getFromConfig("username", "Username");
    }

    public String getApiPassword() {
        return getFromConfig("password", "Password");
    }

    public boolean isForwardAlertsToBackend() {
        return forwardAlertsToBackend;
    }

    public List<String> getAlertTargetServers() {
        return alertTargetServers;
    }

    public boolean isProxyMode() {
        return isProxyMode;
    }

    public ProxyServer getProxyServer() {
        return proxyServer;
    }

    public Logger getLogger() {
        return logger;
    }

    public Map<String, String> getConfigValuesAsMap() {
        return Map.of(
            "plugin-prefix", getFromConfig("plugin-prefix", "LeakSentinel"),
            "url", getApiUrl(),
            "username", getApiUsername(),
            "password", getApiPassword()
        );
    }

    public Map<String, Object> getRawConfig() {
        return this.config;
    }

    public String getActionBarMessageAlert() {
        return actionBarMessageAlert;
    }

    public int getBlindnessDurationAlert() {
        return blindnessDurationAlert;
    }

    public String getAlertTitle() {
        return alertTitle;
    }

    public String getAlertSubtitle() {
        return alertSubtitle;
    }

    public String getAlertSound() {
        return alertSound;
    }

    public String getAlertSoundSource() {
        return alertSoundSource;
    }

    public float getAlertSoundVolume() {
        return alertSoundVolume;
    }

    public float getAlertSoundPitch() {
        return alertSoundPitch;
    }

    public long getAlertTitleFadeInTicks() {
        return alertTitleFadeInTicks;
    }

    public long getAlertTitleStayTicks() {
        return alertTitleStayTicks;
    }

    public long getAlertTitleFadeOutTicks() {
        return alertTitleFadeOutTicks;
    }

    public List<String> getAlertBreachMessage() {
        return alertBreachMessage;
    }

    public Set<UUID> getCompromisedPlayers() {
        return compromisedPlayers;
    }

    public void addCompromisedPlayer(UUID uuid) {
        compromisedPlayers.add(uuid);
    }

    public void removeCompromisedPlayer(UUID uuid) {
        compromisedPlayers.remove(uuid);
    }

    public boolean isPlayerCompromised(UUID uuid) {
        return compromisedPlayers.contains(uuid);
    }

    public String getStatus() {
        StringBuilder status = new StringBuilder();
        status.append("&7=== LeakSentinel Status ===\n");
        status.append("&7Mode: &e").append(isProxyMode ? "PROXY" : "STANDALONE").append("\n");
        status.append("&7Forward Alerts: &e").append(forwardAlertsToBackend).append("\n");
        status.append("&7Target Servers: &e").append(alertTargetServers).append("\n");
        status.append("&7Compromised Players: &e").append(compromisedPlayers.size()).append("\n");
        status.append("&7API URL: &e").append(getApiUrl()).append("\n");
        return status.toString();
    }
}
