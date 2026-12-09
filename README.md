# Gettit – Video Game Review Site

Spring Boot + Mustache web app for the CSCI 4370/6370 term project (Group 1).

> **Status:** the app and every file we hand in are done, except the two PDFs (they need
> small updates) and the demo video. See the [submission checklist](#submission-checklist) and
> the [demo video script](#demo-video-script).

## Run it

```bash
# 1. Start MySQL (port 33306, user root, password mysqlpass, as in application.properties)
docker run --name critical-hit-db -e MYSQL_ROOT_PASSWORD=mysqlpass -p 33306:3306 -d mysql:8.4

# 2. When the container is ready (about 20 seconds), create the schema and load the data
docker exec -i critical-hit-db mysql -uroot -pmysqlpass < ddl.sql
docker exec -i critical-hit-db mysql -uroot -pmysqlpass critical_hit < data.sql

# 3. Optional: a Gemini API key for the game assistant.
#    Without it, the assistant falls back to keyword matching. Never commit the key.
export GEMINI_API_KEY="your-key-here"

# 4. Compile and start the app
mvn clean compile
mvn spring-boot:run
```

Then open http://localhost:8080 and log in with a test account, or register a new one:

| Username | Password |
| --- | --- |
| `maya_plays` | `levelup2026` |
| `jordan_k` | `controller88` |
| `sam_speedruns` | `speedrun2026` |

Every other user in `data.sql` has the password `gettit2026`. To rebuild the database from
scratch, run `DROP DATABASE critical_hit;` first (`ddl.sql` creates the indexes, which fails if
they already exist).

## Pages

| URL | Page | What it shows |
| --- | --- | --- |
| `/login`, `/register`, `/logout` | Auth | Sign in / sign up (BCrypt-hashed passwords) |
| `/` | Home | Top rated games, latest reviews, most reviewed |
| `/games` | Browse | Search by title, filter by genre/platform, sort, 24 games per page |
| `/games/{id}` | Game details | Info, critic score, hours to beat, average score, rating breakdown, reviews, write/edit review, add to library |
| `/top` | Top rated | Leaderboard by average rating, filter by genre |
| `/library` | My library | Your games by status (Playing / Completed / Wishlist / Dropped) |
| `/users/{username}` | Profile | User stats, favorite genre, library preview, all their reviews |
| `/assistant` | Game assistant | Plain-English search, turned into filters by Gemini (keyword matching without a key) |

User actions (INSERT / UPDATE / DELETE queries):

- Post review / update review: `POST /games/{id}/review`
- Delete review: `POST /reviews/{id}/delete`
- Mark review helpful (toggle): `POST /reviews/{id}/helpful`
- Add / change / remove library status: `POST /library/{gameId}`
- Register: `POST /register`

## Project layout

```
src/main/java/uga/csx370/criticalhit/
├── App.java                     entry point
├── config/                      WebConfig (login interceptor), MustacheConfig
├── components/                  AuthInterceptor, GlobalModelAttributes (navbar user)
├── controllers/                 one controller per page
├── models/                      Game, Review, User, LibraryEntry + small view helpers
├── services/                    GameService, LibraryService, UserService, AssistantService
└── utility/Format.java          stars, colors, redirects with messages
src/main/resources/
├── templates/                   *_page.mustache + fragments/
└── static/                      css/styles.css, js/main.js, images/covers/
datagen/GenerateData.java        generates the users, reviews, votes and libraries in data.sql
```

## Notes for the team

- Mustache can't compare values, so things like the "selected" dropdown option are
  computed in Java (see `models/Option.java`).
- Missing or null template variables render as empty text (configured in `MustacheConfig`).
- Cover art: save an image as `src/main/resources/static/images/covers/<gameId>.jpg`
  (the id is the number in the game's URL, e.g. `/games/8`), then restart the app.
  Games without an image keep the generated gradient + initials.


# Submission checklist

Checked against the project instructions on 12/9. Tested on a fresh MySQL 8.4 database:
- `ddl.sql` and `data.sql` load without errors, and the app compiles and starts.
- All three test accounts log in. Every page, filter, sort, review action, helpful vote and
  library action works.
- The game assistant works with a Gemini key and without one.

### Left to do

1. **Poojitha: update the two PDFs** (`prelim.pdf`, `db_design.pdf`). Part 1 of the video
   shows them.
   - Change the name Critical Hit to Gettit.
   - Change the data source. They say the games come from the PlayMyData dataset (IGDB) and
     `genres.csv` / `platforms.csv`. The data is now 10 games picked from IGN reviews (see
     `datasource.txt`).
   - `db_design.pdf` says game titles repeat in the data. That isn't true for these 10 games.
2. **Record the demo video** with the [script below](#demo-video-script), then upload it.
3. **Build the zip** from the latest `main`. It should contain:
   - `prelim.pdf`, `db_design.pdf`
   - `ddl.sql`, `data.sql`, `datasource.txt`, `queries.sql`, `perf.txt`, `security.txt`, `README.txt`
   - the code: `pom.xml`, `src/`, `datagen/`
   - the demo video, or a link to it

   Leave out `target/` and the screenshots (`IMG_*`). After uploading, download the zip again
   and check that it opens (the instructions ask for this).
4. **Upload the signed contribution form to eLC** with the zip. Without it the project earns no
   points. The photo (`IMG_1106.jpeg`) shows student IDs: never commit it to GitHub.

### Done

| Deliverable | Notes |
| --- | --- |
| `prelim.pdf` | Title, problem, solution, user interfaces, preliminary ER diagram, technologies. Not in the repo; needs item 1. |
| `db_design.pdf` | ER model (5 entity sets, 6 relationship sets), tables, 9 functional dependencies, BCNF decomposition, comparison and decision. Not in the repo; needs item 1. |
| `ddl.sql` | 9 tables with primary and foreign keys, cascading deletes, unique and check constraints, plus the 2 indexes at the end. |
| `data.sql` | 10 games, 27 genres, 5 platforms, 100 users, 347 reviews, 1,600 helpful votes, 437 library entries. Real BCrypt passwords, review text that fits each game, and no votes on your own review. |
| `datasource.txt` | IGN for the games; our generator (`datagen/GenerateData.java`) for users, reviews, votes and libraries. |
| `queries.sql` | 26 statements (18 SELECT, 4 INSERT, 1 UPDATE, 3 DELETE), each with its purpose, Java method and page URL. |
| `perf.txt` | 2 indexes, the 6 queries they speed up (line numbers and URLs), and times before and after: 1.4–2.4x faster on our data, up to 100x on a 120k-review copy. |
| `security.txt` | BCrypt with a random salt, prepared statements, session login with protected pages. |
| `README.txt` | The `readme.txt` the instructions ask for: group, members, who did what, technologies and libraries, database name/user/password, 3 test accounts, how to run, AI disclosure. |
| Working code | Compiles and runs; all pages and actions tested. |
| Contribution form | Signed by all five, 20% each. Goes to eLC only (item 4). |

### Requirements the app meets

| Requirement | Where |
| --- | --- |
| ER model with at least 5 entity sets | User, Game, Review, Genre, Platform (`db_design.pdf`) |
| ER-to-table conversion, FDs, BCNF, comparison | `db_design.pdf` |
| At least 4 data-driven pages (not login/register) | 7: Home, Browse, Game details, Top rated, My library, Profile, Game assistant |
| Spring Boot + Maven + JDBC | `pom.xml`, `services/*Service.java` |
| At least 6 queries with retrieval, insert, update and delete | 26 statements in `queries.sql` |
| At least 3 non-trivial join/aggregation queries | Rating breakdown (`LEFT JOIN` + window function), top rated (`AVG`/`COUNT` per game), reviews with helpful counts (`COUNT` + `EXISTS` subqueries), favorite genre (4-table join + `GROUP BY`) |
| Prepared statements | Every query; user input only goes in through `?` parameters |
| Signup and login with secure passwords | BCrypt (`security.txt`) |
| Realistic data; a table with more than 1000 rows | `helpful_vote`: 1,600 rows (`datasource.txt`) |
| At least 2 indexes that optimize at least 2 queries | `review_game_rating` (5 queries) and `review_created` (1 query), in `perf.txt` |
| AI integration | Gemini in `AssistantService.java`, with keyword matching if there is no key |


# Who did what

The same list is in `README.txt`.

### Lior: App skeleton + front end

- [x] Spring Boot + Maven project setup with Mustache templates
- [x] Pages: home, browse, game details, top rated, library, profile, game assistant, login, register, error
- [x] Shared page fragments (navbar, footer, game cards, review cards, messages)
- [x] Styling (`styles.css`), small page interactions (`main.js`) and game cover images
- [x] Controllers, models and placeholder services for the pages
- [x] Search, filters, sorting, reviews, helpful votes, library and profile stats on mock data, before MySQL
- [x] Signup/login with BCrypt hashing and login-required pages
- [x] Keyword-based first version of the game assistant
- [x] The first `README.md`; renamed the app to Gettit

### Poojitha: Design + AI

- [x] `prelim.pdf`: title, problem, solution, user interfaces, preliminary ER diagram, technologies
- [x] `db_design.pdf`: ER model, resulting tables, functional dependencies, normalization to BCNF, comparison of both table sets
- [x] `ddl.sql`
- [x] Gemini integration in `AssistantService.java`
- [ ] Update both PDFs (checklist item 1)

### Aden: Data + performance

- [x] Picked the 10 games; wrote the game, genre, platform, `game_genre` and `game_platform` data
- [x] First version of the users, reviews, votes and library data, and `datasource.txt`
- [x] First version of `perf.txt`

### Liam: Accounts + library

- [x] Connect `UserService.java` and `LibraryService.java` using prepared statements
- [x] Profile queries, including favorite genre in SQL (`ProfileController.java`)
- [x] Delete `MockDataStore.java` after all services were connected
- [x] `security.txt`
- [x] Account and library queries added to `queries.sql`

### Aris: Games + reviews

- [x] Enable MySQL and JDBC in `pom.xml` and `application.properties`
- [x] Connect `GameService.java` using prepared statements
- [x] Search, filters, top rated and rating breakdown in SQL; pagination on the browse page
- [x] Post, edit, delete and helpful votes
- [x] Assemble `queries.sql` (purpose, Java method and page URL for every query)
- [x] Update `GameService.java` and `queries.sql` to the final `ddl.sql` schema
- [x] Data generator (`datagen/GenerateData.java`) for the final users, reviews, votes and libraries, with the 3 test accounts
- [x] The two indexes and their measurements in `perf.txt`; `README.txt`
- [x] Better keyword matching for the game assistant ("switch", "ps5", synonyms only for genres we have)


# Demo video script

About 12 minutes, in 8 parts. Each person starts with "Hi, I'm ___": the instructions require
every member to take part and to say their name before talking. The "Say" lines are a guide;
say them in your own words. The video is published on eLC for the class to see.

### What the video must show

| Requirement from the instructions | Part |
| --- | --- |
| How to compile and start the app | 3 |
| The database is already populated; a table with over 1,000 rows | 2 |
| ER model, normalization and final tables | 1 |
| Every page, with a short narration | 3 (login), 4 (register, library, profile), 5 (home, browse, game details, top rated), 6 (assistant) |
| Signup and login with securely stored passwords | 4 |
| Queries that retrieve, insert, update and delete; joins and aggregation; prepared statements | 4, 5 |
| Indexes and their before/after performance | 7 |
| AI integration | 6 |
| Every member speaks and says their name first | All |

### Before recording

- Load a fresh database from the final files, so the demo starts with the same data every
  time and is already populated (the instructions require that):
  ```bash
  docker exec -i critical-hit-db mysql -uroot -pmysqlpass -e "DROP DATABASE IF EXISTS critical_hit"
  docker exec -i critical-hit-db mysql -uroot -pmysqlpass < ddl.sql
  docker exec -i critical-hit-db mysql -uroot -pmysqlpass critical_hit < data.sql
  ```
- Don't run the demo actions before recording. The script relies on `demo_player` not existing
  yet, Nintendo Switch Sports Resort not being in `maya_plays`'s library, and `maya_plays` not
  having reviewed GTA VI. If you do a practice run, reload the database afterwards.
- Stop any app that is already running on port 8080 (Part 3 starts it).
- In the terminal that will run the app, run `export GEMINI_API_KEY=...` **before** recording
  starts, so the key never appears on screen.
- Open these in tabs: `prelim.pdf`, `db_design.pdf`, `ddl.sql`, `queries.sql`, `perf.txt`,
  `security.txt`, `datasource.txt`, and a MySQL terminal
  (`docker exec -it critical-hit-db mysql -uroot -pmysqlpass critical_hit`).
- One person shares their screen for the whole recording; each person talks during their part.

### Part 1 – Poojitha: the project and the database design (~2 min)

**Show:** `prelim.pdf` page 1; then the ER model, functional dependencies and "Comparison and
Final Decision" pages of `db_design.pdf`; then `ddl.sql`.

**Say:**
- "Hi, I'm Poojitha. We're Group 1, and our project is Gettit, a video game review and library tracker."
- "Players have thousands of games to choose from, and reviews and play lists are spread across different sites. Gettit puts them in one place: you can browse and search games, write reviews, vote on other people's reviews, and track your own library."
- "I designed the database. Our ER model has five entity sets: User, Game, Review, Genre and Platform, and six relationship sets such as writes, marks helpful and in library."
- "We converted it to tables with the rules from class. We also started from one wide table with every attribute, found nine functional dependencies, and decomposed it into BCNF. That gave different tables than the ER model, so we compared them and kept the nine ER tables, because they avoid NULLs and repeated genre and platform combinations."
- "ddl.sql creates the nine tables with primary keys, foreign keys with cascading deletes, unique constraints such as one review per user per game, and check constraints such as ratings from 1 to 5. The two indexes at the end are covered in Part 7."

### Part 2 – Aden: the database and the data (~1.5 min)

**Show:** `docker ps` with the MySQL container running. Then in the MySQL terminal:
```sql
SHOW TABLES;
SELECT (SELECT COUNT(*) FROM game) AS games, (SELECT COUNT(*) FROM user) AS users,
       (SELECT COUNT(*) FROM review) AS reviews, (SELECT COUNT(*) FROM helpful_vote) AS helpful_votes,
       (SELECT COUNT(*) FROM library_entry) AS library_entries;
```
(10 games, 100 users, 347 reviews, 1,600 helpful votes, 437 library entries.) Then `datasource.txt`.

**Say:**
- "Hi, I'm Aden. I picked our games and made the first version of the demo data."
- "The database is already running and loaded: we created the schema with ddl.sql and inserted the data with data.sql. The commands are in our README."
- "Here are the nine tables. The ten games are real, current games from IGN reviews. I wrote their genres and platforms by hand."
- "The users, reviews, helpful votes and libraries come from a Java generator in our project. Review ratings follow each game's critic score, review text fits the game, and nobody votes on their own review. The helpful_vote table has 1,600 rows, which covers the requirement of a table with over 1,000 rows. datasource.txt explains all of this."

### Part 3 – Lior: compiling, starting, and the app's structure (~1.5 min)

**Show:** the terminal: `mvn clean compile`, then `mvn spring-boot:run` and the "Started App"
line. Then the project folders in the editor. Then http://localhost:8080, which redirects to the
login page.

**Say:**
- "Hi, I'm Lior. I built the Spring Boot project and the front end."
- "We compile with mvn clean compile and start the app with mvn spring-boot:run. It runs on port 8080."
- "It's a Maven project with one controller per page, services that run our SQL through JDBC, and Mustache templates for the pages, with our own CSS and a little JavaScript."
- "Every page except login and register needs an account, so opening the site sends you to the login page. Liam will show signing up."

### Part 4 – Liam: signup, login, library and profile (~2 min)

**Show:**
1. `/register`: create `demo_player` (display name "Demo Player", password `demopass1`), then log in with it.
2. MySQL: `SELECT username, password_hash FROM user WHERE username = 'demo_player';`, then `security.txt`.
3. Log out, then log in with the test account `maya_plays` / `levelup2026` (it has a full library).
4. Open Nintendo Switch Sports Resort (`/games/3`) and set "My library" to Playing.
5. `/library`: the status tabs with their counts; click the Wishlist tab; change a status with the dropdown; remove a game with the X.
6. `/users/maya_plays`: the stats, favorite genre and reviews. Then go back to a game page and click a reviewer's name to open their profile.

**Say:**
- "Hi, I'm Liam. I connected accounts, libraries and profiles to the database."
- "Registering inserts a new user. The password is hashed with BCrypt before it's stored, so the database only has the hash, never the password. Every query uses prepared statements, so input can't change the SQL."
- "Our demo users all have real hashed passwords too. Here I'm logging in as one of the test accounts from our readme."
- "From any game page you can add the game to your library. That's an insert, or an update if it's already there. The library page groups games by status; the tab counts come from a GROUP BY query, and removing a game is a delete."
- "The profile page shows a user's stats and favorite genre. The favorite genre query joins the library with each game's genres and picks the genre that appears most."

### Part 5 – Aris: browsing, game pages, reviews and rankings (~2.5 min)

Still logged in as `maya_plays`.

**Show:**
1. Home `/`: top rated, latest reviews, most reviewed.
2. `/games`: search "zelda"; clear it, then filter by genre RPG and platform Nintendo Switch; then sort by Critic score.
3. GTA VI (`/games/8`): critic score, hours to beat, average score and rating breakdown.
4. Write a review of GTA VI (maya hasn't reviewed it yet). Edit it (it shows "edited"). Mark someone else's review helpful, then click again to undo. Delete your review.
5. `/top`: the leaderboard, then the RPG genre pill.
6. `queries.sql`: the rating breakdown query (line 215) and the reviews query (line 233).

**Say:**
- "Hi, I'm Aris. I connected the games and reviews to the database and put together queries.sql."
- "The home page shows the top rated games, the most reviewed games and the latest reviews, all calculated in SQL."
- "On the browse page you can search by title, filter by genre and platform, and sort. A game can have several genres, so the genre filter checks the game_genre table."
- "The game page shows the critic score and hours to beat from our data, and the average of our users' ratings with a breakdown by star."
- "Posting a review is an insert, editing it is an update, and deleting it is a delete. Marking a review helpful inserts a vote and clicking again deletes it. You can't vote on your own review, and deleting a review removes its votes through a cascading delete."
- "Top rated ranks games by their average rating, counting only games with at least two reviews."
- "Every query the app runs is in queries.sql, with a comment saying what it does, which Java method runs it and which page uses it. For example, the rating breakdown joins five star values to the reviews with a LEFT JOIN, so stars nobody picked still show up, and uses a window function for the percentages. The reviews query counts each review's helpful votes and checks whether you voted."

### Part 6 – Poojitha: the AI game assistant (~1 min)

**Show:** `/assistant`. Click the example "Best RPGs on PC", then type
"something with guns I can play on my xbox", then "a hockey game". Point at the
"Interpreted by Gemini" line and the genre and platform it picked. (All three were tested with
Gemini and return games.)

**Say:**
- "It's Poojitha again. I built the game assistant with the Gemini API."
- "You type what you want in plain English. We send it to Gemini together with the genres and platforms in our database, and Gemini answers with a genre and a platform as JSON. Here 'guns' became the Shooter genre and 'my xbox' became the Xbox platform."
- "We only accept values that exist in our database, then run our normal search, so the AI never writes or runs SQL. If Gemini isn't available, the assistant falls back to keyword matching."

### Part 7 – Aden: indexes and performance (~1 min)

**Show:** `perf.txt` (the two `CREATE INDEX` statements and the SUMMARY table). Then in MySQL:
```sql
SHOW INDEX FROM review;
EXPLAIN SELECT game_id, AVG(rating), COUNT(*) FROM review GROUP BY game_id;
EXPLAIN SELECT review_id FROM review ORDER BY created_at DESC, review_id DESC LIMIT 6;
```
The first EXPLAIN shows `key: review_game_rating`, `Extra: Using index`. The second shows
`key: review_created`, `rows: 6`, `Backward index scan; Using index`.

**Say:**
- "It's Aden again. We added two indexes on the review table. They're at the end of ddl.sql."
- "The first is on game_id and rating. Each game's average rating and review count shows on almost every page, and the rating breakdown counts ratings per game. Both only need those two columns, so MySQL answers them from the index without reading the review rows. You can see 'Using index' here. It speeds up five queries: browse, top rated, most reviewed, the game page and the rating breakdown."
- "The second is on created_at, for the latest reviews on the home page. Without it MySQL reads and sorts every review to find the newest six. With it, it reads just six index entries."
- "perf.txt lists the queries each index affects, with times before and after. We ran each query 200 times. On our data they got 1.4 to 2.4 times faster. On a test copy with 120,000 reviews, the latest reviews query went from 10.6 milliseconds to 0.1."

### Part 8 – Lior: wrap-up (~30 s)

**Show:** the home page.

**Say:**
- "It's Lior again. To sum up: Gettit has seven pages built from our MySQL database, signup and login with BCrypt, 26 prepared-statement queries including joins and aggregations, two indexes that make our review queries faster, a table with 1,600 rows, and a Gemini-powered assistant. Thanks for watching."
