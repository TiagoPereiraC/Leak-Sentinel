package es.shiroh.leaksentinel_bukkit.utils;

// Utilidades para manejo de mensajes de chat en Bukkit - Convierte códigos de color legacy a componentes modernos

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class ChatUtils {

    public static Component translateLegacyColorCodes(String message) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(message);
    }
}
