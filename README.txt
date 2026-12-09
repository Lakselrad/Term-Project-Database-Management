GROUP NAME

Group 1 (project: Gettit)


TEAM MEMBERS

- Lior Akselrad
- Poojitha Kommineni
- Aden Rubenstein
- Liam Keenan
- Aris Manglogiannis


WHAT EACH MEMBER DID

Lior Akselrad
- Set up the Spring Boot + Maven project with Mustache templates.
- Built every page and the shared page parts: home, browse, game details,
  top rated, library, profile, game assistant, login, register, error.
- Styling (styles.css), page interactions (main.js) and cover images for games.
- Controllers and models for the pages; the first (mock data) versions of
  search, filters, sorting, reviews, helpful votes, library and profile stats.
- Signup and login with BCrypt password hashing and login-required pages.
- First keyword-based version of the game assistant; the first README; renamed the
  app to Gettit.

Poojitha Kommineni
- prelim.pdf: problem, solution, user interfaces, preliminary ER diagram,
  technologies.
- db_design.pdf: ER model, tables from the ER model, functional dependencies,
  normalization to BCNF and the comparison of both designs.
- ddl.sql: the database schema.
- Gemini API integration for the game assistant (AssistantService.java).

Aden Rubenstein
- Picked the 10 games and wrote the game, genre, platform, game_genre and
  game_platform data in data.sql.
- First version of the user, review, helpful vote and library data, and
  datasource.txt.
- First version of perf.txt (index testing).

Liam Keenan
- Connected UserService.java and LibraryService.java to MySQL with prepared
  statements (login, registration, library, profile stats).
- Profile page queries, including the favorite genre query.
- Removed the mock data store once every service used the database.
- security.txt, and the account and library queries in queries.sql.

Aris Manglogiannis
- Connected the app to MySQL (pom.xml, application.properties) and wrote
  GameService.java: search, genre/platform filters, sorting, pagination,
  top rated, rating breakdown, reviews, helpful votes.
- Assembled queries.sql (purpose, Java method and page URL for every query)
  and updated the code to the final ddl.sql schema.
- Wrote the data generator (datagen/GenerateData.java) for the final users,
  reviews, helpful votes and library entries, including the test accounts.
- Chose and measured the two indexes (perf.txt), and improved the assistant's
  keyword matching.
- Submission checklist and demo video script.


TECHNOLOGIES AND LIBRARIES

- Java 17, Maven
- Spring Boot 3.1.4: spring-boot-starter-web (embedded Tomcat, Jackson for
  JSON), spring-boot-starter-mustache (page templates),
  spring-boot-starter-jdbc (JDBC with the HikariCP connection pool)
- spring-security-crypto (BCryptPasswordEncoder, for password hashing only)
- MySQL 8.4 (run in Docker) and MySQL Connector/J 8.0.33 (mysql-connector-java)
- Google Gemini API (gemini-3.5-flash-lite), called with Java's built-in
  java.net.http.HttpClient
- Font Awesome 5.15.3 (icons), HTML, CSS, JavaScript
- Git and GitHub


DATABASE (JDBC connection)

- Database name: critical_hit
- Username:      root
- Password:      mysqlpass


TEST ACCOUNTS (from data.sql)

  Username        Password
  maya_plays      levelup2026
  jordan_k        controller88
  sam_speedruns   speedrun2026


AI DISCLOSURE

Lior Akselrad

Tool: Claude Code

Used for:

- Building the app skeleton and front end: Spring Boot + Maven setup, Mustache templates,
  `styles.css`, `main.js`, controllers, models, and the first mock-data services (before the
  database was connected).
- Later front-end changes: renaming the site to Gettit, optional cover images
  (`static/images/covers/`), and a fix for the navbar search icon overlapping its text.
- Documentation: parts of this README, and drafting the script for demo video
- Testing: setting up Java, Maven and MySQL on my computer, and clicking through every page in a browser before recording.

Not used for database work. My commits contain no SQL, and the AI did not write the schema,
queries, sample data, indexes, ER model or normalization.


DEMO VIDEO SCRIPT

About 12 minutes, in 8 parts. Each person starts with "Hi, I'm ___": the
instructions require every member to take part and to say their name before
talking. The "Say" lines are a guide; say them in your own words. The video is
published on eLC for the class to see.

What the video must show
------------------------

- How to compile and start the app: Part 3
- The database is already populated; a table with over 1,000 rows: Part 2
- ER model, normalization and final tables: Part 1
- Every page, with a short narration: Parts 3 (login), 4 (register, library,
  profile), 5 (home, browse, game details, top rated), 6 (assistant)
- Signup and login with securely stored passwords: Part 4
- Queries that retrieve, insert, update and delete; joins and aggregation;
  prepared statements: Parts 4, 5
- Indexes and their before/after performance: Part 7
- AI integration: Part 6
- Every member speaks and says their name first: All

Before recording
----------------

