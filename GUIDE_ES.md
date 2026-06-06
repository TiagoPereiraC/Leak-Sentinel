# Guía de Instalación y Configuración de LeakSentinel

Esta guía proporciona instrucciones detalladas para instalar, configurar y usar el conjunto de plugins LeakSentinel.

## Instalación

### 1. LeakSentinel-Proxy (Velocity)
1. Descarga el archivo `LeakSentinel-Proxy.jar`. (Nota: Especifica dónde los usuarios pueden descargar los JARs oficiales, ej.: "desde nuestro Discord" o una página de versiones).
2. Coloca el archivo `.jar` en la carpeta `/plugins` de tu servidor proxy Velocity.
3. Reinicia tu proxy Velocity.
4. El archivo de configuración `config.yml` se generará en `plugins/LeakSentinel/` (o `plugins/leaksentinel/`) después de la primera ejecución. Por favor, verifica el nombre exacto de la carpeta.

### 2. LeakSentinel-Bukkit (Bukkit/Spigot/Paper)
1. Descarga el archivo `LeakSentinel-Bukkit.jar`. (Nota: Especifica la fuente de descarga).
2. Coloca el archivo `.jar` en la carpeta `/plugins` de tu servidor Bukkit. Esto es necesario para:
    - Servidores que se ejecutan en modo Standalone (`standalone-mode: true` en su configuración).
    - Servidores de juego backend designados en la lista `alert-target-servers` del proxy (para manejar efectos y mostrar alertas reenviadas por el proxy).
3. Reinicia tu(s) servidor(es) Bukkit.
4. El archivo de configuración `config.yml` se generará en `plugins/LeakSentinelBukkit/` después de la primera ejecución.

## Explicación de los Modos de Operación

Entender los diferentes modos de operación es clave para configurar LeakSentinel correctamente.

### A. Modo Integrado con Proxy (Recomendado para Redes Multi-Servidor)
- **Componentes:** `LeakSentinel-Proxy` en Velocity + `LeakSentinel-Bukkit` en uno o más servidores de juego backend.
- **Cómo funciona:**
    - El plugin del proxy (LeakSentinel-Proxy) se configura con `server-mode: PROXY`.
    - Detecta posibles fugas de credenciales cuando los jugadores inician sesión en el proxy.
    - Si una cuenta es marcada y `forward-alerts-to-backend: true` (en el `config.yml` del proxy), el plugin del proxy envía información detallada de la alerta al plugin LeakSentinel-Bukkit en el servidor de juego backend específico al que se conecta el jugador. Este servidor backend debe estar listado en `alert-target-servers` del proxy.
    - El plugin de Bukkit luego muestra la alerta completa (mensajes, título, sonido - según se define en el `config.yml` del proxy) y aplica cualquier efecto configurado del lado del servidor (como mensajes en la barra de acción o ceguera).
- **Configuración Principal:** La mayoría de las configuraciones de alerta (mensajes, sonidos, efectos) se configuran en el **`config.yml` del plugin del proxy**. El `config.yml` del plugin de Bukkit en este modo tiene `standalone-mode: false` y define principalmente su propio `plugin-prefix`.

### B. Modo Standalone (Velocity)
- **Componentes:** `LeakSentinel-Proxy` en Velocity únicamente.
- **Cómo funciona:**
    - Requiere `server-mode: STANDALONE` en el `config.yml` del proxy.
    - El plugin del proxy usa eventos de nLogin directamente en el proxy para verificar credenciales.
    - Las alertas (mensajes, títulos, sonidos) son configuradas y mostradas directamente por el plugin del proxy al jugador conectado al proxy.
    - No se necesita interacción del plugin de Bukkit para estas alertas.
- **Configuración Principal:** `config.yml` del plugin del proxy.

### C. Modo Standalone (Bukkit)
- **Componentes:** `LeakSentinel-Bukkit` en un servidor Bukkit únicamente.
- **Cómo funciona:**
    - Requiere `standalone-mode: true` en el `config.yml` del plugin de Bukkit.
    - El plugin de Bukkit usa eventos de nLogin en el servidor Bukkit local para verificar credenciales.
    - Las alertas son configuradas y mostradas por el propio plugin de Bukkit.
    - No se necesita interacción del plugin del proxy para estas alertas.
- **Configuración Principal:** `config.yml` del plugin de Bukkit.

## Configuración

