# LeakSentinel Plugin Documentation

## Project Overview

LeakSentinel is a comprehensive security plugin for Minecraft servers that detects and prevents players from using compromised passwords found in data breaches. The plugin operates in two modes: PROXY mode (for Velocity networks) and STANDALONE mode (for individual servers).

## Architecture

The project consists of two main modules:
- **leaksentinel-proxy**: Velocity proxy plugin
- **leaksentinel-bukkit**: Bukkit/Spigot server plugin

## Source Code Structure Documentation

### PROXY MODULE (`leaksentinel-proxy/src/main/java`)

#### Core Classes

**`es.shiroh.leakSentinel.LeakSentinel`**
- **Purpose**: Main plugin class for Velocity proxy
- **Responsibilities**: 
  - Plugin lifecycle management (startup/shutdown)
  - Configuration file loading and parsing
  - Event listener registration based on mode
  - Command registration and management
  - Plugin message channel setup
  - API manager coordination with listeners
- **Connects to**: ProxyListener, VelocityStandaloneListener, MainCommand, ApiManager
- **Key Features**:
  - Manages PROXY/STANDALONE mode switching
  - Handles configuration reloading
  - Tracks compromised players across servers
  - Provides centralized access to all plugin settings

**`es.shiroh.leakSentinel.ApiManager`**
- **Purpose**: Handles HTTP requests to leak detection API
- **Responsibilities**:
  - Constructs proper API URLs with endpoint handling
  - Manages HTTP authentication with Basic Auth
  - Parses JSON responses containing password data
  - Returns list of compromised passwords for validation
- **Connects to**: External leak detection API, ProxyListener, VelocityStandaloneListener
- **Key Features**:
  - Smart URL construction (handles endpoints already in URL)
  - JSON parsing of password arrays
  - Error handling for API failures
  - Debug logging for troubleshooting

#### Event Listeners

**`es.shiroh.leakSentinel.listeners.ProxyListener`**
- **Purpose**: Handles nLogin authentication events in PROXY mode
- **Responsibilities**:
  - Intercepts login/register events
  - Validates passwords against compromised database via API
  - Forwards alerts to backend servers through plugin messages
  - Applies security effects (blindness, action bar warnings)
  - Manages compromised player tracking across servers
- **Connects to**: ApiManager, LeakSentinel main class, Backend Bukkit plugins
- **Key Features**:
  - Plugin message forwarding to backend servers
  - Security effects application
  - Debug mode logging control
  - Server connection tracking for compromised players

**`es.shiroh.leakSentinel.listeners.VelocityStandaloneListener`**
- **Purpose**: Handles direct password checking in STANDALONE mode
- **Responsibilities**:
  - Listens for nLogin events directly
  - Performs local password validation
  - Displays alerts directly to players
  - Manages standalone configuration
- **Connects to**: ApiManager, nLogin API
- **Key Features**:
  - Direct player alert display
  - Local configuration management
  - Independent operation without backend forwarding

**`es.shiroh.leakSentinel.listeners.ConfigurableListener`**
- **Purpose**: Interface for listeners that can update their API configuration
- **Responsibilities**: Defines contract for API manager updates
- **Connects to**: All listener implementations

#### Commands

**`es.shiroh.leakSentinel.command.MainCommand`**
- **Purpose**: Handles plugin commands (/leak)
- **Responsibilities**:
  - Processes status and reload subcommands
  - Displays plugin status information
  - Manages configuration reloading
  - Shows server connectivity status
- **Connects to**: LeakSentinel main class
- **Key Features**:
  - Real-time server status checking
  - Detailed reload change reporting
  - Permission-based access control

#### Utilities

**`es.shiroh.leakSentinel.utils.ChatUtils`**
- **Purpose**: Utility class for message formatting
- **Responsibilities**:
  - Converts legacy color codes to modern components
  - Handles text formatting and color translation
- **Connects to**: All classes that display messages
- **Key Features**:
  - Legacy color code support (&c, &a, etc.)
  - Adventure Component conversion

### BUKKIT MODULE (`leaksentinel-bukkit/src/main/java`)

