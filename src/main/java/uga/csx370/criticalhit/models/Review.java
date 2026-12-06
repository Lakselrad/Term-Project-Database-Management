package uga.csx370.criticalhit.models;

import java.time.LocalDate;

import uga.csx370.criticalhit.utility.Format;

/**
 * A review a user wrote for a game, as seen by one viewer.
 *
 * Built from one row of a review query in GameService. The helpful count and
 * the "marked helpful" flag are calculated in SQL for the viewer, and "own"
 * is set when the viewer wrote the review (shows the edit/delete buttons).
 */
public class Review {

    private final int reviewId;
    private final int gameId;
    private final String gameTitle;
    private final String username;
    private final int rating;
    private final String title;
    private final String body;
    private final LocalDate createdAt;
    private final boolean edited;
    private final int helpfulCount;
    private final boolean own;
    private final boolean markedHelpful;

    public Review(int reviewId, int gameId, String gameTitle, String username, int rating,
            String title, String body, LocalDate createdAt, boolean edited,
            int helpfulCount, boolean own, boolean markedHelpful) {
        this.reviewId = reviewId;
        this.gameId = gameId;
        this.gameTitle = gameTitle;
        this.username = username;
        this.rating = rating;
        this.title = title;
        this.body = body;
        this.createdAt = createdAt;
        this.edited = edited;
        this.helpfulCount = helpfulCount;
        this.own = own;
        this.markedHelpful = markedHelpful;
    }

    public int getReviewId() {
        return reviewId;
    }

    public int getGameId() {
        return gameId;
    }

    public String getGameTitle() {
        return gameTitle;
    }

    public String getUsername() {
        return username;
    }

    public int getRating() {
        return rating;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public LocalDate getCreatedAt() {
        return createdAt;
    }

    public String getCreatedAtDisplay() {
        return Format.date(createdAt);
    }

    public boolean isEdited() {
        return edited;
    }

    /** Number of rows in helpful_vote for this review. */
    public int getHelpfulCount() {
        return helpfulCount;
    }

    /** True when the viewer wrote this review. */
    public boolean isOwn() {
        return own;
    }

    /** True when the viewer has a row in helpful_vote for this review. */
    public boolean isMarkedHelpful() {
        return markedHelpful;
    }

    public String getStars() {
        return Format.stars(rating);
    }

    public String getUserInitial() {
        return username.substring(0, 1).toUpperCase();
    }

    public String getUserColor() {
        return Format.color(username);
    }
}
