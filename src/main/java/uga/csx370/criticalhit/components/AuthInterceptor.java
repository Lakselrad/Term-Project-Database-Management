package uga.csx370.criticalhit.components;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import uga.csx370.criticalhit.services.UserService;

/**
 * Redirects to the login page when the user is not logged in, or when the
 * logged in account no longer exists in the database.
 * See WebConfig.java for which URLs this applies to.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final UserService userService;

    @Autowired
    public AuthInterceptor(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
            HttpServletResponse response, Object handler) throws Exception {
        if (!userService.isAuthenticated()) {
            response.sendRedirect("/login");
            return false;
        }
        // The account can disappear while someone is logged in (for example when the
        // database is reloaded). Log them out instead of failing later with a server error.
        String username = userService.getLoggedInUser().getUsername();
        if (userService.findUser(username).isEmpty()) {
            userService.unAuthenticate();
            response.sendRedirect("/login?error="
                    + URLEncoder.encode("Your account was not found. Please log in again.", StandardCharsets.UTF_8));
            return false;
        }
        return true;
    }
}
