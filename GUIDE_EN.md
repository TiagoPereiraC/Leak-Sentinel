# LeakSentinel Installation and Configuration Guide

This guide provides detailed instructions for installing, configuring, and using the LeakSentinel plugin suite.

## Installation

### 1. LeakSentinel-Proxy (Velocity)
1. Download the `LeakSentinel-Proxy.jar` file. (Note: Please specify where users can download official JARs, e.g., "from our Discord" or a releases page).
2. Place the `.jar` file into your Velocity proxy's `/plugins` folder.
3. Restart your Velocity proxy.
4. The configuration file `config.yml` will be generated in `plugins/LeakSentinel/` (or `plugins/leaksentinel/`) after the first run. Please check the exact folder name.

### 2. LeakSentinel-Bukkit (Bukkit/Spigot/Paper)
1. Download the `LeakSentinel-Bukkit.jar` file. (Note: Specify download source).
2. Place the `.jar` file into your Bukkit server's `/plugins` folder. This is required for:
    - Servers running in Standalone mode (`standalone-mode: true` in its config).
    - Backend game servers that are designated in the proxy's `alert-target-servers` list (to handle effects and display alerts forwarded by the proxy).
3. Restart your Bukkit server(s).
4. The configuration file `config.yml` will be generated in `plugins/LeakSentinelBukkit/` after the first run.

## Operating Modes Explained

Understanding the different operating modes is key to configuring LeakSentinel correctly.

