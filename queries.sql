-- =====================================================================
-- Critical Hit - SQL queries used by the web app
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
-- =====================================================================

-- ---------------------------------------------------------------------
-- Browse page: /games  (GameController.browse)
-- ---------------------------------------------------------------------

-- Number of games matching the search, for pagination.
-- GameService.countGames
-- The three filter conditions are only added when that filter is used:
--   (g.title LIKE ? OR dev.name LIKE ?)  -> '%search text%' twice (% and _ in the text are escaped)
--   ge.name = ?                          -> genre
--   EXISTS (... pl.name = ?)             -> platform
SELECT COUNT(*) AS game_count
  FROM game g
  LEFT JOIN genre ge ON ge.genre_id = g.genre_id
  LEFT JOIN company dev ON dev.company_id = g.developer_id
 WHERE (g.title LIKE ? OR dev.name LIKE ?)
   AND ge.name = ?
   AND EXISTS (SELECT 1
                 FROM game_platform gp
                 JOIN platform pl ON pl.platform_id = gp.platform_id
                WHERE gp.game_id = g.game_id AND pl.name = ?);

-- One page of games with their genre, developer, publisher, platforms,
-- average rating and number of reviews.
-- GameService.searchGames (paged version)
-- Same optional filters as above, then LIMIT ? = page size (24), OFFSET ? = (page - 1) * 24.
-- The ORDER BY depends on the sort dropdown (fixed strings picked in Java):
--   Title (A-Z)     ORDER BY g.title, g.game_id
--   Highest rated   ORDER BY avg_rating DESC, review_count DESC, g.title, g.game_id
--   Most reviewed   ORDER BY review_count DESC, g.title, g.game_id
--   Newest release  ORDER BY g.release_year DESC, g.title, g.game_id
-- g.game_id is the last tiebreaker so pages never overlap or skip a game.
SELECT g.game_id, g.title, g.release_year,
       COALESCE(g.description, '') AS description,
       COALESCE(ge.name, '') AS genre,
       COALESCE(dev.name, '') AS developer,
       COALESCE(pub.name, '') AS publisher,
       COALESCE((SELECT GROUP_CONCAT(pl.name ORDER BY pl.name SEPARATOR ', ')
                   FROM game_platform gp
                   JOIN platform pl ON pl.platform_id = gp.platform_id
                  WHERE gp.game_id = g.game_id), '') AS platforms,
       COALESCE(rs.rating_avg, 0) AS avg_rating,
       COALESCE(rs.rating_count, 0) AS review_count
  FROM game g
  LEFT JOIN genre ge ON ge.genre_id = g.genre_id
  LEFT JOIN company dev ON dev.company_id = g.developer_id
  LEFT JOIN company pub ON pub.company_id = g.publisher_id
  LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
               FROM review
              GROUP BY game_id) rs ON rs.game_id = g.game_id
 WHERE (g.title LIKE ? OR dev.name LIKE ?)
   AND ge.name = ?
   AND EXISTS (SELECT 1
                 FROM game_platform gp
                 JOIN platform pl ON pl.platform_id = gp.platform_id
                WHERE gp.game_id = g.game_id AND pl.name = ?)
 ORDER BY g.title, g.game_id
 LIMIT ? OFFSET ?;

-- Genre dropdown (also the genre pills on /top): genres that have games.
-- GameService.getGenres
SELECT ge.name
  FROM genre ge
 WHERE EXISTS (SELECT 1 FROM game g WHERE g.genre_id = ge.genre_id)
 ORDER BY ge.name;

-- Platform dropdown: platforms that have games.
-- GameService.getPlatforms
SELECT pl.name
  FROM platform pl
 WHERE EXISTS (SELECT 1 FROM game_platform gp WHERE gp.platform_id = pl.platform_id)
 ORDER BY pl.name;

-- ---------------------------------------------------------------------
-- Top rated page: /top  and the home page: /
-- ---------------------------------------------------------------------

-- Leaderboard: highest average rating first, only games with enough reviews.
-- GameService.getTopRated
-- ? = minimum number of reviews (2), ? = limit (25 on /top, 6 on the home page).
-- On /top?genre=... the condition "ge.name = ?" (genre) is added before the review minimum.
SELECT g.game_id, g.title, g.release_year,
       COALESCE(g.description, '') AS description,
       COALESCE(ge.name, '') AS genre,
       COALESCE(dev.name, '') AS developer,
       COALESCE(pub.name, '') AS publisher,
       COALESCE((SELECT GROUP_CONCAT(pl.name ORDER BY pl.name SEPARATOR ', ')
                   FROM game_platform gp
                   JOIN platform pl ON pl.platform_id = gp.platform_id
                  WHERE gp.game_id = g.game_id), '') AS platforms,
       COALESCE(rs.rating_avg, 0) AS avg_rating,
       COALESCE(rs.rating_count, 0) AS review_count
  FROM game g
  LEFT JOIN genre ge ON ge.genre_id = g.genre_id
  LEFT JOIN company dev ON dev.company_id = g.developer_id
  LEFT JOIN company pub ON pub.company_id = g.publisher_id
  LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
               FROM review
              GROUP BY game_id) rs ON rs.game_id = g.game_id
 WHERE COALESCE(rs.rating_count, 0) >= ?
 ORDER BY avg_rating DESC, review_count DESC, g.title, g.game_id
 LIMIT ?;

