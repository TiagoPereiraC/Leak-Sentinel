package es.shiroh.leaksentinel_bukkit;

// Gestor de API para Bukkit - Maneja las consultas HTTP a la API de contraseñas filtradas

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.logging.Logger;

public class ApiManager {
    private final String apiUrl;
    private final String apiUsername;
    private final String apiPassword;
    private final Logger logger;

    public ApiManager(String apiUrl, String apiUsername, String apiPassword, Logger logger) {
        this.apiUrl = apiUrl;
        this.apiUsername = apiUsername;
        this.apiPassword = apiPassword;
        this.logger = logger;
    }

    public List<String> getCompromisedPasswords(String username) throws IOException {
        String requestUrl = apiUrl + "/" + username;
        URL url = new URL(requestUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");

        String credentials = apiUsername + ":" + apiPassword;
        String encodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encodedCredentials);

        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                JSONObject jsonResponse = new JSONObject(response.toString());
                JSONArray passwordsArray = jsonResponse.getJSONArray("passwords");

                List<String> passwords = new ArrayList<>();
                for (int i = 0; i < passwordsArray.length(); i++) {
                    passwords.add(passwordsArray.getString(i));
                }
                return passwords;
            }
        } else if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
            return new ArrayList<>();
        } else {
            throw new IOException("HTTP error code: " + responseCode);
        }
    }
}