La configuración se gestiona mediante archivos `config.yml` en la carpeta de datos respectiva de cada plugin.

### 1. Plugin del Proxy (`plugins/LeakSentinel/config.yml` en Velocity)
Este es el archivo de configuración principal cuando se usa el Modo Integrado con Proxy.

```yaml
# Velocity Proxy: plugins/LeakSentinel/config.yml (Opciones Clave)

# Modo de operación: PROXY (recomendado para redes) o STANDALONE (solo proxy, usa nLogin)
server-mode: PROXY

# Credenciales API para el servicio de verificación de fugas
api:
  url: "TU_API_URL_AQUI"        # Proporcionada por el servicio LeakSentinel
  username: "TU_API_USERNAME"   # Proporcionada por el servicio LeakSentinel
  password: "TU_API_PASSWORD"   # Proporcionada por el servicio LeakSentinel

# Prefijo para los mensajes enviados por este plugin del proxy
plugin-prefix: "&7[&eLeakSentinel-Velocity&7] "

# --- Ajustes para el modo PROXY ---
# Habilitar reenvío de alertas a servidores Bukkit backend
forward-alerts-to-backend: true

# Lista de nombres de servidores backend (como se definen en tu config de Velocity) 
# donde el plugin de Bukkit debería mostrar alertas completas y efectos.
alert-target-servers:
  - "survival"
  - "lobby"
  # - "skyblock" 

# --- Personalización de Alertas (usado por el Proxy en STANDALONE o enviado a Bukkit en modo PROXY) ---
alert:
  # Mensajes de chat enviados a un jugador comprometido
  breach-message:
    - "&cTu nombre de usuario fue encontrado en una brecha de datos."
    - "&cPor favor, considera cambiar tu contraseña por seguridad."
  
  # Alerta de título en pantalla
  title: "&4Alerta de Seguridad"
  subtitle: "&c¡Contraseña Comprometida!"
  title-fade-in-ticks: 10   # 0.5 segundos (1 tick = 0.05s)
  title-stay-ticks: 70      # 3.5 segundos
  title-fade-out-ticks: 20  # 1.0 segundo
  
  # Alerta sonora
  sound: "BLOCK_ANVIL_PLACE"  # Nombre del sonido de Minecraft. Usa "NONE" para deshabilitar.
  sound-source: "MASTER"      # Categoría de sonido válida (MASTER, PLAYER, etc.)
  sound-volume: 1.0           # Volumen (0.0 a 1.0+)
  sound-pitch: 1.0            # Tono (0.5 a 2.0)

  # Efectos aplicados en el servidor Bukkit (si forward-alerts-to-backend: true)
  actionbar-message: "&c¡Tu cuenta puede estar comprometida! ¡Cambia tu contraseña!" # Mensaje en la barra de acción
  blindness-duration-seconds: 10  # Duración del efecto de ceguera en segundos (0 para deshabilitar)

# Mensaje mostrado en un /leak reload exitoso
reload-message: "&aConfiguración de LeakSentinel-Proxy recargada exitosamente."
# Mensaje para jugadores sin permiso para comandos del proxy
no-permission-message: "&cNo tienes permiso para usar este comando."
```
- **`server-mode`**: `PROXY` para integración con el plugin de Bukkit, o `STANDALONE` para operación solo del proxy (necesita nLogin).
- **`api`**: Credenciales para el servicio externo de verificación de fugas. **Esencial para que el plugin funcione.**
- **`plugin-prefix`**: Prefijo de chat para mensajes originados desde el plugin del proxy.
- **`forward-alerts-to-backend`**: Si es `true` (y en modo `PROXY`), las alertas se envían al plugin de Bukkit en los `alert-target-servers` especificados.
- **`alert-target-servers`**: Una lista de los nombres de tus servidores backend (deben coincidir con los nombres en tu `config.toml` de Velocity) donde el plugin de Bukkit manejará y mostrará la alerta completa.
- **`alert.*`**: Esta sección define todos los aspectos de la alerta mostrada a un jugador comprometido. En modo `PROXY` con reenvío, estos ajustes se envían al plugin de Bukkit.
    - `breach-message`: Los mensajes de chat.
    - `title`, `subtitle`, `title-*-ticks`: Para el título grande en pantalla.
    - `sound`, `sound-source`, `sound-volume`, `sound-pitch`: Para el efecto de sonido.
    - `actionbar-message`: Texto mostrado en la barra de acción en el servidor Bukkit.
    - `blindness-duration-seconds`: Duración del efecto de ceguera en el servidor Bukkit.