-- "Most reviewed" row on the home page.
-- GameService.getMostReviewed
-- ? = limit (4)
SELECT g.game_id, g.title, g.release_year,
       COALESCE(g.description, '') AS description,
       COALESCE(ge.name, '') AS genre,
       COALESCE(dev.name, '') AS developer,
       COALESCE(pub.name, '') AS publisher,
       COALESCE((SELECT GROUP_CONCAT(pl.name ORDER BY pl.name SEPARATOR ', ')
                   FROM game_platform gp
                   JOIN platform pl ON pl.platform_id = gp.platform_id
                  WHERE gp.game_id = g.game_id), '') AS platforms,
       COALESCE(rs.rating_avg, 0) AS avg_rating,
       COALESCE(rs.rating_count, 0) AS review_count
  FROM game g
  LEFT JOIN genre ge ON ge.genre_id = g.genre_id
  LEFT JOIN company dev ON dev.company_id = g.developer_id
  LEFT JOIN company pub ON pub.company_id = g.publisher_id
  LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
               FROM review
              GROUP BY game_id) rs ON rs.game_id = g.game_id
 ORDER BY review_count DESC, g.title, g.game_id
 LIMIT ?;

-- Latest reviews on the home page, with helpful counts for the viewer.
-- GameService.getRecentReviews
-- ? = viewer's username, ? = limit (6)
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
 ORDER BY r.created_at DESC, r.review_id DESC
 LIMIT ?;

-- ---------------------------------------------------------------------
-- Game details page: /games/{gameId}  (GameController.gamePage)
-- Also used to check the game exists before saving a review, and by
-- LibraryService to show library games.
-- ---------------------------------------------------------------------

-- One game with its review statistics.
-- GameService.findGame
-- ? = game_id
SELECT g.game_id, g.title, g.release_year,
       COALESCE(g.description, '') AS description,
       COALESCE(ge.name, '') AS genre,
       COALESCE(dev.name, '') AS developer,
       COALESCE(pub.name, '') AS publisher,
       COALESCE((SELECT GROUP_CONCAT(pl.name ORDER BY pl.name SEPARATOR ', ')
                   FROM game_platform gp
                   JOIN platform pl ON pl.platform_id = gp.platform_id
                  WHERE gp.game_id = g.game_id), '') AS platforms,
       COALESCE(rs.rating_avg, 0) AS avg_rating,
       COALESCE(rs.rating_count, 0) AS review_count
  FROM game g
  LEFT JOIN genre ge ON ge.genre_id = g.genre_id
  LEFT JOIN company dev ON dev.company_id = g.developer_id
  LEFT JOIN company pub ON pub.company_id = g.publisher_id
  LEFT JOIN (SELECT game_id, AVG(rating) AS rating_avg, COUNT(*) AS rating_count
               FROM review
              GROUP BY game_id) rs ON rs.game_id = g.game_id
 WHERE g.game_id = ?;

-- Rating breakdown: number and percent of reviews for each star value,
-- 5 down to 1, including star values nobody picked.
-- GameService.getRatingDistribution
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
-- GameService.getReviewsForGame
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
-- GameService.findUserReview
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
-- GameService.getReviewsByUser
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

-- Edit the user's existing review and mark it as edited.
-- ? = rating, ? = title, ? = body, ? = game_id, ? = username
UPDATE review
   SET rating = ?, title = ?, body = ?, edited = TRUE
 WHERE game_id = ?
   AND user_id = (SELECT user_id FROM `user` WHERE username = ?);

-- Post a new review (only runs if the UPDATE above changed no rows).
-- ? = game_id, ? = rating, ? = title, ? = body, ? = username
INSERT INTO review (user_id, game_id, rating, title, body, created_at, edited)
SELECT u.user_id, ?, ?, ?, ?, CURRENT_TIMESTAMP, FALSE
  FROM `user` u
 WHERE u.username = ?;

-- ---------------------------------------------------------------------
-- Delete a review: POST /reviews/{reviewId}/delete  (GameService.deleteReview)
-- Both statements run in one transaction. Only the author can delete:
-- if the username does not match, both delete nothing.
-- ---------------------------------------------------------------------

-- First remove the review's helpful votes (they reference the review).
-- ? = review_id, ? = username
DELETE FROM helpful_vote
 WHERE review_id IN (SELECT r.review_id
                       FROM review r
                       JOIN `user` u ON u.user_id = r.user_id
                      WHERE r.review_id = ? AND u.username = ?);

-- Then the review itself.
-- ? = review_id, ? = username
DELETE FROM review
 WHERE review_id = ?
   AND user_id = (SELECT user_id FROM `user` WHERE username = ?);

-- ---------------------------------------------------------------------
-- Helpful vote toggle: POST /reviews/{reviewId}/helpful  (GameService.toggleHelpful)
-- ---------------------------------------------------------------------

-- Remove the user's vote if they already voted.
-- ? = review_id, ? = username
DELETE FROM helpful_vote
 WHERE review_id = ?
   AND user_id = (SELECT user_id FROM `user` WHERE username = ?);

-- Otherwise (the DELETE changed no rows) add a vote. The join condition
-- u.user_id <> r.user_id means you cannot vote on your own review.
-- ? = review_id, ? = username
INSERT INTO helpful_vote (review_id, user_id)
SELECT r.review_id, u.user_id
  FROM review r
  JOIN `user` u ON u.user_id <> r.user_id
 WHERE r.review_id = ? AND u.username = ?;


-- =====================================================================
-- ACCOUNTS, LIBRARY, PROFILE STATS (UserService.java, LibraryService.java,
-- ProfileController.java) - to be added when those are connected
-- =====================================================================

-- TODO: login (find password hash by username)
-- TODO: register (insert user)
-- TODO: find user by username
-- TODO: library list (optionally by status), status counts, status of one game
-- TODO: add / change / remove library entry
-- TODO: profile stats, including favorite genre


-- =====================================================================
-- GAME ASSISTANT (AssistantService.java) - to be added with the Gemini integration
-- =====================================================================
