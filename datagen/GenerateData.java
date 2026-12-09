import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Generates the users, reviews, helpful votes and library entries in data.sql.
 *
 * The games, genres and platforms at the top of data.sql are written by hand. This program
 * writes everything after them, as SQL, to standard output. A fixed random seed gives the same
 * data on every run; only the BCrypt hashes change, because BCrypt adds a new random salt.
 *
 * Run it from the project root. The classpath is the BCrypt library the app already uses
 * (Maven downloads it into ~/.m2 the first time the project is built):
 *
 *   M2=~/.m2/repository/org/springframework
 *   java -cp $M2/security/spring-security-crypto/6.1.4/spring-security-crypto-6.1.4.jar:$M2/spring-jcl/6.0.12/spring-jcl-6.0.12.jar \
 *        datagen/GenerateData.java > generated.sql
 *
 * Then replace the user, review, helpful_vote and library_entry inserts in data.sql with the output.
 */
public class GenerateData {

    static final Random RANDOM = new Random(4370);
    static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();

    // Test accounts listed in README.txt. Every other demo account uses OTHER_PASSWORD.
    static final String[][] TEST_ACCOUNTS = {
            { "maya_plays", "levelup2026", "Maya R.", "Mostly RPGs and big open worlds. I finish everything I start.", "2025-02-14" },
            { "jordan_k", "controller88", "Jordan K.", "Weekend gamer. Couch co-op is the best co-op.", "2025-03-02" },
            { "sam_speedruns", "speedrun2026", "Sam T.", "Speedrunner in training. Platformers and action games.", "2025-04-19" },
    };
    static final String OTHER_PASSWORD = "gettit2026";
    static final int USER_COUNT = 100;
    static final int HELPFUL_VOTES = 1600;

    record Game(int id, String shortName, double critic, double popularity,
            String[] good, String[] mixed, String[] bad) {
    }

    record User(int id, String username, String password, String displayName, String bio, LocalDate joined,
            double bias) {
    }

    record Review(int id, User user, Game game, int rating, String title, String body, LocalDate createdAt,
            boolean edited, int sentences) {
    }

    record LibraryEntry(int userId, int gameId, String status, LocalDate addedOn) {
    }

    // ---------- The 10 games in data.sql (same ids), with sentences reviewers write about them ----------

