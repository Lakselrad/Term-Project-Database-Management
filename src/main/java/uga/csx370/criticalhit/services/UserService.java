package uga.csx370.criticalhit.services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;

import uga.csx370.criticalhit.models.User;

/**
 * Login, logout and registration. One instance per browser session,
 * so it can remember who is logged in.
 */
@Service
@SessionScope
public class UserService {

    private final DataSource dataSource;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private User loggedInUser = null;

    @Autowired
    public UserService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Logs the user in if the username and password match. */
    public boolean authenticate(String username, String password) {
        String sql = "SELECT username, display_name, bio, joined_on, password_hash FROM user WHERE username = ?";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username.trim().toLowerCase());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next() && passwordEncoder.matches(password, rs.getString("password_hash"))) {
                    loggedInUser = mapUser(rs);
                    return true;
                }
            }
            return false;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Creates a new account. Returns false if the username is already taken. */
    public boolean registerUser(String username, String displayName, String password) {
        String sql = "INSERT INTO user (username, password_hash, display_name, bio, joined_on) "
                + "VALUES (?, ?, ?, '', CURRENT_DATE)";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username.trim().toLowerCase());
            pstmt.setString(2, passwordEncoder.encode(password));
            pstmt.setString(3, displayName.trim());
            pstmt.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            // username is unique
            return false;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    public Optional<User> findUser(String username) {
        String sql = "SELECT username, display_name, bio, joined_on FROM user WHERE username = ?";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username.toLowerCase());
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(mapUser(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    public void unAuthenticate() {
        loggedInUser = null;
    }

    public boolean isAuthenticated() {
        return loggedInUser != null;
    }

    public User getLoggedInUser() {
        return loggedInUser;
    }

    private static User mapUser(ResultSet rs) throws SQLException {
        return new User(rs.getString("username"), rs.getString("display_name"),
                rs.getString("bio"), rs.getDate("joined_on").toLocalDate());
    }
}
