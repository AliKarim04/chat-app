package org.example;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service léger qui appelle Gemini depuis le serveur du chat.
 */
final class GeminiClient {
    private static final String DEFAULT_MODEL = "gemini-flash-latest";
    private static final int MAX_ATTEMPTS = 2;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();
    private final String apiKey;
    private final String model;

    /**
     * Charge la configuration depuis les variables système ou le fichier .env.
     */
    GeminiClient() {
        Map<String, String> envFile = loadEnvFile();
        apiKey = firstConfigured(
                System.getenv("GEMINI_API_KEY"),
                envFile.get("GEMINI_API_KEY"));
        model = firstConfigured(
                System.getenv("GEMINI_MODEL"),
                envFile.get("GEMINI_MODEL"),
                DEFAULT_MODEL);
    }

    /**
     * Indique si Gemini peut être appelé.
     *
     * @return true quand une clé API est disponible
     */
    boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Demande une réponse texte à Gemini.
     *
     * @param prompt question ou message à traiter
     * @return réponse générée
     * @throws IOException si la requête ou la réponse échoue
     * @throws InterruptedException si l'attente est interrompue
     */
    String generate(String prompt) throws IOException, InterruptedException {
        if (!isConfigured()) {
            throw new IOException("GEMINI_API_KEY est absente du fichier .env.");
        }

        String body = "{\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":"
                + jsonString(prompt) + "}]}]}";
        URI uri = URI.create(
                "https://generativelanguage.googleapis.com/v1beta/models/"
                        + model + ":generateContent");

        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .timeout(Duration.ofSeconds(90))
                .build();

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                HttpResponse<String> response =
                        httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status >= 200 && status < 300) {
                    return extractText(response.body());
                }
                if ((status == 503 || status == 429) && attempt < MAX_ATTEMPTS) {
                    Thread.sleep(1000L * attempt);
                    continue;
                }
                throw new IOException(apiError(status, response.body()));
            } catch (HttpTimeoutException e) {
                if (attempt == MAX_ATTEMPTS) {
                    throw new IOException(
                            "La requête Gemini a expiré après 90 secondes. "
                                    + "Vérifiez la connexion Internet ou réessayez.",
                            e);
                }
                Thread.sleep(1000L * attempt);
            }
        }
        throw new IOException("Gemini est temporairement indisponible.");
    }

    /**
     * Recherche le fichier .env depuis le dossier courant puis ses dossiers parents.
     *
     * @return valeurs clés/valeurs trouvées
     */
    private static Map<String, String> loadEnvFile() {
        Map<String, String> values = new LinkedHashMap<>();
        Path directory = Path.of("").toAbsolutePath().normalize();

        while (directory != null) {
            Path env = directory.resolve(".env");
            if (Files.isRegularFile(env)) {
                try {
                    for (String line : Files.readAllLines(env, StandardCharsets.UTF_8)) {
                        String trimmed = line.replaceFirst("^\\uFEFF", "").trim();
                        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                            continue;
                        }
                        if (trimmed.startsWith("export ")) {
                            trimmed = trimmed.substring("export ".length()).trim();
                        }
                        int separator = trimmed.indexOf('=');
                        if (separator > 0) {
                            String key = trimmed.substring(0, separator).trim();
                            String value = trimmed.substring(separator + 1).trim();
                            if (value.length() >= 2
                                    && ((value.startsWith("\"") && value.endsWith("\""))
                                    || (value.startsWith("'") && value.endsWith("'")))) {
                                value = value.substring(1, value.length() - 1);
                            }
                            values.putIfAbsent(key, value);
                        }
                    }
                } catch (IOException e) {
                    throw new IllegalStateException(
                            "Impossible de lire le fichier .env : " + env, e);
                }
                break;
            }
            directory = directory.getParent();
        }
        return values;
    }

    /**
     * Retourne la première valeur configurée.
     *
     * @param values valeurs à tester
     * @return première valeur non vide
     */
    private static String firstConfigured(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    /**
     * Échappe une chaîne pour l'insérer dans une requête JSON.
     *
     * @param value texte à échapper
     * @return chaîne JSON entourée de guillemets
     */
    private static String jsonString(String value) {
        String text = value == null ? "" : value;
        return "\"" + text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t") + "\"";
    }

    /**
     * Extrait le texte de la réponse Gemini.
     *
     * @param response corps JSON reçu
     * @return texte généré
     * @throws IOException si aucun texte n'est trouvé
     */
    private static String extractText(String response) throws IOException {
        Pattern pattern = Pattern.compile("\"text\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
        Matcher matcher = pattern.matcher(response);
        if (!matcher.find()) {
            throw new IOException("Réponse Gemini sans texte valide.");
        }
        return unescapeJson(matcher.group(1));
    }

    /**
     * Transforme les erreurs techniques Google en messages lisibles dans le chat.
     */
    private static String apiError(int status, String responseBody) {
        if (status == 503) {
            return "Gemini est actuellement surchargé. Réessayez dans quelques instants.";
        }
        if (status == 429) {
            return "Le quota ou la limite de requêtes Gemini est atteint. Réessayez plus tard.";
        }
        if (status == 401 || status == 403) {
            return "La clé Gemini est invalide ou n’a pas accès à ce modèle.";
        }
        if (status == 404) {
            return "Le modèle Gemini configuré est introuvable.";
        }
        if (status == 400) {
            return "Gemini n’a pas pu traiter cette demande.";
        }
        return "Gemini a rencontré une erreur temporaire (statut " + status + ").";
    }

    /**
     * Décode les échappements JSON simples dans une réponse.
     *
     * @param text texte échappé
     * @return texte lisible
     */
    private static String unescapeJson(String text) {
        return text
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }
}