    static final Game[] GAMES = {
            new Game(1, "Outlanders", 3.5, 0.7,
                    new String[] { "The hunts feel like real Monster Hunter, even on a phone.",
                            "Fighting huge monsters on my commute never gets old.",
                            "Building up the camp gives every hunt a purpose." },
                    new String[] { "The hunting is great, but the gacha keeps getting in the way.",
                            "Fun in short bursts, but the timers slow everything down." },
                    new String[] { "Too much of it is built around spending money on pulls.",
                            "Touch controls make the bigger fights feel clumsy." }),
            new Game(2, "Resonance", 4.0, 0.8,
                    new String[] { "The HD-2D art is gorgeous. Every town looks like a diorama.",
                            "The turn-based battles have real depth once you learn your party's abilities.",
                            "Rain, Lasswell and Fina make a great party." },
                    new String[] { "The battles are great, but the story takes a while to get going.",
                            "Beautiful to look at, though the plot is pretty predictable." },
                    new String[] { "The story felt flat to me, even with the nice visuals.",
                            "Too much grinding between story chapters." }),
            new Game(3, "Sports Resort", 3.5, 0.8,
                    new String[] { "Perfect for game nights. It gets competitive fast.",
                            "Easy to pick up for friends who don't usually play games.",
                            "Some of the sports are surprisingly deep." },
                    new String[] { "Great with friends, but there isn't much to do alone.",
                            "A few of the sports are a lot better than the rest." },
                    new String[] { "It gets old quickly if you play alone.",
                            "The motion controls were unreliable for me." }),
            new Game(4, "Ocarina of Time", 4.5, 1.3,
                    new String[] { "It's the adventure I remember, just better looking.",
                            "The dungeons still hold up, even the Water Temple.",
                            "Traveling between young and adult Link is still magical." },
                    new String[] { "A faithful remake, maybe too faithful in places.",
                            "Beautiful, but some of the puzzles feel dated now." },
                    new String[] { "Too close to the original to be worth buying again.",
                            "Some of the old design choices haven't aged well." }),
            new Game(5, "Phantom Blade 0", 4.5, 1.0,
                    new String[] { "The boss fights are some of the best I've played.",
                            "Combat is fast and stylish, and it feels amazing once it clicks.",
                            "The world is dark, strange and full of style." },
                    new String[] { "Amazing combat, but the story is hard to follow.",
                            "A few boss fights are brutal difficulty spikes." },
                    new String[] { "Way too punishing for me.",
                            "The story didn't hold my interest between fights." }),
            new Game(6, "Garfield", 2.5, 0.5,
                    new String[] { "A charming, easy platformer that my kids loved.",
                            "Short, silly and a nice break from bigger games." },
                    new String[] { "Fine for younger players, but there's not much challenge.",
                            "Some funny moments, but the levels start to repeat." },
                    new String[] { "The platforming feels stiff and the levels are bland.",
                            "You can finish it in an afternoon and won't want to replay it.",
                            "It feels like a cheap tie-in." }),
            new Game(7, "Halloween", 2.5, 0.6,
                    new String[] { "Playing as Michael Myers is a lot of fun.",
                            "With three friends it makes for a tense, fun night." },
                    new String[] { "Fun with friends, but the AI teammates are a pain.",
                            "Great atmosphere, but the matches start to feel the same." },
                    new String[] { "More trick than treat. The matches get repetitive fast.",
                            "The AI teammates are useless if you can't find a full group.",
                            "It doesn't capture what makes the movie scary." }),
            new Game(8, "GTA VI", 5.0, 1.6,
                    new String[] { "The city feels alive in a way no other open world does.",
                            "The two leads have great chemistry and the story kept me hooked.",
                            "Every street has something going on." },
                    new String[] { "Incredible world, but the missions can be pretty linear.",
                            "Amazing city, but the opening hours are slow." },
                    new String[] { "Too much driving between missions for me.",
                            "The story didn't land for me, even if the city is impressive." }),
            new Game(9, "NHL 27", 3.0, 0.8,
                    new String[] { "The skating and puck physics feel better than last year.",
                            "Franchise mode is deep enough to keep me busy all season." },
                    new String[] { "It's basically last year's game with small improvements.",
                            "It plays well, but there's very little new." },
                    new String[] { "Hard to justify buying it again this year.",
                            "Too many menus pushing card packs." }),
            new Game(10, "Splatoon Raiders", 4.5, 1.0,
                    new String[] { "The customization is deep and the battles stay challenging.",
                            "Shiver, Frye and Big Man carry the story with tons of charm.",
                            "Clearing a tough wave of Salmonids with a good build feels great." },
                    new String[] { "Great combat, but the loot grind gets long.",
                            "Fun, but some of the later fights feel a bit unfair." },
                    new String[] { "The difficulty spikes were too much for me.",
                            "Not what I wanted from a Splatoon game." }),
    };

    // ---------- Text that fits any game, by how much the reviewer liked it ----------

