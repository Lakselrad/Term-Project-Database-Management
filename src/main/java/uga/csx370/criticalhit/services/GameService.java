package uga.csx370.criticalhit.services;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import uga.csx370.criticalhit.models.Game;
import uga.csx370.criticalhit.models.RatingBar;
import uga.csx370.criticalhit.models.Review;
import uga.csx370.criticalhit.utility.Format;

/**
 * Game catalog and review functions, backed by MySQL through JDBC.
 *
 * Every query is a PreparedStatement. User input only ever goes in through
 * "?" parameters; the only SQL built at runtime is fixed text picked in Java
 * (which filters are on, which ORDER BY to use). All queries are also listed
 * in queries.sql.
 *
 * Users are identified by username (that is what the session and controllers
 * use), so queries look up user_id with a join or subquery on `user`.
 */
@Service
public class GameService {

    // ---------- Shared SQL pieces ----------

    /**
     * Columns needed to build a Game. Review statistics come from the derived
     * table "rs" (see GAME_FROM). A game can have several genres and platforms,
     * so each list is joined into one string.
     * g.rating is the critic score from the dataset; avg_rating is from user reviews.
     */
    private static final String GAME_SELECT = """
            SELECT g.game_id, g.title,
                   COALESCE(g.summary, '') AS summary,
                   COALESCE(g.storyline, '') AS storyline,
                   g.rating AS critic_rating,
                   g.hours_main, g.hours_extra, g.hours_completionist,
                   COALESCE((SELECT GROUP_CONCAT(ge.name ORDER BY ge.name SEPARATOR ', ')
                               FROM game_genre gg
                               JOIN genre ge ON ge.genre_id = gg.genre_id
                              WHERE gg.game_id = g.game_id), '') AS genres,
                   COALESCE((SELECT GROUP_CONCAT(pl.name ORDER BY pl.name SEPARATOR ', ')
                               FROM game_platform gp
                               JOIN platform pl ON pl.platform_id = gp.platform_id
                              WHERE gp.game_id = g.game_id), '') AS platforms,
                   COALESCE(rs.rating_avg, 0) AS avg_rating,
                   COALESCE(rs.rating_count, 0) AS review_count
            """;

    /** Games with their per-game review statistics. */
    private static final String GAME_FROM = """
              FROM game g
              LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
                           FROM review
                          GROUP BY game_id) rs ON rs.game_id = g.game_id
            """;

    /**
     * Columns needed to build a Review for one viewer. The first "?" is always
     * the viewer's username (for the "marked helpful" flag).
     */
    private static final String REVIEW_COLUMNS = """
            SELECT r.review_id, r.game_id, g.title AS game_title, u.username,
                   r.rating, r.title, r.body, r.created_at, r.edited,
                   (SELECT COUNT(*)
                      FROM helpful_vote hv
                     WHERE hv.review_id = r.review_id) AS helpful_count,
                   EXISTS (SELECT 1
                             FROM helpful_vote hv
                             JOIN `user` voter ON voter.user_id = hv.user_id
                            WHERE hv.review_id = r.review_id
                              AND voter.username = ?) AS marked_helpful
            """;

    private static final String REVIEW_SELECT = REVIEW_COLUMNS + """
              FROM review r
              JOIN game g ON g.game_id = r.game_id
              JOIN `user` u ON u.user_id = r.user_id
            """;

    private static final String REVIEWS_NEWEST_FIRST = " ORDER BY r.created_at DESC, r.review_id DESC";

    private final DataSource dataSource;

    @Autowired
    public GameService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // ---------- Games ----------

    public List<Game> getAllGames() {
        return queryList(GAME_SELECT + GAME_FROM + gameOrderBy("title"), GameService::mapGame);
    }

    public Optional<Game> findGame(int gameId) {
        return queryOne(GAME_SELECT + GAME_FROM + " WHERE g.game_id = ?", GameService::mapGame, gameId);
    }

    /**
     * Search by title text and optional genre and platform filters.
     * sort: "title" (default), "rating", "reviews", "critic".
     * Returns every match; the browse page uses the paged version below.
     */
    public List<Game> searchGames(String query, String genre, String platform, String sort) {
        Where where = browseFilters(query, genre, platform);
        return queryList(GAME_SELECT + GAME_FROM + where.sql() + gameOrderBy(sort),
                GameService::mapGame, where.params());
    }

