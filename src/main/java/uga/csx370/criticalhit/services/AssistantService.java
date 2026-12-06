package uga.csx370.criticalhit.services;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList; 
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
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
 * It would say something like "games on switch after 2017".
 * The prompt is sent to Gemini API, which then returns the genre and the JSON. 
 * Those are checked against the lists from the database and is used in the search.
 * If there is no API key or if it fails in general, it does a basic keyword match
 */

@Service
public class AssistantService {

    private static final Pattern AFTER_YEAR = Pattern.compile("(?:after|since|newer than) (\\d{4})");
    private static final Pattern BEFORE_YEAR = Pattern.compile("(?:before|older than) (\\d{4})");

    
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

        String[] fromGemini = askGemini(prompt, gameService.getGenres(), gameService.getPlatforms());
        understood.add(fromGemini != null ? "Interpreted by Gemini" : "Interpreted by keyword matching");
    
        String genre = null;
        if (fromGemini != null) {
            genre = fromGemini[0];
        } else {
            for (String g : gameService.getGenres()) {
                if (p.contains(g.toLowerCase()) || p.contains(g.toLowerCase().replace("-", " "))) {
                    genre = g;
                }
            }
            if (genre == null) {
                genre = genreFromSynonym(p);
            }
        }
        if (genre != null) {
            understood.add("Genre: " + genre);
        }

        String platform = null;
        if (fromGemini != null) {
            platform = fromGemini[1];
        } else {
            for (String pl : gameService.getPlatforms()) {
                if (Pattern.compile("\\b" + Pattern.quote(pl.toLowerCase()) + 
                "\\b").matcher(p).find()) {
                    platform = pl;
                }
            }
        }
        if (platform != null) {
            understood.add("Platform: " + platform);
        }

        int afterYear = yearFrom(AFTER_YEAR, p);
        int beforeYear = yearFrom(BEFORE_YEAR, p);
        if (afterYear > 0) {
            understood.add("Released after " + afterYear);
        }
        if (beforeYear > 0) {
            understood.add("Released before " + beforeYear);
        }

        boolean onlyGood = p.matches(".*\\b(best|top|great|highly rated|good|must play)\\b.*");
        if (onlyGood) {
            understood.add("Rated 4.0 or higher");
        }

        List<Game> games = gameService.searchGames(null, genre, platform, "rating").stream()
                .filter(g -> afterYear == 0 || g.getReleaseYear() > afterYear)
                .filter(g -> beforeYear == 0 || g.getReleaseYear() < beforeYear)
                .filter(g -> !onlyGood || g.getAvgRating() >= 4.0)
                .toList();

        if (understood.isEmpty()) {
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


    private static String genreFromSynonym(String p) {
        if (p.contains("fps") || p.contains("shoot")) {
            return "Shooter";
        }
        if (p.contains("role playing") || p.contains("role-playing")) {
            return "RPG";
        }
        if (p.contains("cozy") || p.contains("relaxing") || p.contains("farming")) {
            return "Simulation";
        }
        if (p.contains("open world") || p.contains("adventure")) {
            return "Action-Adventure";
        }
        if (p.contains("friends") || p.contains("party")) {
            return "Party";
        }
        return null;
    }

    private static int yearFrom(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }
}
