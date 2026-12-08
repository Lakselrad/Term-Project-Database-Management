package uga.csx370.criticalhit.models;

import java.util.Arrays;
import java.util.List;

import uga.csx370.criticalhit.utility.Format;

/**
 * A video game in the catalog, together with its review statistics.
 * Matches the game table in ddl.sql plus its genres, platforms and reviews.
 */
public class Game {

    private final int gameId;
    private final String title;
    // Comma separated, e.g. "Action, Adventure, RPG". A game can have several genres.
    private final String genres;
    // Comma separated, e.g. "PC, PlayStation, Xbox".
    private final String platforms;
    private final String summary;
    private final String storyline;

    // From the dataset: critic score out of 5 and hours to beat. null when the dataset has no value.
    private final Double criticRating;
    private final Double hoursMain;
    private final Double hoursExtra;
    private final Double hoursCompletionist;

    // Calculated from reviews.
    private final double avgRating;
    private final int reviewCount;

    public Game(int gameId, String title, String genres, String platforms, String summary, String storyline,
            Double criticRating, Double hoursMain, Double hoursExtra, Double hoursCompletionist,
            double avgRating, int reviewCount) {
        this.gameId = gameId;
        this.title = title;
        this.genres = genres;
        this.platforms = platforms;
        this.summary = summary;
        this.storyline = storyline;
        this.criticRating = criticRating;
        this.hoursMain = hoursMain;
        this.hoursExtra = hoursExtra;
        this.hoursCompletionist = hoursCompletionist;
        this.avgRating = avgRating;
        this.reviewCount = reviewCount;
    }

    public int getGameId() {
        return gameId;
    }

    public String getTitle() {
        return title;
    }

    public String getGenres() {
        return genres;
    }

    public List<String> getGenreList() {
        return splitList(genres);
    }

    public String getPlatforms() {
        return platforms;
    }

    public List<String> getPlatformList() {
        return splitList(platforms);
    }

    public boolean hasPlatform(String platform) {
        return getPlatformList().stream().anyMatch(p -> p.equalsIgnoreCase(platform));
    }

    public String getSummary() {
        return summary;
    }

    public String getStoryline() {
        return storyline;
    }

    public Double getCriticRating() {
        return criticRating;
    }

    /** "4.5", or a dash when the dataset has no critic score. */
    public String getCriticRatingDisplay() {
        return criticRating == null ? "–" : String.format("%.1f", criticRating);
    }

    public Double getHoursMain() {
        return hoursMain;
    }

    public Double getHoursExtra() {
        return hoursExtra;
    }

    public Double getHoursCompletionist() {
        return hoursCompletionist;
    }

    public String getHoursMainDisplay() {
        return formatHours(hoursMain);
    }

    public String getHoursExtraDisplay() {
        return formatHours(hoursExtra);
    }

    public String getHoursCompletionistDisplay() {
        return formatHours(hoursCompletionist);
    }

    public double getAvgRating() {
        return avgRating;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public boolean isReviewed() {
        return reviewCount > 0;
    }

    /** "4.3", or a dash when the game has no reviews yet. */
    public String getAvgRatingDisplay() {
        return reviewCount == 0 ? "–" : String.format("%.1f", avgRating);
    }

    public String getStars() {
        return Format.stars(avgRating);
    }

    /** CSS class used to color the score badge. */
    public String getScoreClass() {
        if (reviewCount == 0) {
            return "score-none";
        }
        if (avgRating >= 4) {
            return "score-high";
        }
        if (avgRating >= 3) {
            return "score-mid";
        }
        return "score-low";
    }

    /** Inline style for the placeholder cover art. Replace with a real image URL later if you like. */
    public String getCoverStyle() {
        return Format.coverGradient(title);
    }

    public String getInitials() {
        return Format.initials(title);
    }

    /** "20.5 h", "15 h", or a dash when there is no value (0 hours means none, e.g. no main story). */
    private static String formatHours(Double hours) {
        if (hours == null || hours <= 0) {
            return "–";
        }
        return (hours % 1 == 0 ? String.valueOf(hours.intValue()) : String.valueOf(hours)) + " h";
    }

    private static List<String> splitList(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