    static final String[][] TITLES = {
            /* 1 */ { "A real letdown", "Skip this one", "Not worth the money", "Frustrating from the start",
                    "Couldn't get into it" },
            /* 2 */ { "Not for me", "Disappointing", "Wanted to like it more", "Lots of missed potential",
                    "Hard to recommend", "Gave up halfway" },
            /* 3 */ { "Good, not great", "Mixed feelings", "Fine for a weekend", "Some good ideas",
                    "Decent but forgettable", "Worth it on sale", "It's okay" },
            /* 4 */ { "Really solid", "Great, with a few rough edges", "Had a great time", "Easy recommendation",
                    "Better than I expected", "Very good, not perfect", "Fun from start to finish" },
            /* 5 */ { "An instant favorite", "Worth every minute", "Couldn't put it down", "Exactly what I wanted",
                    "Best thing I've played this year", "Absolutely loved it", "A must-play", "Lived up to the hype" },
    };
    static final String[][] TITLE_TEMPLATES = {
            { "%s let me down", "Skipping %s" },
            { "%s let me down", "Not sold on %s" },
            { "%s is just okay", "Mixed on %s" },
            { "%s is worth it", "Enjoying %s" },
            { "%s delivers", "Loving %s" },
    };
    static final String[] GOOD = { "I played it every evening for two weeks straight.", "It runs smoothly and looks great.",
            "The pacing is just right and it never overstays its welcome.", "I'd happily pay full price again.",
            "My friends and I have been talking about it for days.", "It respects your time.",
            "Easily one of my favorites this year.", "Already planning a second playthrough." };
    static final String[] MIXED = { "There's a good game in here, but it needs polish.",
            "I had fun, but I probably won't go back to it.", "It does a few things really well and a few things badly.",
            "Wait for a sale.", "The first few hours are the best part.", "A couple of patches would help a lot." };
    static final String[] BAD = { "I wanted to like it, but it just isn't fun.", "It feels unfinished.",
            "I stopped after a few hours.", "Not worth full price.", "There are better games in this genre.",
            "The controls never felt right to me." };

    // ---------- Building blocks for usernames and profiles ----------

    static final String[] FIRST_NAMES = { "alex", "taylor", "riley", "casey", "morgan", "jamie", "chris", "dana",
            "eli", "finn", "gabe", "hana", "ivan", "jade", "kai", "leo", "mia", "nina", "omar", "priya", "quinn",
            "rosa", "theo", "uma", "wes", "yara", "zoe", "ben", "cleo", "dev", "emma", "felix", "gia", "hugo",
            "isla", "jules", "kira", "luca", "marco", "noah", "olive", "pete", "ruby", "sara", "tom", "vera",
            "will", "zack", "ana", "drew" };
    static final String[] HANDLE_WORDS = { "plays", "games", "gg", "quest", "pixel", "byte", "ninja", "knight",
            "rogue", "mage", "raider", "ranger", "loot", "combo", "crit", "arcade", "retro", "boss", "respawn",
            "hunter", "healer", "tank", "nova", "comet", "fox", "wolf", "owl", "panda", "tiger", "joystick" };
    static final String[] BIOS = { "Mostly RPGs, with the occasional sports game.", "Weekend gamer. Big fan of co-op.",
            "Collecting every Zelda game I can find.", "Night shift worker, so I game at weird hours.",
            "I play almost everything on Switch.", "PC player for as long as I can remember.",
            "Hockey fan on and off the ice.", "Always looking for a good story.",
            "Boss fights are my favorite part of any game.", "Trying to finish my backlog before buying more games.",
            "Parent of two, gaming after bedtime.", "Completionist. If there's a 100%, I'm going for it.",
            "Platformers and puzzle games, mostly.", "Retired from ranked, now I just play for fun.",
            "Open world addict.", "Horror games with friends, never alone.", "Mobile gamer on the bus every morning.",
            "I rate games by how many hours I lose to them.", "Here for honest reviews.",
            "Sports games and racing games on the weekend.", "", "", "", "" };

    public static void main(String[] args) {
        List<User> users = makeUsers();
        List<Review> reviews = makeReviews(users);
        Set<String> votes = makeVotes(reviews, users);
        List<LibraryEntry> library = makeLibrary(users, reviews);

        System.out.println("-- Everything below was generated by datagen/GenerateData.java (see datasource.txt).");
        System.out.println();
        printUsers(users);
        printReviews(reviews);
        printVotes(votes);
        printLibrary(library);
        printSummary(users, reviews, votes, library);
    }