- Load a fresh database from the final files, so the demo starts with the same
  data every time and is already populated (the instructions require that):
      docker exec -i critical-hit-db mysql -uroot -pmysqlpass -e "DROP DATABASE IF EXISTS critical_hit"
      docker exec -i critical-hit-db mysql -uroot -pmysqlpass < ddl.sql
      docker exec -i critical-hit-db mysql -uroot -pmysqlpass critical_hit < data.sql
- Don't run the demo actions before recording. The script relies on
  demo_player not existing yet, Nintendo Switch Sports Resort not being in
  maya_plays's library, and maya_plays not having reviewed GTA VI. If you do a
  practice run, reload the database afterwards.
- Stop any app that is already running on port 8080 (Part 3 starts it).
- In the terminal that will run the app, run export GEMINI_API_KEY=... before
  recording starts, so the key never appears on screen.
- Open these in tabs: prelim.pdf, db_design.pdf, ddl.sql, queries.sql,
  perf.txt, security.txt, datasource.txt, and a MySQL terminal:
      docker exec -it critical-hit-db mysql -uroot -pmysqlpass critical_hit
- One person shares their screen for the whole recording; each person talks
  during their part.

Part 1 - Poojitha: the project and the database design (~2 min)
---------------------------------------------------------------

Show: prelim.pdf page 1; then the ER model (page 1), functional dependencies
(page 2) and "Which tables were used" (page 3) of db_design.pdf; then ddl.sql.

Say:
- "Hi, I'm Poojitha. We're Group 1, and our project is Gettit, a video game
  review and library tracker."
- "Players have thousands of games to choose from, and reviews and play lists
  are spread across different sites. Gettit puts them in one place: you can
  browse and search games, write reviews, vote on other people's reviews, and
  track your own library."
- "I designed the database. Our ER model has five entity sets: User, Game,
  Review, Genre and Platform, and six relationship sets such as writes, marks
  helpful and in library."
- "We converted it to tables with the rules from class. We also started from
  one wide table with every attribute, found nine functional dependencies, and
  decomposed it into BCNF. That gave different tables than the ER model, so we
  compared them and kept the nine ER tables, because they avoid NULLs and
  repeated genre and platform combinations."
- "ddl.sql creates the nine tables with primary keys, foreign keys with
  cascading deletes, unique constraints such as one review per user per game,
  and check constraints such as ratings from 1 to 5. The two indexes at the
  end are covered in Part 7."

Part 2 - Aden: the database and the data (~1.5 min)
---------------------------------------------------

Show: docker ps with the MySQL container running. Then in the MySQL terminal:
    SHOW TABLES;
    SELECT (SELECT COUNT(*) FROM game) AS games, (SELECT COUNT(*) FROM user) AS users,
           (SELECT COUNT(*) FROM review) AS reviews, (SELECT COUNT(*) FROM helpful_vote) AS helpful_votes,
           (SELECT COUNT(*) FROM library_entry) AS library_entries;
(10 games, 100 users, 347 reviews, 1,600 helpful votes, 437 library entries.)
Then datasource.txt.

Say:
- "Hi, I'm Aden. I picked our games and made the first version of the demo
  data."
- "The database is already running and loaded: we created the schema with
  ddl.sql and inserted the data with data.sql."
- "Here are the nine tables. The ten games are real, current games from IGN
  reviews. I wrote their genres and platforms by hand."
- "The users, reviews, helpful votes and libraries come from a Java generator
  in our project. Review ratings follow each game's critic score, review text
  fits the game, and nobody votes on their own review. The helpful_vote table
  has 1,600 rows, which covers the requirement of a table with over 1,000
  rows. datasource.txt explains all of this."

Part 3 - Lior: compiling, starting, and the app's structure (~1.5 min)
----------------------------------------------------------------------

Show: the terminal: mvn clean compile, then mvn spring-boot:run and the
"Started App" line. Then the project folders in the editor. Then
http://localhost:8080, which redirects to the login page.

Say:
- "Hi, I'm Lior. I built the Spring Boot project and the front end."
- "We compile with mvn clean compile and start the app with mvn
  spring-boot:run. It runs on port 8080."
- "It's a Maven project with one controller per page, services that run our
  SQL through JDBC, and Mustache templates for the pages, with our own CSS and
  a little JavaScript."
- "Every page except login and register needs an account, so opening the site
  sends you to the login page. Liam will show signing up."

Part 4 - Liam: signup, login, library and profile (~2 min)
----------------------------------------------------------

Show:
1. /register: create demo_player (display name "Demo Player", password
   demopass1), then log in with it.
2. MySQL: SELECT username, password_hash FROM user WHERE username =
   'demo_player';, then security.txt.
3. Log out, then log in with the test account maya_plays / levelup2026 (it has
   a full library).
4. Open Nintendo Switch Sports Resort (/games/3) and set "My library" to
   Playing.
5. /library: the status tabs with their counts; click the Wishlist tab; change
   a status with the dropdown; remove a game with the X.
6. /users/maya_plays: the stats, favorite genre and reviews. Then go back to a
   game page and click a reviewer's name to open their profile.

Say:
- "Hi, I'm Liam. I connected accounts, libraries and profiles to the
  database."
