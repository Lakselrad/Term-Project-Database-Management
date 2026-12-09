-- =====================================================================
-- Gettit - SQL queries used by the web app
--
-- Every query runs as a JDBC PreparedStatement. "?" marks a parameter;
-- the comment above each query says what goes in each "?", in order, and
-- which page / URL / Java method uses it.
--
-- Users are identified by username in the app (that is what the session
-- holds), so queries find user_id through the `user` table.
-- =====================================================================


-- =====================================================================
-- GAMES + REVIEWS (GameService.java)
--
-- A game can have several genres (game_genre) and platforms (game_platform),
-- so each list is joined into one comma separated string with GROUP_CONCAT.
-- g.rating is the critic score from the dataset (out of 5); the site's own
-- average rating comes from the review table.
-- =====================================================================

-- ---------------------------------------------------------------------
-- Browse page: /games  (GameController.browse)
-- ---------------------------------------------------------------------

-- Number of games matching the search, for pagination.
-- GameService.countGames, /games
-- The three filter conditions are only added when that filter is used:
--   g.title LIKE ?            -> '%search text%' (% and _ in the text are escaped)
--   EXISTS (... ge.name = ?)  -> genre (matches any of the game's genres)
--   EXISTS (... pl.name = ?)  -> platform
SELECT COUNT(*) AS game_count
  FROM game g
 WHERE g.title LIKE ?
   AND EXISTS (SELECT 1
                 FROM game_genre gg
                 JOIN genre ge ON ge.genre_id = gg.genre_id
                WHERE gg.game_id = g.game_id AND ge.name = ?)
   AND EXISTS (SELECT 1
                 FROM game_platform gp
                 JOIN platform pl ON pl.platform_id = gp.platform_id
                WHERE gp.game_id = g.game_id AND pl.name = ?);

-- One page of games with their genres, platforms, dataset details,
-- average rating and number of reviews.
-- GameService.searchGames (paged version), /games
-- Same optional filters as above, then LIMIT ? = page size (24), OFFSET ? = (page - 1) * 24.
-- The ORDER BY depends on the sort dropdown (fixed strings picked in Java):
--   Title (A-Z)     ORDER BY g.title, g.game_id
--   Highest rated   ORDER BY avg_rating DESC, review_count DESC, g.title, g.game_id
--   Most reviewed   ORDER BY review_count DESC, g.title, g.game_id
--   Critic score    ORDER BY g.rating IS NULL, g.rating DESC, g.title, g.game_id
-- g.game_id is the last tiebreaker so pages never overlap or skip a game.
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
  FROM game g
  LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
               FROM review
              GROUP BY game_id) rs ON rs.game_id = g.game_id
 WHERE g.title LIKE ?
   AND EXISTS (SELECT 1
                 FROM game_genre gg
                 JOIN genre ge ON ge.genre_id = gg.genre_id
                WHERE gg.game_id = g.game_id AND ge.name = ?)
   AND EXISTS (SELECT 1
                 FROM game_platform gp
                 JOIN platform pl ON pl.platform_id = gp.platform_id
                WHERE gp.game_id = g.game_id AND pl.name = ?)
 ORDER BY g.title, g.game_id
 LIMIT ? OFFSET ?;

-- Genre dropdown (also the genre pills on /top): genres that have games.
-- GameService.getGenres, /games, /top and /assistant
SELECT ge.name
  FROM genre ge
 WHERE EXISTS (SELECT 1 FROM game_genre gg WHERE gg.genre_id = ge.genre_id)
 ORDER BY ge.name;

-- Platform dropdown: platforms that have games.
-- GameService.getPlatforms, /games and /assistant
SELECT pl.name
  FROM platform pl
 WHERE EXISTS (SELECT 1 FROM game_platform gp WHERE gp.platform_id = pl.platform_id)
 ORDER BY pl.name;

-- ---------------------------------------------------------------------
-- Top rated page: /top  and the home page: /
-- ---------------------------------------------------------------------

-- Leaderboard: highest average rating first, only games with enough reviews.
-- GameService.getTopRated, /top and / (home page)
-- ? = minimum number of reviews (2), ? = limit (25 on /top, 6 on the home page).
-- On /top?genre=... the genre EXISTS condition from the browse page (? = genre)
-- is added before the review minimum.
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
  FROM game g
  LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
               FROM review
              GROUP BY game_id) rs ON rs.game_id = g.game_id
 WHERE COALESCE(rs.rating_count, 0) >= ?
 ORDER BY avg_rating DESC, review_count DESC, g.title, g.game_id
 LIMIT ?;

-- "Most reviewed" row on the home page.
-- GameService.getMostReviewed, / (home page)
-- ? = limit (4)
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
  FROM game g
  LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
               FROM review
              GROUP BY game_id) rs ON rs.game_id = g.game_id
 ORDER BY review_count DESC, g.title, g.game_id
 LIMIT ?;

