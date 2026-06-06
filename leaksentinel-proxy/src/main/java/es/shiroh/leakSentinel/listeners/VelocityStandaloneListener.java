package es.shiroh.leakSentinel.listeners;

// Listener para modo STANDALONE - Maneja eventos de login/register cuando nLogin está instalado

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
import net.kyori.adventure.title.Title;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class VelocityStandaloneListener implements ConfigurableListener {
    private final LeakSentinel leakSentinel;
    private final Logger logger;
    private final ProxyServer proxyServer;
    private final Map<String, Object> activeConfig;
    private ApiManager apiManager;

    public VelocityStandaloneListener(LeakSentinel leakSentinel, Logger logger, ProxyServer proxyServer, Map<String, Object> initialConfig) {
        this.leakSentinel = leakSentinel;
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
            if (defaultValue == null || defaultValue.getClass().isAssignableFrom(value.getClass())) return (T) value;
            if (defaultValue instanceof Integer && value instanceof Number) return (T) Integer.valueOf(((Number) value).intValue());
            if (defaultValue instanceof Long && value instanceof Number) return (T) Long.valueOf(((Number) value).longValue());
            if (defaultValue instanceof Float && value instanceof Number) return (T) Float.valueOf(((Number) value).floatValue());
            if (defaultValue instanceof Double && value instanceof Number) return (T) Double.valueOf(((Number) value).doubleValue());
            if (defaultValue instanceof String) return (T) String.valueOf(value);
            logger.warning("Config value for key '" + key + "' has unexpected type. Expected assignable from " + defaultValue.getClass().getSimpleName() + ", got " + value.getClass().getSimpleName() + ". Using default value.");
            return defaultValue;
        } catch (ClassCastException e) {
            logger.warning("Error casting config value for key '" + key + "': " + e.getMessage() + ". Using default value.");
            return defaultValue;
        }
    }

    @Subscribe
    public void onLogin(LoginEvent event) {
        Player player = event.getPlayer();
        String password = event.getPassword();
        if (password != null && !password.isEmpty()) {
            checkPassword(player, password);
        }
    }

    @Subscribe
    public void onRegister(RegisterEvent event) { 
        Player player = event.getPlayer();
        String password = event.getPassword();
        if (password != null && !password.isEmpty()) {
            checkPassword(player, password);
        }
    }

    private void checkPassword(Player player, String password) {
        proxyServer.getScheduler().buildTask(leakSentinel, () -> {
            try {
                List<String> compromisedPasswords = apiManager.getCompromisedPasswords(player.getUsername());
                boolean isCompromised = compromisedPasswords != null && compromisedPasswords.contains(password);

                if (isCompromised) {
                    leakSentinel.sendConsoleMessage("Player " + player.getUsername() + " has a compromised password.", net.kyori.adventure.text.format.NamedTextColor.YELLOW);
                    sendCompromisedAlert(player);
                } else {
                    sendSecureMessage(player);
                }
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Error checking password for " + player.getUsername() + ": " + e.getMessage(), e);
            }
        }).schedule();
    }

    @SuppressWarnings("unchecked")
    private void sendCompromisedAlert(Player player) {
        proxyServer.getScheduler().buildTask(leakSentinel, () -> {
            List<Component> messageComponents = new ArrayList<>();
            Object rawMessages = getConfigValue("compromised-password-message", new ArrayList<String>());
            if (rawMessages instanceof List && !((List<?>) rawMessages).isEmpty()) {
                for (Object item : (List<?>) rawMessages) {
                    messageComponents.add(ChatUtils.translateLegacyColorCodes(String.valueOf(item)));
                }
            } else if (rawMessages instanceof String && !((String)rawMessages).isEmpty() ) {
                 messageComponents.add(ChatUtils.translateLegacyColorCodes((String)rawMessages));
            } else {
                messageComponents.add(ChatUtils.translateLegacyColorCodes("&cThe password you entered is in a data breach. Please consider changing it immediately."));
            }
            
            String rawTitle = getConfigValue("title", "&4Security Alert");
            Component mainTitle = ChatUtils.translateLegacyColorCodes(rawTitle);
            String rawSubtitle = getConfigValue("subtitle", "&cCompromised Password!");
            Component subtitle = ChatUtils.translateLegacyColorCodes(rawSubtitle);

            long fadeIn = getConfigValue("title-fade-in-ticks", 10L);
            long stay = getConfigValue("title-stay-ticks", 70L);
            long fadeOut = getConfigValue("title-fade-out-ticks", 20L);
            Title.Times times = Title.Times.times(Duration.ofMillis(fadeIn * 50), Duration.ofMillis(stay * 50), Duration.ofMillis(fadeOut * 50));
            player.showTitle(Title.title(mainTitle, subtitle, times));

            String soundName = getConfigValue("sound", "BLOCK_ANVIL_PLACE").trim();
            if (!soundName.equalsIgnoreCase("NONE") && !soundName.isEmpty()) {
                String resourceKey = soundName.replace("_", ".").toLowerCase();
                if (!resourceKey.contains(":")) resourceKey = "minecraft:" + resourceKey;
                try {
                    Sound.Source soundSource = Sound.Source.valueOf(getConfigValue("sound-source", "MASTER").toUpperCase());
                    float volume = ((Number) getConfigValue("sound-volume", 1.0F)).floatValue();
                    float pitch = ((Number) getConfigValue("sound-pitch", 1.0F)).floatValue();
                    player.playSound(net.kyori.adventure.sound.Sound.sound(Key.key(resourceKey), soundSource, volume, pitch));
                } catch (Exception e) {
                    logger.warning("Invalid sound config or error playing sound '" + soundName + "' (tried as '" + resourceKey + "'): " + e.getMessage());
                }
            }

            Component prefixComponent = leakSentinel.getPluginPrefix();
            for (Component msgComponent : messageComponents) {
                player.sendMessage(prefixComponent.append(msgComponent));
            }
        }).schedule();
    }

    private void sendSecureMessage(Player player) {
        proxyServer.getScheduler().buildTask(leakSentinel, () -> {
            String rawMessage = getConfigValue("secure-password-message", "&aYour password is safe and doesn't appear in any known breaches.");
            Component messageComponent = ChatUtils.translateLegacyColorCodes(rawMessage);
            Component prefixComponent = leakSentinel.getPluginPrefix();
            player.sendMessage(prefixComponent.append(messageComponent));
        }).schedule();
    }

    public void updateApiManager() {
        String apiUrl = getConfigValue("url", "https://default.api.url/check");
        String apiUsername = getConfigValue("username", "default_user");
        String apiPassword = getConfigValue("password", "default_pass");
        boolean debugMode = getConfigValue("debug", false);

        this.apiManager = new ApiManager(apiUrl, apiUsername, apiPassword, this.logger, debugMode);
    }
}