    /** One page of search results. page starts at 1. */
    public List<Game> searchGames(String query, String genre, String platform, String sort,
            int page, int pageSize) {
        Where where = browseFilters(query, genre, platform);
        int offset = (Math.max(page, 1) - 1) * pageSize;
        return queryList(GAME_SELECT + GAME_FROM + where.sql() + gameOrderBy(sort) + " LIMIT ? OFFSET ?",
                GameService::mapGame, where.params(pageSize, offset));
    }

    /** Number of games matching the search, for pagination. */
    public int countGames(String query, String genre, String platform) {
        Where where = browseFilters(query, genre, platform);
        return queryOne("SELECT COUNT(*) AS game_count FROM game g" + where.sql(),
                rs -> rs.getInt("game_count"), where.params()).orElse(0);
    }

    /** Genres that have at least one game, A-Z. */
    public List<String> getGenres() {
        String sql = """
                SELECT ge.name
                  FROM genre ge
                 WHERE EXISTS (SELECT 1 FROM game_genre gg WHERE gg.genre_id = ge.genre_id)
                 ORDER BY ge.name
                """;
        return queryList(sql, rs -> rs.getString("name"));
    }

    /** Platforms that have at least one game, A-Z. */
    public List<String> getPlatforms() {
        String sql = """
                SELECT pl.name
                  FROM platform pl
                 WHERE EXISTS (SELECT 1 FROM game_platform gp WHERE gp.platform_id = pl.platform_id)
                 ORDER BY pl.name
                """;
        return queryList(sql, rs -> rs.getString("name"));
    }

    /** Highest average rating first. Games need at least minReviews reviews to be ranked. */
    public List<Game> getTopRated(String genre, int minReviews, int limit) {
        Where where = browseFilters(null, genre, null)
                .and("COALESCE(rs.rating_count, 0) >= ?", minReviews);
        return queryList(GAME_SELECT + GAME_FROM + where.sql() + gameOrderBy("rating") + " LIMIT ?",
                GameService::mapGame, where.params(limit));
    }

    public List<Game> getMostReviewed(int limit) {
        return queryList(GAME_SELECT + GAME_FROM + gameOrderBy("reviews") + " LIMIT ?",
                GameService::mapGame, limit);
    }

    // ---------- Reviews ----------

    /** sort: "helpful" (default), "newest", "highest", "lowest". */
    public List<Review> getReviewsForGame(int gameId, String viewer, String sort) {
        String orderBy = switch (sort == null ? "" : sort) {
            case "newest" -> REVIEWS_NEWEST_FIRST;
            case "highest" -> " ORDER BY r.rating DESC, r.created_at DESC, r.review_id DESC";
            case "lowest" -> " ORDER BY r.rating ASC, r.created_at DESC, r.review_id DESC";
            default -> " ORDER BY helpful_count DESC, r.created_at DESC, r.review_id DESC";
        };
        return queryList(REVIEW_SELECT + " WHERE r.game_id = ?" + orderBy,
                rs -> mapReview(rs, viewer), viewer, gameId);
    }

    public List<Review> getReviewsByUser(String username, String viewer) {
        return queryList(REVIEW_SELECT + " WHERE u.username = ?" + REVIEWS_NEWEST_FIRST,
                rs -> mapReview(rs, viewer), viewer, username);
    }

    /**
     * Newest reviews for the home page. The derived table picks the newest
     * review ids first, so MySQL reads only the first few entries of the
     * review_created index instead of sorting every review (see perf.txt).
     */
    public List<Review> getRecentReviews(int limit, String viewer) {
        String sql = REVIEW_COLUMNS + """
                  FROM (SELECT review_id
                          FROM review
                         ORDER BY created_at DESC, review_id DESC
                         LIMIT ?) newest
                  JOIN review r ON r.review_id = newest.review_id
                  JOIN game g ON g.game_id = r.game_id
                  JOIN `user` u ON u.user_id = r.user_id
                """ + REVIEWS_NEWEST_FIRST;
        return queryList(sql, rs -> mapReview(rs, viewer), viewer, limit);
    }

    public Optional<Review> findUserReview(int gameId, String username) {
        return queryOne(REVIEW_SELECT + " WHERE r.game_id = ? AND u.username = ?",
                rs -> mapReview(rs, username), username, gameId, username);
    }

