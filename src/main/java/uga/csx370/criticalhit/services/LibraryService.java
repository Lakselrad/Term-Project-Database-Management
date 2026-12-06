package uga.csx370.criticalhit.services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import uga.csx370.criticalhit.models.LibraryEntry;
import uga.csx370.criticalhit.utility.Format;

/**
 * A user's personal game library (Playing / Completed / Wishlist / Dropped).
 */
@Service
public class LibraryService {

    private final DataSource dataSource;
    private final GameService gameService;

    @Autowired
    public LibraryService(DataSource dataSource, GameService gameService) {
        this.dataSource = dataSource;
        this.gameService = gameService;
    }

    /** All library entries for a user, optionally only one status. Newest first. */
    public List<LibraryEntry> getLibrary(String username, String status) {
        boolean byStatus = !Format.isBlank(status);
        String sql = "SELECT le.game_id, le.status, le.added_on FROM library_entry le "
                + "JOIN user u ON u.user_id = le.user_id WHERE u.username = ? "
                + (byStatus ? "AND le.status = ? " : "")
                + "ORDER BY le.added_on DESC, le.game_id";
        List<LibraryEntry> entries = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            if (byStatus) {
                pstmt.setString(2, status);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    entries.add(new LibraryEntry(rs.getInt("game_id"), rs.getString("status"),
                            rs.getDate("added_on").toLocalDate()));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
        // game details come from GameService so the game columns live in one place
        return entries.stream()
                .map(e -> e.withGame(gameService.findGame(e.getGameId()).orElse(null)))
                .filter(e -> e.getGame() != null)
                .toList();
    }

    /** Number of games in each status, in the order of LibraryEntry.STATUSES. */
    public Map<String, Integer> getStatusCounts(String username) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String status : LibraryEntry.STATUSES) {
            counts.put(status, 0);
        }
        String sql = "SELECT le.status, COUNT(*) AS game_count FROM library_entry le "
                + "JOIN user u ON u.user_id = le.user_id WHERE u.username = ? GROUP BY le.status";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    counts.put(rs.getString("status"), rs.getInt("game_count"));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
        return counts;
    }

    public Optional<String> getStatus(String username, int gameId) {
        String sql = "SELECT le.status FROM library_entry le "
                + "JOIN user u ON u.user_id = le.user_id WHERE u.username = ? AND le.game_id = ?";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setInt(2, gameId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString("status")) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Adds the game or changes its status. Returns false for an unknown status/game. */
    public boolean setStatus(String username, int gameId, String status) {
        if (!LibraryEntry.STATUSES.contains(status)) {
            return false;
        }
        // one row per (user, game), so insert it or just change the status if it is already there
        String sql = "INSERT INTO library_entry (user_id, game_id, status, added_on) "
                + "SELECT user_id, ?, ?, CURRENT_DATE FROM user WHERE username = ? "
                + "ON DUPLICATE KEY UPDATE status = ?";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, gameId);
            pstmt.setString(2, status);
            pstmt.setString(3, username);
            pstmt.setString(4, status);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            // e.g. the game does not exist (foreign key fails)
            return false;
        }
    }

    public void remove(String username, int gameId) {
        String sql = "DELETE FROM library_entry "
                + "WHERE game_id = ? AND user_id = (SELECT user_id FROM user WHERE username = ?)";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, gameId);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    // genre that appears most in the user's library, or a dash if the library is empty
    public String getFavoriteGenre(String username) {
        String sql = "SELECT ge.name FROM library_entry le "
                + "JOIN user u ON u.user_id = le.user_id "
                + "JOIN game_genre gg ON gg.game_id = le.game_id "
                + "JOIN genre ge ON ge.genre_id = gg.genre_id "
                + "WHERE u.username = ? "
                + "GROUP BY ge.genre_id, ge.name "
                + "ORDER BY COUNT(*) DESC, ge.name LIMIT 1";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? rs.getString("name") : "–";
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }
}