#### Core Classes

**`es.shiroh.leaksentinel_bukkit.LeakSentinelBukkit`**
- **Purpose**: Main plugin class for Bukkit/Spigot servers
- **Responsibilities**:
  - Receives plugin messages from Velocity proxy
  - Displays security alerts (titles, messages, sounds)
  - Applies security effects (blindness, action bar warnings)
  - Handles configuration reloading
  - Supports both proxy-forwarded and standalone modes
- **Connects to**: LeakSentinel Proxy (via plugin messages), nLogin (standalone mode)
- **Key Features**:
  - Plugin message channel registration
  - Alert message processing from proxy
  - Effects message processing for security warnings
  - Sound and visual effect management

**`es.shiroh.leaksentinel_bukkit.ApiManager`**
- **Purpose**: API manager for standalone Bukkit mode
- **Responsibilities**: Same as proxy ApiManager but for direct Bukkit integration
- **Connects to**: External API, local nLogin events
- **Key Features**: Identical to proxy version for standalone operation

#### Commands

**`es.shiroh.leaksentinel_bukkit.commands.ReloadCommand`**
- **Purpose**: Handles plugin configuration reloading
- **Responsibilities**:
  - Processes /leaksreload command
  - Reloads plugin configuration
  - Provides user feedback
- **Connects to**: LeakSentinelBukkit main class
- **Key Features**:
  - Permission checking
  - Configuration refresh
  - User notification

#### Utilities

**`es.shiroh.leaksentinel_bukkit.utils.ChatUtils`**
- **Purpose**: Message formatting utilities for Bukkit
- **Responsibilities**: Same as proxy version but for Bukkit environment
- **Connects to**: All Bukkit classes that display messages
- **Key Features**: Legacy color code conversion for Bukkit

## Configuration Files

### Proxy Configuration (`leaksentinel-proxy/src/main/resources/config.yml`)
- **Purpose**: Main configuration for proxy plugin
- **Key Sections**:
  - Server mode selection (PROXY/STANDALONE)
  - API connection settings
  - Alert configuration (titles, sounds, effects)
  - Message customization
  - Backend server targeting

### Bukkit Configuration (`leaksentinel-bukkit/src/main/resources/config.yml`)
- **Purpose**: Configuration for Bukkit plugin
- **Key Sections**:
  - Standalone mode settings
  - API configuration (for standalone)
  - Message templates
  - Alert display settings
  - Effects configuration

### Plugin Metadata
- **`velocity-plugin.json`**: Velocity plugin metadata
- **`plugin.yml`**: Bukkit plugin metadata with commands and permissions

## Data Flow

### PROXY Mode Flow:
1. Player logs in → nLogin event triggered
2. ProxyListener intercepts login/register event
3. ApiManager queries external leak database
4. If compromised: Alert forwarded to backend via plugin messages
5. Backend Bukkit plugin receives message and displays alert
6. Security effects applied (blindness, action bar)

### STANDALONE Mode Flow:
1. Player logs in → nLogin event triggered
2. VelocityStandaloneListener intercepts event
3. ApiManager queries external leak database
4. If compromised: Alert displayed directly to player
5. Security effects applied locally

## Key Technologies

- **Velocity API**: Proxy server integration
- **Bukkit/Spigot API**: Server plugin integration
- **Adventure Components**: Modern text handling
- **nLogin API**: Authentication event integration
- **JSON**: API communication and plugin messages
- **YAML**: Configuration file format
- **HTTP/REST**: External API communication

## Security Features

- **Password Validation**: Checks against known breach databases
- **Real-time Alerts**: Immediate notification of compromised credentials
- **Visual Effects**: Blindness and action bar warnings
- **Server Coordination**: Cross-server player tracking
- **Configurable Responses**: Customizable alert messages and effects
- **Debug Logging**: Controlled logging for troubleshooting

## Extension Points

- **ConfigurableListener Interface**: Allows new listener types
- **Plugin Message Channels**: Extensible communication system
- **Configuration System**: Flexible YAML-based settings
- **API Integration**: Modular external service connection