    /** Count and share of reviews per star value, from 5 stars down to 1 (zero rows included). */
    public List<RatingBar> getRatingDistribution(int gameId) {
        String sql = """
                SELECT s.stars,
                       COUNT(r.review_id) AS review_count,
                       COALESCE(ROUND(100.0 * COUNT(r.review_id)
                                      / NULLIF(SUM(COUNT(r.review_id)) OVER (), 0)), 0) AS percentage
                  FROM (SELECT 5 AS stars UNION ALL SELECT 4 UNION ALL SELECT 3
                        UNION ALL SELECT 2 UNION ALL SELECT 1) s
                  LEFT JOIN review r ON r.rating = s.stars AND r.game_id = ?
                 GROUP BY s.stars
                 ORDER BY s.stars DESC
                """;
        return queryList(sql, rs -> new RatingBar(rs.getInt("stars"), rs.getInt("review_count"),
                rs.getInt("percentage")), gameId);
    }

    /**
     * Creates the user's review for a game, or updates it if they already wrote one
     * (review is unique on user_id + game_id). Returns true if an existing review was updated.
     */
    public boolean saveReview(int gameId, String username, int rating, String title, String body) {
        String updateSql = """
                UPDATE review
                   SET rating = ?, title = ?, body = ?, edited = TRUE
                 WHERE game_id = ?
                   AND user_id = (SELECT user_id FROM `user` WHERE username = ?)
                """;
        if (update(updateSql, rating, title, body, gameId, username) > 0) {
            return true;
        }

        String insertSql = """
                INSERT INTO review (user_id, game_id, rating, title, body, created_at, edited)
                SELECT u.user_id, ?, ?, ?, ?, CURRENT_DATE, FALSE
                  FROM `user` u
                 WHERE u.username = ?
                """;
        try {
            if (update(insertSql, gameId, rating, title, body, username) == 0) {
                throw new IllegalArgumentException("Unknown user " + username);
            }
            return false;
        } catch (DuplicateRowException e) {
            // The same review was inserted a moment ago (e.g. a double click), so update it instead.
            update(updateSql, rating, title, body, gameId, username);
            return true;
        }
    }

    /**
     * Deletes a review if it belongs to the user. Its helpful votes are removed by the
     * ON DELETE CASCADE on helpful_vote. Returns true if the review was deleted.
     */
    public boolean deleteReview(int reviewId, String username) {
        String sql = """
                DELETE FROM review
                 WHERE review_id = ?
                   AND user_id = (SELECT user_id FROM `user` WHERE username = ?)
                """;
        return update(sql, reviewId, username) > 0;
    }

    /** Adds the user's helpful vote, or removes it if they already voted. Own reviews are ignored. */
    public void toggleHelpful(int reviewId, String username) {
        String removeVoteSql = """
                DELETE FROM helpful_vote
                 WHERE review_id = ?
                   AND user_id = (SELECT user_id FROM `user` WHERE username = ?)
                """;
        if (update(removeVoteSql, reviewId, username) > 0) {
            return;
        }

        // Inserts nothing if the review does not exist or the voter wrote it.
        String addVoteSql = """
                INSERT INTO helpful_vote (review_id, user_id)
                SELECT r.review_id, u.user_id
                  FROM review r
                  JOIN `user` u ON u.user_id <> r.user_id
                 WHERE r.review_id = ? AND u.username = ?
                """;
        try {
            update(addVoteSql, reviewId, username);
        } catch (DuplicateRowException e) {
            // Already voted (double click). Nothing to do.
        }
    }

    // ---------- Building SQL ----------

    /** WHERE conditions for the browse/search filters. Blank filters are skipped. */
    private static Where browseFilters(String query, String genre, String platform) {
        Where where = new Where();
        if (!Format.isBlank(query)) {
            // Relies on MySQL's default case-insensitive collation, so "zelda" matches "Zelda".
            String pattern = "%" + escapeLike(query.trim()) + "%";
            where.and("g.title LIKE ?", pattern);
        }
        if (!Format.isBlank(genre)) {
            // A game can have several genres, so match any of them.
            where.and("""
                    EXISTS (SELECT 1
                              FROM game_genre gg
                              JOIN genre ge ON ge.genre_id = gg.genre_id
                             WHERE gg.game_id = g.game_id AND ge.name = ?)""", genre);
        }
        if (!Format.isBlank(platform)) {
            where.and("""
                    EXISTS (SELECT 1
                              FROM game_platform gp
                              JOIN platform pl ON pl.platform_id = gp.platform_id
                             WHERE gp.game_id = g.game_id AND pl.name = ?)""", platform);
        }
        return where;
    }