    // ---------- Users ----------

    static List<User> makeUsers() {
        List<User> users = new ArrayList<>();
        Set<String> taken = new HashSet<>();
        for (String[] t : TEST_ACCOUNTS) {
            taken.add(t[0]);
            users.add(new User(users.size() + 1, t[0], t[1], t[2], t[3], LocalDate.parse(t[4]), 0.1));
        }
        while (users.size() < USER_COUNT) {
            String first = pick(FIRST_NAMES);
            String word = pick(HANDLE_WORDS);
            String username = switch (RANDOM.nextInt(4)) {
                case 0 -> first + "_" + word;
                case 1 -> word + "_" + first;
                case 2 -> first + (10 + RANDOM.nextInt(90));
                default -> word + "_" + pick(HANDLE_WORDS) + RANDOM.nextInt(10);
            };
            if (username.length() > 20 || !taken.add(username)) {
                continue;
            }
            String displayName = capitalize(first) + " " + (char) ('A' + RANDOM.nextInt(26)) + ".";
            LocalDate joined = randomDate(LocalDate.of(2025, 1, 10), LocalDate.of(2026, 10, 31));
            double bias = RANDOM.nextGaussian() * 0.35; // some reviewers are harsher than others
            users.add(new User(users.size() + 1, username, OTHER_PASSWORD, displayName, pick(BIOS), joined, bias));
        }
        return users;
    }

    // ---------- Reviews: each user reviews a few games; ratings follow the game's critic score ----------

    static List<Review> makeReviews(List<User> users) {
        List<Review> reviews = new ArrayList<>();
        Set<String> seenText = new HashSet<>();
        for (User user : users) {
            int count = user.id() <= TEST_ACCOUNTS.length ? 5 : reviewsPerUser();
            for (Game game : pickGames(count)) {
                int rating = (int) Math.round(game.critic() + user.bias() + RANDOM.nextGaussian() * 0.7);
                rating = Math.max(1, Math.min(5, rating));
                String title;
                String body;
                int sentences;
                do {
                    title = reviewTitle(game, rating);
                    List<String> parts = reviewSentences(game, rating);
                    body = String.join(" ", parts);
                    sentences = parts.size();
                } while (!seenText.add(game.id() + title + body));
                LocalDate start = user.joined().isAfter(LocalDate.of(2025, 3, 1)) ? user.joined()
                        : LocalDate.of(2025, 3, 1);
                LocalDate createdAt = randomDate(start, TODAY);
                boolean edited = RANDOM.nextDouble() < 0.12;
                reviews.add(new Review(reviews.size() + 1, user, game, rating, title, body, createdAt, edited,
                        sentences));
            }
        }
        return reviews;
    }

    static int reviewsPerUser() {
        double r = RANDOM.nextDouble();
        double[] cumulative = { 0.15, 0.37, 0.60, 0.77, 0.88, 0.95, 1.0 };
        for (int i = 0; i < cumulative.length; i++) {
            if (r < cumulative[i]) {
                return i + 1;
            }
        }
        return 3;
    }

    /** Picks distinct games, favoring the more popular ones. */
    static List<Game> pickGames(int count) {
        List<Game> left = new ArrayList<>(List.of(GAMES));
        List<Game> chosen = new ArrayList<>();
        while (chosen.size() < count && !left.isEmpty()) {
            double total = left.stream().mapToDouble(Game::popularity).sum();
            double r = RANDOM.nextDouble() * total;
            for (Game g : left) {
                r -= g.popularity();
                if (r <= 0) {
                    chosen.add(g);
                    left.remove(g);
                    break;
                }
            }
        }
        return chosen;
    }

    static String reviewTitle(Game game, int rating) {
        if (RANDOM.nextDouble() < 0.25) {
            return String.format(pick(TITLE_TEMPLATES[rating - 1]), game.shortName());
        }
        return pick(TITLES[rating - 1]);
    }

