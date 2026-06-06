# LeakSentinel
The LeakSentinel plugin suite is designed to enhance server security by checking player credentials against known data breaches, utilizing an external API. This helps protect your players and server from unauthorized access due to compromised accounts.

## Overview
LeakSentinel consists of two main components:
- **LeakSentinel-Proxy (Velocity):** Runs on your Velocity proxy server. It can operate in a standalone capacity or integrate with the Bukkit plugin for enhanced, server-specific actions.
- **LeakSentinel-Bukkit (Bukkit/Spigot/Paper):** Runs on your backend Minecraft servers. It can also operate in a standalone mode (checking local nLogin events) or act as an alert and effects handler when paired with the proxy plugin.

Access to the API and premium versions of the plugin can be obtained via our [Discord Server](https://discord.gg/jMeE5ZVrQq).

## Features
- Detects compromised player credentials (usernames and/or passwords).
- Highly configurable alert messages (chat, titles, action bar) and sounds.
- Proxy integration for centralized management and backend server effects (e.g., blindness).
- Standalone mode for single Velocity proxies or Bukkit servers (requires nLogin).
- Permissions for administrative commands.

## Requirements
- **Minecraft Server Version:** 1.20 or higher (for the Bukkit plugin).
- **Proxy Server:** Velocity (BungeeCord support is planned for the future).
- **Authentication Plugin:** nLogin is currently required for password-related checks in standalone modes (both Velocity and Bukkit).

## Installation, Configuration, and Usage
For detailed instructions on how to install, configure, and use LeakSentinel, including explanations of different operating modes, all configuration options, commands, and permissions, please refer to our comprehensive guide:

**➡️ [Setup and Configuration Guide (GUIDE.md)](GUIDE_EN.md)**

## Support / Contact

Do you need help, have a question, or want to gain access to our API and plugin? Join our [Discord Server](https://discord.gg/jMeE5ZVrQq)!