- "Registering inserts a new user. The password is hashed with BCrypt before
  it's stored, so the database only has the hash, never the password. Every
  query uses prepared statements, so input can't change the SQL."
- "Our demo users all have real hashed passwords too. Here I'm logging in as
  one of the test accounts from our readme."
- "From any game page you can add the game to your library. That's an insert,
  or an update if it's already there. The library page groups games by status;
  the tab counts come from a GROUP BY query, and removing a game is a delete."
- "The profile page shows a user's stats and favorite genre. The favorite
  genre query joins the library with each game's genres and picks the genre
  that appears most."

Part 5 - Aris: browsing, game pages, reviews and rankings (~2.5 min)
--------------------------------------------------------------------

Still logged in as maya_plays.

Show:
1. Home /: top rated, latest reviews, most reviewed.
2. /games: search "zelda"; clear it, then filter by genre RPG and platform
   Nintendo Switch; then sort by Critic score.
3. GTA VI (/games/8): critic score, hours to beat, average score and rating
   breakdown.
4. Write a review of GTA VI (maya hasn't reviewed it yet). Edit it (it shows
   "edited"). Mark someone else's review helpful, then click again to undo.
   Delete your review.
5. /top: the leaderboard, then the RPG genre pill.
6. queries.sql: the rating breakdown query (line 215) and the reviews query
   (line 233).

Say:
- "Hi, I'm Aris. I connected the games and reviews to the database and put
  together queries.sql."
- "The home page shows the top rated games, the most reviewed games and the
  latest reviews, all calculated in SQL."
- "On the browse page you can search by title, filter by genre and platform,
  and sort. A game can have several genres, so the genre filter checks the
  game_genre table."
- "The game page shows the critic score and hours to beat from our data, and
  the average of our users' ratings with a breakdown by star."
- "Posting a review is an insert, editing it is an update, and deleting it is
  a delete. Marking a review helpful inserts a vote and clicking again deletes
  it. You can't vote on your own review, and deleting a review removes its
  votes through a cascading delete."
- "Top rated ranks games by their average rating, counting only games with at
  least two reviews."
- "Every query the app runs is in queries.sql, with a comment saying what it
  does, which Java method runs it and which page uses it. For example, the
  rating breakdown joins five star values to the reviews with a LEFT JOIN, so
  stars nobody picked still show up, and uses a window function for the
  percentages. The reviews query counts each review's helpful votes and checks
  whether you voted."

Part 6 - Poojitha: the AI game assistant (~1 min)
-------------------------------------------------

Show: /assistant. Click the example "Best RPGs on PC", then type "something
with guns I can play on my xbox", then "a hockey game". Point at the
"Interpreted by Gemini" line and the genre and platform it picked. (All three
were tested with Gemini and return games.)

Say:
- "It's Poojitha again. I built the game assistant with the Gemini API."
- "You type what you want in plain English. We send it to Gemini together with
  the genres and platforms in our database, and Gemini answers with a genre
  and a platform as JSON. Here 'guns' became the Shooter genre and 'my xbox'
  became the Xbox platform."
- "We only accept values that exist in our database, then run our normal
  search, so the AI never writes or runs SQL. If Gemini isn't available, the
  assistant falls back to keyword matching."

Part 7 - Aden: indexes and performance (~1 min)
-----------------------------------------------

Show: perf.txt (the two CREATE INDEX statements and the SUMMARY table). Then
in MySQL:
    SHOW INDEX FROM review;
    EXPLAIN SELECT game_id, AVG(rating), COUNT(*) FROM review GROUP BY game_id;
    EXPLAIN SELECT review_id FROM review ORDER BY created_at DESC, review_id DESC LIMIT 6;
The first EXPLAIN shows key: review_game_rating, Extra: Using index. The
second shows key: review_created, rows: 6, Backward index scan; Using index.

Say:
- "It's Aden again. We added two indexes on the review table. They're at the
  end of ddl.sql."
- "The first is on game_id and rating. Each game's average rating and review
  count shows on almost every page, and the rating breakdown counts ratings
  per game. Both only need those two columns, so MySQL answers them from the
  index without reading the review rows. You can see 'Using index' here. It
  speeds up five queries: browse, top rated, most reviewed, the game page and
  the rating breakdown."
- "The second is on created_at, for the latest reviews on the home page.
  Without it MySQL reads and sorts every review to find the newest six. With
  it, it reads just six index entries."
- "perf.txt lists the queries each index affects, with times before and after.
  We ran each query 200 times. On our data they got 1.4 to 2.4 times faster.
  On a test copy with 120,000 reviews, the latest reviews query went from 10.6
  milliseconds to 0.1."

Part 8 - Lior: wrap-up (~30 s)
------------------------------

Show: the home page.

Say:
- "It's Lior again. To sum up: Gettit has seven pages built from our MySQL
  database, signup and login with BCrypt, 26 prepared-statement queries
  including joins and aggregations, two indexes that make our review queries
  faster, a table with 1,600 rows, and a Gemini-powered assistant. Thanks for
  watching."
