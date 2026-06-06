package es.shiroh.leaksentinel_bukkit;

/**
 * LeakSentinel Bukkit/Spigot Plugin Main Class
 *
 * This plugin receives security alerts from the LeakSentinel proxy
 * and displays them to players on backend servers. It can also
 * operate independently in standalone mode with local nLogin integration.
 *
 * Core functionality:
 * - Receives plugin messages from Velocity proxy
 * - Displays security alerts (titles, messages, sounds)
 * - Applies security effects (blindness, action bar warnings)
 * - Handles configuration reloading
 * - Supports both proxy-forwarded and standalone modes
 *
 * Connects to: LeakSentinel Proxy (via plugin messages), nLogin (standalone mode)
 */

import es.shiroh.leaksentinel_bukkit.commands.ReloadCommand;
import es.shiroh.leaksentinel_bukkit.utils.ChatUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.json.JSONArray;
import org.json.JSONObject;

public class LeakSentinelBukkit extends JavaPlugin implements PluginMessageListener {

    @Override
    public void onEnable() {
        saveDefaultConfig();

        getServer().getMessenger().registerIncomingPluginChannel(this, "leaksentinel:alerts", this);
        getServer().getMessenger().registerIncomingPluginChannel(this, "leaksentinel:effects", this);

        PluginCommand command = getCommand("leaksreload");
        if (command != null) {
            command.setExecutor(new ReloadCommand(this));
        }

        getLogger().info("Developed by @srshiroh");
    }

    @Override
    public void onDisable() {
        getLogger().info("Plugin disabled");
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if ("leaksentinel:alerts".equals(channel)) {
            handleAlertMessage(player, message);
        } else if ("leaksentinel:effects".equals(channel)) {
            handleEffectsMessage(player, message);
        }
    }

    private void handleAlertMessage(Player player, byte[] message) {
        try {
            String jsonString = new String(message);
            JSONObject payload = new JSONObject(jsonString);

            boolean isCompromised = payload.getBoolean("compromised");
            if (!isCompromised) return;

            String titleText = payload.optString("alertTitle", "Security Alert");
            String subtitleText = payload.optString("alertSubtitle", "");

            Component title = MiniMessage.miniMessage().deserialize(titleText);
            Component subtitle = MiniMessage.miniMessage().deserialize(subtitleText);

            player.showTitle(net.kyori.adventure.title.Title.title(title, subtitle));

            JSONArray messagesArray = payload.optJSONArray("alertMessages");
            if (messagesArray != null) {
                String prefixText = payload.optString("plugin-prefix", getConfig().getString("messages.plugin-prefix", "&7[&eLeakSentinel&7] "));
                Component prefixComponent = MiniMessage.miniMessage().deserialize(prefixText);

                for (int i = 0; i < messagesArray.length(); i++) {
                    String messageText = messagesArray.getString(i);
                    Component messageComponent = MiniMessage.miniMessage().deserialize(messageText);
                    player.sendMessage(prefixComponent.append(messageComponent));
                }
            }

            playAlertSound(player, payload);

        } catch (Exception e) {
            getLogger().warning("Error processing alert message: " + e.getMessage());
        }
    }

    private void handleEffectsMessage(Player player, byte[] message) {
        try {
            String jsonString = new String(message);
            JSONObject payload = new JSONObject(jsonString);

            String actionBarMessage = payload.optString("actionBarMessage", "");
            if (!actionBarMessage.isEmpty()) {
                Component actionBarComponent = ChatUtils.translateLegacyColorCodes(actionBarMessage);
                player.sendActionBar(actionBarComponent);
            }

            int blindnessDuration = payload.optInt("blindnessDurationSeconds", getConfig().getInt("effects.blindness-duration-seconds", 10));
            if (blindnessDuration > 0) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, blindnessDuration * 20, 1));
            }

        } catch (Exception e) {
            getLogger().warning("Error processing effects message: " + e.getMessage());
        }
    }

    private void playAlertSound(Player player, JSONObject payload) {
        try {
            String soundName = payload.optString("alertSound", "BLOCK_ANVIL_PLACE");
            if ("NONE".equalsIgnoreCase(soundName) || soundName.trim().isEmpty()) return;

            Sound sound = Sound.valueOf(soundName.toUpperCase());
            String soundSourceStr = payload.optString("soundSource", "MASTER");
            SoundCategory soundSource = SoundCategory.valueOf(soundSourceStr.toUpperCase());
            float volume = (float) payload.optDouble("soundVolume", 1.0);
            float pitch = (float) payload.optDouble("soundPitch", 1.0);

            player.playSound(player.getLocation(), sound, soundSource, volume, pitch);
        } catch (Exception e) {
            getLogger().warning("Error playing alert sound: " + e.getMessage());
        }
    }

    public void reloadPluginConfig() {
        reloadConfig();
        getLogger().info("Configuration reloaded");
    }
}