    static List<String> reviewSentences(Game game, int rating) {
        String[] specific = rating >= 4 ? game.good() : rating == 3 ? game.mixed() : game.bad();
        String[] general = rating >= 4 ? GOOD : rating == 3 ? MIXED : BAD;
        Set<String> parts = new LinkedHashSet<>();
        parts.add(pick(specific));
        if (RANDOM.nextDouble() < 0.5) {
            parts.add(pick(specific));
        }
        if (rating == 4 && RANDOM.nextDouble() < 0.4) {
            parts.add("A few rough edges, but nothing that ruins it.");
        }
        if (rating == 2 && RANDOM.nextDouble() < 0.4) {
            parts.add("It has a couple of good moments, but not enough.");
        }
        int general_count = RANDOM.nextInt(3);
        for (int i = 0; i < general_count; i++) {
            parts.add(pick(general));
        }
        return new ArrayList<>(parts);
    }

    // ---------- Helpful votes: longer and more extreme reviews get more votes; never your own review ----------

    static Set<String> makeVotes(List<Review> reviews, List<User> users) {
        double[] weights = new double[reviews.size()];
        double total = 0;
        for (int i = 0; i < reviews.size(); i++) {
            Review r = reviews.get(i);
            weights[i] = 1 + 0.6 * r.sentences() + (r.rating() == 1 || r.rating() == 5 ? 0.8 : 0)
                    + 0.5 * r.game().popularity();
            total += weights[i];
        }
        Set<String> votes = new LinkedHashSet<>();
        while (votes.size() < HELPFUL_VOTES) {
            double x = RANDOM.nextDouble() * total;
            int i = 0;
            while (x > weights[i] && i < weights.length - 1) {
                x -= weights[i];
                i++;
            }
            Review review = reviews.get(i);
            User voter = users.get(RANDOM.nextInt(users.size()));
            if (voter.id() != review.user().id()) {
                votes.add(review.id() + "," + voter.id());
            }
        }
        return votes;
    }

    // ---------- Library: reviewed games plus a few on the wishlist ----------

    static List<LibraryEntry> makeLibrary(List<User> users, List<Review> reviews) {
        List<LibraryEntry> entries = new ArrayList<>();
        for (User user : users) {
            boolean test = user.id() <= TEST_ACCOUNTS.length;
            Set<Integer> inLibrary = new HashSet<>();
            for (Review r : reviews) {
                if (r.user().id() != user.id() || (!test && RANDOM.nextDouble() > 0.85)) {
                    continue;
                }
                String status = statusFor(r.rating());
                LocalDate added = r.createdAt().minusDays(RANDOM.nextInt(60));
                if (added.isBefore(user.joined())) {
                    added = user.joined();
                }
                entries.add(new LibraryEntry(user.id(), r.game().id(), status, added));
                inLibrary.add(r.game().id());
            }
            int extra = test ? 2 : RANDOM.nextInt(4);
            for (Game g : pickGames(10)) {
                if (extra == 0) {
                    break;
                }
                if (inLibrary.add(g.id())) {
                    String status = test && extra == 2 ? "Wishlist" : RANDOM.nextDouble() < 0.65 ? "Wishlist" : "Playing";
                    entries.add(new LibraryEntry(user.id(), g.id(), status, randomDate(user.joined(), TODAY)));
                    extra--;
                }
            }
        }
        return entries;
    }

    static String statusFor(int rating) {
        double r = RANDOM.nextDouble();
        if (rating >= 4) {
            return r < 0.55 ? "Completed" : "Playing";
        }
        if (rating == 3) {
            return r < 0.35 ? "Completed" : r < 0.70 ? "Playing" : "Dropped";
        }
        return r < 0.65 ? "Dropped" : "Completed";
    }

    // ---------- SQL output ----------