    /** ORDER BY for game lists. Only these fixed strings are ever added to the SQL. */
    private static String gameOrderBy(String sort) {
        return switch (sort == null ? "" : sort) {
            case "rating" -> " ORDER BY avg_rating DESC, review_count DESC, g.title, g.game_id";
            case "reviews" -> " ORDER BY review_count DESC, g.title, g.game_id";
            // Games without a critic score go last.
            case "critic" -> " ORDER BY g.rating IS NULL, g.rating DESC, g.title, g.game_id";
            default -> " ORDER BY g.title, g.game_id";
        };
    }

    /** Makes % and _ in the search text match literally (backslash is MySQL's LIKE escape). */
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** A list of AND-ed conditions and the values for their "?" placeholders, in order. */
    private static final class Where {
        private final List<String> conditions = new ArrayList<>();
        private final List<Object> params = new ArrayList<>();

        Where and(String condition, Object... values) {
            conditions.add(condition);
            params.addAll(Arrays.asList(values));
            return this;
        }

        String sql() {
            return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
        }

        /** The condition values followed by any extra values (e.g. LIMIT/OFFSET). */
        Object[] params(Object... extra) {
            List<Object> all = new ArrayList<>(params);
            all.addAll(Arrays.asList(extra));
            return all.toArray();
        }
    }

    // ---------- Mapping rows to models ----------

    private static Game mapGame(ResultSet rs) throws SQLException {
        return new Game(rs.getInt("game_id"), rs.getString("title"), rs.getString("genres"),
                rs.getString("platforms"), rs.getString("summary"), rs.getString("storyline"),
                nullableDouble(rs, "critic_rating"), nullableDouble(rs, "hours_main"),
                nullableDouble(rs, "hours_extra"), nullableDouble(rs, "hours_completionist"),
                rs.getDouble("avg_rating"), rs.getInt("review_count"));
    }

    /** getDouble returns 0 for NULL; this keeps "no value" as null. */
    private static Double nullableDouble(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }

    private static Review mapReview(ResultSet rs, String viewer) throws SQLException {
        String author = rs.getString("username");
        Date created = rs.getDate("created_at");
        LocalDate createdAt = created == null ? null : created.toLocalDate();
        return new Review(rs.getInt("review_id"), rs.getInt("game_id"), rs.getString("game_title"),
                author, rs.getInt("rating"), rs.getString("title"), rs.getString("body"),
                createdAt, rs.getBoolean("edited"), rs.getInt("helpful_count"),
                author.equals(viewer), rs.getBoolean("marked_helpful"));
    }

    // ---------- JDBC helpers ----------

    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    /** Thrown when an INSERT hits a primary key / unique constraint. */
    private static final class DuplicateRowException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        DuplicateRowException(SQLException cause) {
            super(cause);
        }
    }

    /** Runs a SELECT and maps every row. */
    private <T> List<T> queryList(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            setParams(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(mapper.map(rs));
                }
                return rows;
            }
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    /** Runs a SELECT and maps the first row, if there is one. */
    private <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        return queryList(sql, mapper, params).stream().findFirst();
    }

    /** Runs an INSERT / UPDATE / DELETE. Returns the number of rows changed. */
    private int update(String sql, Object... params) {
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            setParams(pstmt, params);
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            // MySQL error 1062 = duplicate key (23505 is the standard SQLState for the same thing).
            // Other constraint errors, like a missing foreign key, are real errors.
            if (e.getErrorCode() == 1062 || "23505".equals(e.getSQLState())) {
                throw new DuplicateRowException(e);
            }
            throw databaseError(e);
        }
    }

    private static void setParams(PreparedStatement pstmt, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            pstmt.setObject(i + 1, params[i]);
        }
    }

    private static RuntimeException databaseError(SQLException e) {
        return new IllegalStateException("Database error: " + e.getMessage(), e);
    }
}