-- Latest reviews on the home page, with helpful counts for the viewer.
-- GameService.getRecentReviews, / (home page)
-- ? = viewer's username, ? = limit (6)
-- The derived table "newest" finds the newest review ids first, reading only
-- the first entries of the review_created index (see perf.txt); the outer
-- query then fetches the details of just those reviews.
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
  FROM (SELECT review_id
          FROM review
         ORDER BY created_at DESC, review_id DESC
         LIMIT ?) newest
  JOIN review r ON r.review_id = newest.review_id
  JOIN game g ON g.game_id = r.game_id
  JOIN `user` u ON u.user_id = r.user_id
 ORDER BY r.created_at DESC, r.review_id DESC;

-- ---------------------------------------------------------------------
-- Game details page: /games/{gameId}  (GameController.gamePage)
-- Also used to check the game exists before saving a review, and by
-- LibraryService to show library games.
-- ---------------------------------------------------------------------

-- One game with its review statistics.
-- GameService.findGame, /games/{gameId} (also /library and /users/{username})
-- ? = game_id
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
  FROM game g
  LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
               FROM review
              GROUP BY game_id) rs ON rs.game_id = g.game_id
 WHERE g.game_id = ?;

-- Rating breakdown: number and percent of reviews for each star value,
-- 5 down to 1, including star values nobody picked.
-- GameService.getRatingDistribution, /games/{gameId}
-- ? = game_id
SELECT s.stars,
       COUNT(r.review_id) AS review_count,
       COALESCE(ROUND(100.0 * COUNT(r.review_id)
                      / NULLIF(SUM(COUNT(r.review_id)) OVER (), 0)), 0) AS percentage
  FROM (SELECT 5 AS stars UNION ALL SELECT 4 UNION ALL SELECT 3
        UNION ALL SELECT 2 UNION ALL SELECT 1) s
  LEFT JOIN review r ON r.rating = s.stars AND r.game_id = ?
 GROUP BY s.stars
 ORDER BY s.stars DESC;

-- All reviews of the game, with the helpful count and whether the viewer marked each one.
-- GameService.getReviewsForGame, /games/{gameId}
-- ? = viewer's username, ? = game_id
-- The ORDER BY depends on the review sort pills (fixed strings picked in Java):
--   Most helpful  ORDER BY helpful_count DESC, r.created_at DESC, r.review_id DESC
--   Newest        ORDER BY r.created_at DESC, r.review_id DESC
--   Highest       ORDER BY r.rating DESC, r.created_at DESC, r.review_id DESC
--   Lowest        ORDER BY r.rating ASC, r.created_at DESC, r.review_id DESC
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
  FROM review r
  JOIN game g ON g.game_id = r.game_id
  JOIN `user` u ON u.user_id = r.user_id
 WHERE r.game_id = ?
 ORDER BY helpful_count DESC, r.created_at DESC, r.review_id DESC;

-- The logged in user's own review of the game (fills the "Edit your review" form).
-- GameService.findUserReview, /games/{gameId}
-- ? = username (as viewer), ? = game_id, ? = username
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
  FROM review r
  JOIN game g ON g.game_id = r.game_id
  JOIN `user` u ON u.user_id = r.user_id
 WHERE r.game_id = ? AND u.username = ?;

-- ---------------------------------------------------------------------
-- Profile page: /users/{username}  (ProfileController)
-- ---------------------------------------------------------------------

-- All reviews written by a user, newest first.
-- GameService.getReviewsByUser, /users/{username}
-- ? = viewer's username, ? = profile username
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
  FROM review r
  JOIN game g ON g.game_id = r.game_id
  JOIN `user` u ON u.user_id = r.user_id
 WHERE u.username = ?
 ORDER BY r.created_at DESC, r.review_id DESC;

-- ---------------------------------------------------------------------
-- Post / edit a review: POST /games/{gameId}/review  (GameService.saveReview)
-- A user has at most one review per game (unique on user_id, game_id),
-- so we try to update first and insert only if nothing was updated.
-- ---------------------------------------------------------------------

-- Edit the user's existing review and mark it as edited. POST /games/{gameId}/review
-- ? = rating, ? = title, ? = body, ? = game_id, ? = username
UPDATE review
   SET rating = ?, title = ?, body = ?, edited = TRUE
 WHERE game_id = ?
   AND user_id = (SELECT user_id FROM `user` WHERE username = ?);

-- Post a new review (only if the UPDATE above changed no rows). POST /games/{gameId}/review
-- ? = game_id, ? = rating, ? = title, ? = body, ? = username
INSERT INTO review (user_id, game_id, rating, title, body, created_at, edited)
SELECT u.user_id, ?, ?, ?, ?, CURRENT_DATE, FALSE
  FROM `user` u
 WHERE u.username = ?;

-- ---------------------------------------------------------------------
-- Delete a review: POST /reviews/{reviewId}/delete  (GameService.deleteReview)
-- Only the author can delete: if the username does not match, nothing is
-- deleted. The review's helpful votes go with it (ON DELETE CASCADE).
-- ---------------------------------------------------------------------