- **`reload-message` / `no-permission-message`**: Mensajes informativos para comandos del proxy.

### 2. Plugin de Bukkit (`plugins/LeakSentinelBukkit/config.yml` en Servidor Bukkit)

```yaml
# Servidor Bukkit: plugins/LeakSentinelBukkit/config.yml (Opciones Clave)

# Establecer en true para que Bukkit opere independientemente (necesita nLogin y credenciales API abajo).
# Establecer en false para actuar como un manejador de efectos/alertas para el proxy (recomendado para redes).
standalone-mode: false

# Credenciales API - SÓLO usadas si standalone-mode: true
api:
  url: "TU_API_URL_AQUI"
  username: "TU_API_USERNAME"
  password: "TU_API_PASSWORD"

messages:
  # Prefijo de chat para mensajes originados desde este plugin de Bukkit
  plugin-prefix: "&7[&bLeakSentinel-Bukkit&7] "
  
  # Mensajes usados SÓLO si standalone-mode: true
  compromised-password:
    - "&c¡Advertencia! Tu contraseña ha aparecido en una brecha de datos."
    - "&cSe recomienda encarecidamente cambiarla de inmediato."
  secure-password: "&aTu contraseña parece ser segura y no se encuentra en brechas conocidas."

# Ajustes de alerta (títulos, sonidos, etc.) - Usados principalmente si standalone-mode: true.
# En modo integrado con proxy (standalone-mode: false), el plugin de Bukkit recibe la mayoría
# del contenido de la alerta (como títulos, mensajes específicos, sonidos) desde el plugin del proxy.
# Sin embargo, esta sección aún puede definir valores de respaldo/predeterminados si es necesario,
# o para tipos de alerta originados en Bukkit si se añaden en el futuro.
alerts:
  title: "&4Alerta de Seguridad" # Título de respaldo/standalone
  subtitle: "&c¡Contraseña Comprometida!" # Subtítulo de respaldo/standalone
  sound: "BLOCK_ANVIL_PLACE" # Sonido de respaldo/standalone
  # ... otros ajustes de sonido ...
```
- **`standalone-mode`**:
    - `false`: (Recomendado para redes) El plugin de Bukkit actúa como un manejador de alertas/efectos para el proxy. Usará el contenido de la alerta (mensajes, títulos, sonidos) enviado por el proxy.
    - `true`: El plugin de Bukkit opera independientemente, verificando eventos locales de nLogin. Requiere sus propias credenciales `api` y usa su propia configuración de `messages` y `alerts` para mostrar advertencias.
- **`api`**: Credenciales para el servicio de verificación de fugas. **SÓLO usadas si `standalone-mode: true`.**
- **`messages.plugin-prefix`**: Prefijo de chat para mensajes originados desde el propio plugin de Bukkit (ej., alertas standalone, mensajes de estado locales).
- **`messages.compromised-password` / `secure-password`**: Mensajes de alerta usados por el plugin de Bukkit cuando está en `standalone-mode: true`.
- **`alerts.*`**: Ajustes de visualización de alertas (títulos, sonidos) usados por el plugin de Bukkit cuando está en `standalone-mode: true`. En modo integrado con proxy, estos son típicamente sobrescritos por lo que envía el proxy.

## Comandos y Permisos

### Proxy (Velocity)
- **`/leak reload`**
    - Descripción: Recarga la configuración de LeakSentinel-Proxy desde `config.yml`.
    - Permiso: `leaksentinel.proxy.reload` (Nota: confirma el nodo de permiso real si es diferente, ej., `leaksentinel.reload` si se usa desde el constructor principal de comandos)
    - Predeterminado: OP
- **`/leak status`**
    - Descripción: Muestra el modo de operación actual (`PROXY` o `STANDALONE`) de LeakSentinel-Proxy.
    - Permiso: `leaksentinel.proxy.status` (Nota: confirma el nodo de permiso real si es diferente, ej., `leaksentinel.status`)
    - Predeterminado: OP

### Bukkit
- **`/lsbukkitreload`**
    - Descripción: Recarga la configuración de LeakSentinel-Bukkit desde su `config.yml`.
    - Permiso: `leaksentinel.bukkit.reload`
    - Predeterminado: OP