### A. Proxy-Integrated Mode (Recommended for Multi-Server Networks)
- **Components:** `LeakSentinel-Proxy` on Velocity + `LeakSentinel-Bukkit` on one or more backend game servers.
- **How it works:**
    - The proxy plugin (LeakSentinel-Proxy) is configured with `server-mode: PROXY`.
    - It detects potential credential leaks when players log into the proxy.
    - If an account is flagged and `forward-alerts-to-backend: true` (in the proxy's `config.yml`), the proxy plugin sends detailed alert information to the LeakSentinel-Bukkit plugin on the specific backend server the player connects to. This backend server must be listed in the proxy's `alert-target-servers`.
    - The Bukkit plugin then displays the full alert (messages, title, sound - as defined in the proxy's `config.yml`) and applies any configured server-side effects (like action bar messages or blindness).
- **Primary Configuration:** Most alert settings (messages, sounds, effects) are configured in the **proxy plugin's `config.yml`**. The Bukkit plugin's `config.yml` in this mode has `standalone-mode: false` and primarily defines its own `plugin-prefix`.

### B. Standalone Mode (Velocity)
- **Components:** `LeakSentinel-Proxy` on Velocity only.
- **How it works:**
    - Requires `server-mode: STANDALONE` in the proxy's `config.yml`.
    - The proxy plugin uses nLogin events directly on the proxy to check credentials.
    - Alerts (messages, titles, sounds) are configured in and displayed directly by the proxy plugin to the player connected to the proxy.
    - No Bukkit plugin interaction is needed for these alerts.
- **Primary Configuration:** `config.yml` of the proxy plugin.

### C. Standalone Mode (Bukkit)
- **Components:** `LeakSentinel-Bukkit` on a Bukkit server only.
- **How it works:**
    - Requires `standalone-mode: true` in the Bukkit plugin's `config.yml`.
    - The Bukkit plugin uses nLogin events on the local Bukkit server to check credentials.
    - Alerts are configured in and displayed by the Bukkit plugin itself.
    - No proxy plugin interaction is needed for these alerts.
- **Primary Configuration:** `config.yml` of the Bukkit plugin.

## Configuration

Configuration is managed via `config.yml` files in each plugin's respective data folder.

### 1. Proxy Plugin (`plugins/LeakSentinel/config.yml` on Velocity)
This is the primary configuration file when using Proxy-Integrated mode.

```yaml
# Velocity Proxy: plugins/LeakSentinel/config.yml (Key Options)

# Operating mode: PROXY (recommended for networks) or STANDALONE (proxy only, uses nLogin)
server-mode: PROXY

# API credentials for the leak checking service
api:
  url: "YOUR_API_URL_HERE"        # Provided by LeakSentinel service
  username: "YOUR_API_USERNAME"   # Provided by LeakSentinel service
  password: "YOUR_API_PASSWORD"   # Provided by LeakSentinel service

# Prefix for messages sent by this proxy plugin
plugin-prefix: "&7[&eLeakSentinel-Velocity&7] "

# --- Settings for PROXY mode ---
# Enable forwarding alerts to backend Bukkit servers
forward-alerts-to-backend: true

# List of backend server names (as defined in your Velocity config) 
# where the Bukkit plugin should display full alerts and effects.
alert-target-servers:
  - "survival"
  - "lobby"
  # - "skyblock" 

# --- Alert Customization (used by Proxy in STANDALONE or sent to Bukkit in PROXY mode) ---
alert:
  # Chat messages sent to a compromised player
  breach-message:
    - "&cYour username was found in a data breach."
    - "&cPlease consider changing your password for security."
  
  # On-screen title alert
  title: "&4Security Alert"
  subtitle: "&cCompromised Password!"
  title-fade-in-ticks: 10   # 0.5 seconds (1 tick = 0.05s)
  title-stay-ticks: 70      # 3.5 seconds
  title-fade-out-ticks: 20  # 1.0 second
  
  # Sound alert
  sound: "BLOCK_ANVIL_PLACE"  # Sound name from Minecraft. Use "NONE" to disable.
  sound-source: "MASTER"      # Valid sound category (MASTER, PLAYER, etc.)
  sound-volume: 1.0           # Volume (0.0 to 1.0+)
  sound-pitch: 1.0            # Pitch (0.5 to 2.0)

  # Effects applied on the Bukkit server (if forward-alerts-to-backend: true)
  actionbar-message: "&cYour account may be compromised! Change your password!" # Message in action bar
  blindness-duration-seconds: 10  # Duration of blindness effect in seconds (0 to disable)

# Message shown on successful /leak reload
reload-message: "&aLeakSentinel-Proxy configuration reloaded successfully."
# Message for players without permission for proxy commands
no-permission-message: "&cYou do not have permission to use this command."
```
- **`server-mode`**: `PROXY` for integration with Bukkit plugin, or `STANDALONE` for proxy-only operation (needs nLogin).
- **`api`**: Credentials for the external leak checking service. **Essential for the plugin to function.**
- **`plugin-prefix`**: Chat prefix for messages originating from the proxy plugin.
- **`forward-alerts-to-backend`**: If `true` (and in `PROXY` mode), alerts are sent to the Bukkit plugin on specified `alert-target-servers`.
- **`alert-target-servers`**: A list of your backend server names (must match names in your Velocity `config.toml`) where the Bukkit plugin will handle and display the full alert.
- **`alert.*`**: This section defines all aspects of the alert shown to a compromised player. In `PROXY` mode with forwarding, these settings are sent to the Bukkit plugin.
    - `breach-message`: The chat messages.
    - `title`, `subtitle`, `title-*-ticks`: For the large on-screen title.
    - `sound`, `sound-source`, `sound-volume`, `sound-pitch`: For the sound effect.
    - `actionbar-message`: Text displayed in the action bar on the Bukkit server.
    - `blindness-duration-seconds`: Duration of the blindness effect on the Bukkit server.
- **`reload-message` / `no-permission-message`**: Informational messages for proxy commands.

### 2. Bukkit Plugin (`plugins/LeakSentinelBukkit/config.yml` on Bukkit Server)

```yaml
# Bukkit Server: plugins/LeakSentinelBukkit/config.yml (Key Options)

# Set to true for Bukkit to operate independently (needs nLogin & API credentials below).
# Set to false to act as an effects/alert handler for the proxy (recommended for networks).
standalone-mode: false

# API credentials - ONLY used if standalone-mode: true
api:
  url: "YOUR_API_URL_HERE"
  username: "YOUR_API_USERNAME"
  password: "YOUR_API_PASSWORD"

messages:
  # Chat prefix for messages originating from this Bukkit plugin
  plugin-prefix: "&7[&bLeakSentinel-Bukkit&7] "
  
  # Messages used ONLY if standalone-mode: true
  compromised-password:
    - "&cWarning! Your password has appeared in a data breach."
    - "&cIt is strongly recommended to change it immediately."
  secure-password: "&aYour password appears to be secure and is not found in known breaches."

# Alert settings (titles, sounds, etc.) - Primarily used if standalone-mode: true.
# In proxy-integrated mode (standalone-mode: false), the Bukkit plugin receives most alert
# content (like titles, specific messages, sounds) from the proxy plugin.
# However, this section can still define fallback/default values if needed, or for
# Bukkit-originated alert types if any are added in the future.
alerts:
  title: "&4Security Alert" # Fallback/standalone title
  subtitle: "&cCompromised Password!" # Fallback/standalone subtitle
  sound: "BLOCK_ANVIL_PLACE" # Fallback/standalone sound
  # ... other sound settings ...
```
- **`standalone-mode`**:
    - `false`: (Recommended for networks) The Bukkit plugin acts as an alert/effects handler for the proxy. It will use alert content (messages, titles, sounds) sent by the proxy.
    - `true`: The Bukkit plugin operates independently, checking local nLogin events. It requires its own `api` credentials and uses its own `messages` and `alerts` configuration for displaying warnings.
- **`api`**: Credentials for the leak checking service. **Only used if `standalone-mode: true`.**
- **`messages.plugin-prefix`**: Chat prefix for messages originating from the Bukkit plugin itself (e.g., standalone alerts, local status messages).
- **`messages.compromised-password` / `secure-password`**: Alert messages used by the Bukkit plugin when in `standalone-mode: true`.
- **`alerts.*`**: Alert display settings (titles, sounds) used by the Bukkit plugin when in `standalone-mode: true`. In proxy-integrated mode, these are typically overridden by what the proxy sends.

## Commands & Permissions

### Proxy (Velocity)
- **`/leak reload`**
    - Description: Reloads the LeakSentinel-Proxy configuration from `config.yml`.
    - Permission: `leaksentinel.proxy.reload` (Note: confirm actual permission node if different, e.g., `leaksentinel.reload` if using that from main command builder)
    - Default: OP
- **`/leak status`**
    - Description: Shows the current operating mode (`PROXY` or `STANDALONE`) of LeakSentinel-Proxy.
    - Permission: `leaksentinel.proxy.status` (Note: confirm actual permission node if different, e.g., `leaksentinel.status`)
    - Default: OP

### Bukkit
- **`/lsbukkitreload`**
    - Description: Reloads the LeakSentinel-Bukkit configuration from its `config.yml`.
    - Permission: `leaksentinel.bukkit.reload`
    - Default: OP