-- POST /reviews/{reviewId}/delete; ? = review_id, ? = username
DELETE FROM review
 WHERE review_id = ?
   AND user_id = (SELECT user_id FROM `user` WHERE username = ?);

-- ---------------------------------------------------------------------
-- Helpful vote toggle: POST /reviews/{reviewId}/helpful  (GameService.toggleHelpful)
-- ---------------------------------------------------------------------

-- Remove the user's vote if they already voted. POST /reviews/{reviewId}/helpful
-- ? = review_id, ? = username
DELETE FROM helpful_vote
 WHERE review_id = ?
   AND user_id = (SELECT user_id FROM `user` WHERE username = ?);

-- Otherwise (the DELETE changed no rows) add a vote. The join condition
-- u.user_id <> r.user_id means you cannot vote on your own review.
-- POST /reviews/{reviewId}/helpful; ? = review_id, ? = username
INSERT INTO helpful_vote (review_id, user_id)
SELECT r.review_id, u.user_id
  FROM review r
  JOIN `user` u ON u.user_id <> r.user_id
 WHERE r.review_id = ? AND u.username = ?;


-- accounts, library and profile stats (UserService.java, LibraryService.java)

-- log in: get the user and their BCrypt hash, the password is checked in Java
-- UserService.authenticate, POST /login
-- ? = username
SELECT username, display_name, bio, joined_on, password_hash
  FROM user
 WHERE username = ?;

-- create an account, fails on the unique username if it is already taken
-- UserService.registerUser, POST /register
-- ? = username, ? = BCrypt hash, ? = display name
INSERT INTO user (username, password_hash, display_name, bio, joined_on)
VALUES (?, ?, ?, '', CURRENT_DATE);

-- load a user for their profile page
-- UserService.findUser, /users/{username}
-- ? = username
SELECT username, display_name, bio, joined_on
  FROM user
 WHERE username = ?;

-- a user's library, newest first. "AND le.status = ?" is only added when a
-- status tab is picked on /library. also used for the profile library preview
-- LibraryService.getLibrary, /library and /users/{username}
-- ? = username, ? = status (optional)
SELECT le.game_id, le.status, le.added_on
  FROM library_entry le
  JOIN user u ON u.user_id = le.user_id
 WHERE u.username = ?
   AND le.status = ?
 ORDER BY le.added_on DESC, le.game_id;

-- number of games in each status (tab counts on /library, completed count on the profile)
-- LibraryService.getStatusCounts, /library and /users/{username}
-- ? = username
SELECT le.status, COUNT(*) AS game_count
  FROM library_entry le
  JOIN user u ON u.user_id = le.user_id
 WHERE u.username = ?
 GROUP BY le.status;

-- status of one game in the user's library (selected value of the dropdown on the game page)
-- LibraryService.getStatus, /games/{gameId}
-- ? = username, ? = game_id
SELECT le.status
  FROM library_entry le
  JOIN user u ON u.user_id = le.user_id
 WHERE u.username = ?
   AND le.game_id = ?;

-- add a game to the library, or change its status if it is already there
-- LibraryService.setStatus, POST /library/{gameId}
-- ? = game_id, ? = status, ? = username, ? = status
INSERT INTO library_entry (user_id, game_id, status, added_on)
SELECT user_id, ?, ?, CURRENT_DATE
  FROM user
 WHERE username = ?
ON DUPLICATE KEY UPDATE status = ?;

-- remove a game from the library
-- LibraryService.remove, POST /library/{gameId} with an empty status
-- ? = game_id, ? = username
DELETE FROM library_entry
 WHERE game_id = ?
   AND user_id = (SELECT user_id FROM user WHERE username = ?);

-- favorite genre on the profile: the genre that appears most in the user's library
-- LibraryService.getFavoriteGenre, /users/{username}
-- ? = username
SELECT ge.name
  FROM library_entry le
  JOIN user u ON u.user_id = le.user_id
  JOIN game_genre gg ON gg.game_id = le.game_id
  JOIN genre ge ON ge.genre_id = gg.genre_id
 WHERE u.username = ?
 GROUP BY ge.genre_id, ge.name
 ORDER BY COUNT(*) DESC, ge.name
 LIMIT 1;


-- =====================================================================
-- GAME ASSISTANT: /assistant (AssistantService.java)
--
-- The assistant has no SQL of its own, and Gemini never writes SQL. It runs
-- queries listed above:
--   1. GameService.getGenres and GameService.getPlatforms, to give Gemini (or
--      the keyword matcher) the genres and platforms that exist in the database.
--   2. GameService.searchGames (the browse query without LIMIT / OFFSET), with
--      the genre and platform it understood and ORDER BY avg_rating DESC,
--      review_count DESC, g.title, g.game_id.
-- =====================================================================