    static void printUsers(List<User> users) {
        System.out.println("-- 100 users. Passwords are stored as BCrypt hashes (cost 10), like accounts made in the app.");
        System.out.println("-- Test accounts: maya_plays / levelup2026, jordan_k / controller88, sam_speedruns / speedrun2026.");
        System.out.println("-- Every other demo account uses the password " + OTHER_PASSWORD + ".");
        System.out.println("insert into user (user_id, username, password_hash, display_name, bio, joined_on) values");
        List<String> rows = new ArrayList<>();
        for (User u : users) {
            rows.add(String.format("    (%d, %s, %s, %s, %s, '%s')", u.id(), sql(u.username()),
                    sql(BCRYPT.encode(u.password())), sql(u.displayName()), sql(u.bio()), u.joined()));
        }
        System.out.println(String.join(",\n", rows) + ";\n");
    }

    static void printReviews(List<Review> reviews) {
        System.out.println("-- Reviews: each user reviews 1 to 7 games. Ratings follow each game's critic score,");
        System.out.println("-- moved up or down by how harsh the reviewer is.");
        System.out.println("insert into review (review_id, user_id, game_id, rating, title, body, created_at, edited) values");
        List<String> rows = new ArrayList<>();
        for (Review r : reviews) {
            rows.add(String.format("    (%d, %d, %d, %d, %s, %s, '%s', %s)", r.id(), r.user().id(), r.game().id(),
                    r.rating(), sql(r.title()), sql(r.body()), r.createdAt(), r.edited() ? "true" : "false"));
        }
        System.out.println(String.join(",\n", rows) + ";\n");
    }

    static void printVotes(Set<String> votes) {
        System.out.println("-- Helpful votes: longer and more extreme reviews get more votes. Nobody votes for their own review.");
        System.out.println("insert into helpful_vote (review_id, user_id) values");
        List<String> rows = new ArrayList<>();
        List<String> line = new ArrayList<>();
        for (String v : votes) {
            line.add("(" + v.replace(",", ", ") + ")");
            if (line.size() == 10) {
                rows.add("    " + String.join(", ", line));
                line.clear();
            }
        }
        if (!line.isEmpty()) {
            rows.add("    " + String.join(", ", line));
        }
        System.out.println(String.join(",\n", rows) + ";\n");
    }

    static void printLibrary(List<LibraryEntry> library) {
        System.out.println("-- Library: most reviewed games (status based on the rating), plus a few games on the wishlist.");
        System.out.println("insert into library_entry (user_id, game_id, status, added_on) values");
        List<String> rows = new ArrayList<>();
        for (LibraryEntry e : library) {
            rows.add(String.format("    (%d, %d, '%s', '%s')", e.userId(), e.gameId(), e.status(), e.addedOn()));
        }
        System.out.println(String.join(",\n", rows) + ";");
    }

    static void printSummary(List<User> users, List<Review> reviews, Set<String> votes, List<LibraryEntry> library) {
        System.err.printf("users %d, reviews %d, helpful votes %d, library entries %d%n", users.size(), reviews.size(),
                votes.size(), library.size());
        for (Game g : GAMES) {
            double avg = reviews.stream().filter(r -> r.game() == g).mapToInt(Review::rating).average().orElse(0);
            long n = reviews.stream().filter(r -> r.game() == g).count();
            System.err.printf(Locale.US, "  game %2d %-18s critic %.1f  users %.2f (%d reviews)%n", g.id(), g.shortName(),
                    g.critic(), avg, n);
        }
    }

    // ---------- Helpers ----------

    static String pick(String[] options) {
        return options[RANDOM.nextInt(options.length)];
    }

    static LocalDate randomDate(LocalDate from, LocalDate to) {
        long days = ChronoUnit.DAYS.between(from, to);
        return from.plusDays(days <= 0 ? 0 : RANDOM.nextInt((int) days + 1));
    }

    static String capitalize(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String sql(String s) {
        return "'" + s.replace("'", "''") + "'";
    }
}
