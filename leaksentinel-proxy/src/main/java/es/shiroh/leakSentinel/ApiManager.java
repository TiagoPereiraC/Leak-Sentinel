package es.shiroh.leakSentinel;

/**
 * API Manager for LeakSentinel Proxy
 *
 * This class handles HTTP requests to the leak detection API.
 * It connects to external databases to check if usernames have
 * compromised passwords in known data breaches.
 *
 * Features:
 * - Constructs proper API URLs with endpoint handling
 * - Manages HTTP authentication with Basic Auth
 * - Parses JSON responses containing password data
 * - Returns list of compromised passwords for validation
 */

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.logging.Logger;

public class ApiManager {
    private final String apiUrl;
    private final String apiUsername;
    private final String apiPassword;
    private final Logger logger;
    private final boolean debugMode;

    public ApiManager(String apiUrl, String apiUsername, String apiPassword, Logger logger, boolean debugMode) {
        this.apiUrl = apiUrl;
        this.apiUsername = apiUsername;
        this.apiPassword = apiPassword;
        this.logger = logger;
        this.debugMode = debugMode;
    }

    public List<String> getCompromisedPasswords(String username) throws IOException {
        String encodedUsername = URLEncoder.encode(username, StandardCharsets.UTF_8);
        String requestUrl = apiUrl;

        // Handle URLs that already include the endpoint
        if (requestUrl.contains("/finder/name/")) {
            if (!requestUrl.endsWith("/")) {
                requestUrl += "/";
            }
            requestUrl += encodedUsername;
        } else {
            if (requestUrl.endsWith("/")) {
                requestUrl = requestUrl.substring(0, requestUrl.length() - 1);
            }
            requestUrl += "/finder/name/" + encodedUsername;
        }

        if (debugMode) {
            logger.info("Consulta API: " + requestUrl);
        }

        URL url = new URL(requestUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        String credentials = apiUsername + ":" + apiPassword;
        String encodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        conn.setRequestProperty("Authorization", "Basic " + encodedCredentials);

        int responseCode = conn.getResponseCode();

        if (debugMode) {
            logger.info("Código respuesta API: " + responseCode);
        }

        if (responseCode == HttpURLConnection.HTTP_OK) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                String responseString = response.toString();

                if (responseString.trim().isEmpty()) {
                    if (debugMode) {
                        logger.warning("API devolvió respuesta vacía para: " + username);
                    }
                    return new ArrayList<>();
                }

                JSONArray passwordsArray;
                try {
                    passwordsArray = new JSONArray(responseString);
                } catch (Exception e) {
                    logger.severe("Error parseando JSON de API: " + e.getMessage());
                    if (debugMode) {
                        logger.severe("Respuesta que causó error: " + responseString);
                    }
                    throw new IOException("Error parsing JSON response: " + e.getMessage());
                }

                List<String> passwords = new ArrayList<>();

                for (int i = 0; i < passwordsArray.length(); i++) {
                    JSONObject passwordEntry = passwordsArray.getJSONObject(i);

                    if (passwordEntry.has("password") && !passwordEntry.isNull("password")) {
                        String password = passwordEntry.getString("password");

                        if (password != null && !password.equals("null") && !password.trim().isEmpty()) {
                            passwords.add(password);
                        }
                    }
                }

                return passwords;
            }
        } else if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
            if (debugMode) {
                logger.info("Usuario '" + username + "' no encontrado en BD filtraciones (404)");
            }
            return new ArrayList<>();
        } else {
            String errorResponse = "";
            try (BufferedReader errorReader = new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                StringBuilder errorBuilder = new StringBuilder();
                String errorLine;
                while ((errorLine = errorReader.readLine()) != null) {
                    errorBuilder.append(errorLine);
                }
                errorResponse = errorBuilder.toString();
            } catch (Exception e) {
                errorResponse = "No se pudo leer respuesta de error";
            }

            logger.severe("Error API - Código: " + responseCode + ", Respuesta: " + errorResponse);
            throw new IOException("HTTP error code: " + responseCode + " - " + errorResponse);
        }
    }
}
