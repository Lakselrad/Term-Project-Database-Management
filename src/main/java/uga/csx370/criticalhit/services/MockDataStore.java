package uga.csx370.criticalhit.services;

import java.time.LocalDate;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import uga.csx370.criticalhit.models.LibraryEntry;
import uga.csx370.criticalhit.models.User;

/**
 * TEMPORARY in-memory data so the front-end works before the database exists.
 * Everything here resets when the app restarts.
 *
 * GameService already reads games and reviews from MySQL. When UserService
 * and LibraryService are connected too, delete this class.
 */
@Component
public class MockDataStore {

    // Demo accounts all use this password.
    public static final String DEMO_PASSWORD = "password123";

    // Keyed by lowercase username.
    final Map<String, User> users = new ConcurrentHashMap<>();
    final Map<String, String> passwordHashes = new ConcurrentHashMap<>();
    // username -> (gameId -> entry)
    final Map<String, Map<Integer, LibraryEntry>> libraries = new ConcurrentHashMap<>();

    private final Random random = new Random(370);

    public MockDataStore() {
        seedUsers();
        seedLibraries();
    }

    void addUser(User user, String passwordHash) {
        String key = user.getUsername().toLowerCase();
        users.put(key, user);
        passwordHashes.put(key, passwordHash);
        libraries.put(key, new ConcurrentHashMap<>());
    }

    private void seedUsers() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode(DEMO_PASSWORD);
        String[][] demoUsers = {
                { "alex", "Alex Rivera", "RPG addict. Will 100% anything with a map." },
                { "jordan", "Jordan Lee", "Speedrunner in training." },
                { "sam", "Sam Patel", "Cozy games and puzzle games only, please." },
                { "taylor", "Taylor Kim", "Competitive shooters, late nights." },
                { "riley", "Riley Chen", "Indie game enthusiast." },
                { "casey", "Casey Morgan", "I play everything at least once." },
                { "morgan", "Morgan Brooks", "Retro collector and Nintendo fan." },
                { "jamie", "Jamie Ortiz", "Story first, gameplay second." },
        };
        for (String[] u : demoUsers) {
            LocalDate joined = LocalDate.now().minusDays(400 + random.nextInt(600));
            addUser(new User(u[0], u[1], u[2], joined), hash);
        }
    }

    private void seedLibraries() {
        // Games now live in MySQL; ids that do not exist there are skipped by LibraryService.
        for (String username : users.keySet()) {
            Map<Integer, LibraryEntry> library = libraries.get(username);
            for (int i = 0; i < 6; i++) {
                int gameId = 1 + random.nextInt(20);
                String status = LibraryEntry.STATUSES.get(random.nextInt(LibraryEntry.STATUSES.size()));
                library.put(gameId, new LibraryEntry(gameId, status, LocalDate.now().minusDays(random.nextInt(200))));
            }
        }
    }
}
