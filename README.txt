# Gettit – Video Game Review Site

Spring Boot + Mustache front-end template for the CSCI 4370/6370 term project.

> **Status:** games, reviews, accounts and libraries all come from MySQL through JDBC,
> using the schema in `ddl.sql`.

## Run it

```bash
mvn spring-boot:run
```

The MySQL database must be running with the tables and data loaded (connection settings are in
`application.properties`). Then open http://localhost:8080 and log in with one of the
demo accounts from `data.sql`.

## Pages

| URL | Page | What it shows |
| --- | --- | --- |
| `/login`, `/register`, `/logout` | Auth | Sign in / sign up (BCrypt-hashed passwords) |
| `/` | Home | Top rated games, latest reviews, most reviewed |
| `/games` | Browse | Search + filter by genre/platform + sort, 24 games per page |
| `/games/{id}` | Game details | Info, average score, rating breakdown, reviews, write/edit review, add to library |
| `/top` | Top rated | Leaderboard by average rating, filter by genre |
| `/library` | My library | Your games by status (Playing / Completed / Wishlist / Dropped) |
| `/users/{username}` | Profile | User stats, library preview, all their reviews |
| `/assistant` | Game assistant | Natural language search (placeholder for an AI integration) |

User actions (these will map to INSERT / UPDATE / DELETE queries later):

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
└── static/                      css/styles.css, js/main.js
```

## Connecting the database

1. Done: the MySQL + JDBC dependencies in `pom.xml` and the `spring.datasource.*`
   lines in `application.properties` are enabled.
2. Done: `GameService`, `UserService` and `LibraryService` use `DataSource` and prepared statements.
3. Done: `MockDataStore.java` is deleted.
4. Add any new queries to `queries.sql`.

## Notes for the team

- Mustache can't compare values, so things like the "selected" dropdown option are
  computed in Java (see `models/Option.java`).
- Missing or null template variables render as empty text (configured in `MustacheConfig`).
- Cover art: save an image as `src/main/resources/static/images/covers/<gameId>.jpg`
  (the id is the number in the game's URL, e.g. `/games/8`), then restart the app.
  Games without an image keep the generated gradient + initials.


# Team Tasks

## Completed: Teammate 1 - Lior

The app skeleton and front end. It currently runs on temporary in-memory data (`MockDataStore.java`), with no MySQL yet.

- [x] Spring Boot + Maven project setup with Mustache templates
- [x] Pages: home, browse, game details, top rated, library, profile, game assistant, login, register, error
- [x] Shared page fragments (navbar, footer, game cards, review cards, messages)
- [x] Styling (`styles.css`) and small page interactions (`main.js`)
- [x] Controllers, models and placeholder services for the pages
- [x] Search, genre/platform filters and sorting (on mock data)
- [x] Post, edit and delete reviews, rating breakdown, helpful votes (on mock data)
- [x] Library statuses and profile stats (on mock data)
- [x] Signup/login with BCrypt hashing and login-required pages (accounts not saved to a database)
- [x] Keyword-based placeholder for the AI game assistant
- [x] Mock data: 20 games, 8 demo users, sample reviews and libraries
- [x] `README.md` with run instructions

Run with `mvn spring-boot:run`, then open http://localhost:8080.

## Remaining work


The final schema is `ddl.sql` (based on the PlayMyData dataset). It differs from the first draft:
there is no `company` table, genres go through `game_genre` (a game can have several),
and `game` has `summary` / `rating` / `hours_*` instead of `release_year` / `description`.
`GameService` now matches it: search is by title only, the "Newest release" sort is replaced by
"Critic score" (`game.rating`), game pages show the critic score and hours to beat, and the
assistant no longer filters by release year.

### Poojitha: Design + AI

- [ ] `prelim.pdf`: title, problem, solution, user interfaces, preliminary ER diagram, technologies
- [ ] `db_design.pdf`: ER model, resulting tables, functional dependencies, normalization to BCNF/3NF, comparison of both table sets
- [ ] `ddl.sql`
- [ ] Gemini integration in `AssistantService.java`

### Aden: Data + performance 

- [ ] Docker MySQL setup
- [ ] Load the games dataset
- [ ] Generate users (BCrypt-hashed passwords), reviews, votes and library entries; at least one table over 1000 rows
- [ ] `data.sql` and `datasource.txt`
- [ ] At least 2 indexes, with before and after timings in `perf.txt`

### Liam: Accounts + library 

- [x] Enable MySQL and JDBC in `pom.xml` and `application.properties` (done with Aris's `GameService` work)
- [x] Connect `UserService.java` and `LibraryService.java` using prepared statements
- [x] Profile queries, including favorite genre in SQL (`ProfileController.java`)
- [x] Remove the `MockDataStore.DEMO_PASSWORD` reference in `LoginController.java`
- [x] Delete `MockDataStore.java` after all services are connected
- [x] `security.txt`
- [x] Account and library queries added to `queries.sql`

### Aris: Games + reviews 

- [x] Connect `GameService.java` using prepared statements
- [x] Search, filters, top rated and rating breakdown in SQL
- [x] Post, edit, delete and helpful votes
- [x] Update `Review.java` to take the helpful count and "marked" flag from SQL
- [x] Pagination on the browse page
- [x] Assemble `queries.sql` (games + reviews done; add the account/library/profile and assistant queries when those are connected)
- [x] Update `GameService.java` and `queries.sql` to the final `ddl.sql` schema

### Order

1. Person 1 drafts `ddl.sql`.
2. Person 3 pushes the JDBC setup.
3. Person 2 loads a small sample, then the full data.
4. Persons 3 and 4 connect their services.
5. Person 2 times the indexes. Person 1 connects Gemini after search works.

# AI Disclosure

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