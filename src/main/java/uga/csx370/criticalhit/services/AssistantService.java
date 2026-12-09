package uga.csx370.criticalhit.services;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList; 
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import uga.csx370.criticalhit.models.AssistantResult;
import uga.csx370.criticalhit.models.Game;

/**
 * Game finder in common terms, for example.
 * It would say something like "best RPGs on PC".
 * The prompt is sent to Gemini API, which then returns the genre and the JSON. 
 * Those are checked against the lists from the database and is used in the search.
 * If there is no API key or if it fails in general, it does a basic keyword match
 */

@Service
public class AssistantService {

    private static final String MODEL = "gemini-3.5-flash-lite";
    private final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/";

    private final GameService gameService;
    private final String apiKey;
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();   

    @Autowired
    public AssistantService(GameService gameService,
            @Value("${gemini.api.key:}") String apiKey) {
        this.gameService = gameService;
        this.apiKey = apiKey;
    }

    public AssistantResult ask(String prompt) {
        String p = prompt.toLowerCase();
        List<String> understood = new ArrayList<>();
        //ask gemini for the genre and the platform. if not, it uses keywords.

        List<String> genres = gameService.getGenres();
        List<String> platforms = gameService.getPlatforms();
        String[] fromGemini = askGemini(prompt, genres, platforms);
        understood.add(fromGemini != null ? "Interpreted by Gemini" : "Interpreted by keyword matching");

        String genre = null;
        if (fromGemini != null) {
            genre = fromGemini[0];
        } else {
            for (String g : genres) {
                if (p.contains(g.toLowerCase()) || p.contains(g.toLowerCase().replace("-", " "))) {
                    genre = g;
                }
            }
            if (genre == null) {
                genre = genreFromSynonym(p, genres);
            }
        }
        if (genre != null) {
            understood.add("Genre: " + genre);
        }

        String platform = null;
        if (fromGemini != null) {
            platform = fromGemini[1];
        } else {
            for (String pl : platforms) {
                if (containsWord(p, pl.toLowerCase())) {
                    platform = pl;
                }
            }
            if (platform == null) {
                platform = platformFromNickname(p, platforms);
            }
        }
        if (platform != null) {
            understood.add("Platform: " + platform);
        }

        boolean onlyGood = p.matches(".*\\b(best|top|great|highly rated|good|must play)\\b.*");
        if (onlyGood) {
            understood.add("Rated 4.0 or higher");
        }

        List<Game> games = gameService.searchGames(null, genre, platform, "rating").stream()
                .filter(g -> !onlyGood || g.getAvgRating() >= 4.0)
                .toList();

        if (genre == null && platform == null && !onlyGood) {
            understood.add("No filters recognized, showing the highest rated games");
        }
        return new AssistantResult(prompt, understood, games);
    }

    //Ask gemini for the genre and platform. Returns null if there is no key or if the call fails.

    private String[] askGemini(String prompt, List<String> genres, List<String> platforms) {
        if (apiKey.isBlank()) {
            return null;
        }
        String instructions = "Turn a request for video games into search filters. "
                + "Reply with only JSON like {\"genre\": ..., \"platform\": ...}. "
                + "genre must be one of " + genres + " or null. "
                + "platform must be one of " + platforms + " or null.";
        try {
            Map<String, Object> body = Map.of(
                    "systemInstruction", Map.of("parts", List.of(Map.of("text", instructions))),
                    "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of("responseMimeType", "application/json"));

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL + MODEL + ":generateContent"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)

    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            //The answer would be in JSON text
            String reply = objectMapper.readTree(response.body())
                    .path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
            JsonNode json = objectMapper.readTree(reply);

            //only keep values that exist in the list
            return new String[] { findExact(genres, json.path("genre").asText()),
                    findExact(platforms, json.path("platform").asText()) };
        } catch (Exception e) {
            System.err.println("Gemini request failed: " + e.getMessage());
            return null;
        }
    }

    private static String findExact(List<String> options, String value) {
        for (String option : options) {
            if (option.equalsIgnoreCase(value)) {
                return option;
            }
        }
        return null;
    }


    // Everyday words for a genre. Each word lists genres to try in order; only a
    // genre that exists in the database is used.
    private static String genreFromSynonym(String p, List<String> genres) {
        List<String> tries = new ArrayList<>();
        if (p.contains("fps") || p.contains("shoot") || p.contains("gun")) {
            tries.add("Shooter");
        }
        if (p.contains("role playing") || p.contains("role-playing")) {
            tries.add("RPG");
        }
        if (p.contains("cozy") || p.contains("relaxing") || p.contains("chill")) {
            tries.addAll(List.of("Simulation", "Puzzle"));
        }
        if (p.contains("open world") || p.contains("explore")) {
            tries.add("Adventure");
        }
        if (p.contains("friends") || p.contains("party")) {
            tries.addAll(List.of("Party", "Sports"));
        }
        if (p.contains("hockey") || p.contains("soccer") || p.contains("football") || p.contains("basketball")) {
            tries.add("Sports");
        }
        if (p.contains("jump")) {
            tries.add("Platformer");
        }
        for (String t : tries) {
            String match = findExact(genres, t);
            if (match != null) {
                return match;
            }
        }
        return null;
    }

    // Short names people use for a platform, e.g. "switch" for "Nintendo Switch".
    private static final Map<String, String> PLATFORM_NICKNAMES = Map.of(
            "switch", "Nintendo Switch",
            "ps4", "PlayStation",
            "ps5", "PlayStation",
            "steam", "PC",
            "computer", "PC",
            "phone", "Mobile",
            "iphone", "Mobile",
            "android", "Mobile");

    private static String platformFromNickname(String p, List<String> platforms) {
        for (Map.Entry<String, String> nickname : PLATFORM_NICKNAMES.entrySet()) {
            if (containsWord(p, nickname.getKey())) {
                String match = findExact(platforms, nickname.getValue());
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    // true if word appears in text as a whole word ("pc" matches "on pc", not "pcs")
    private static boolean containsWord(String text, String word) {
        return Pattern.compile("\\b" + Pattern.quote(word) + "\\b").matcher(text).find();
    }
}
