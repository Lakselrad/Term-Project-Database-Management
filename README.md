# Critical Hit – Video Game Review Site

Spring Boot + Mustache front-end template for the CSCI 4370/6370 term project.

> **Status:** games and reviews come from MySQL (`GameService.java`). Accounts and
> libraries still come from the in-memory fake data store (`MockDataStore.java`), which
> resets every time the app restarts, until `UserService` and `LibraryService` are connected.

## Run it

```bash
mvn spring-boot:run
```

The MySQL database must be running with the tables and data loaded (connection settings are in
`application.properties`). Then open http://localhost:8080. Demo logins: `alex`, `jordan`, `sam` (and `taylor`, `riley`,
`casey`, `morgan`, `jamie`). The password for all of them is `password123`.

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
│   └── MockDataStore.java       <-- TEMPORARY fake data, delete when the DB is connected
└── utility/Format.java          stars, colors, redirects with messages
src/main/resources/
├── templates/                   *_page.mustache + fragments/
└── static/                      css/styles.css, js/main.js
```

## Connecting the database

1. Done: the MySQL + JDBC dependencies in `pom.xml` and the `spring.datasource.*`
   lines in `application.properties` are enabled.
2. Done for `GameService`. For `LibraryService` and `UserService`, inject `DataSource` the same way
   and replace each method body with a prepared statement. The method names and return
   types are already what the controllers and templates expect, so those should not need changes.
3. Delete `MockDataStore.java`.
4. Add the new queries to `queries.sql`.

## Notes for the team

- Mustache can't compare values, so things like the "selected" dropdown option are
  computed in Java (see `models/Option.java`).
- Missing or null template variables render as empty text (configured in `MustacheConfig`).
- Cover art is a generated gradient + initials. To use real images, add an image URL
  to `Game` and swap the `.cover` markup in `fragments/game_card.mustache`.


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


Starting point for the tables (not final):

- `user` (user_id, username, password_hash, display_name, bio, joined_on)
- `company` (company_id, name), used for developer and publisher
- `genre` (genre_id, name)
- `platform` (platform_id, name)
- `game` (game_id, title, release_year, description, genre_id, developer_id, publisher_id)
- `game_platform` (game_id, platform_id)
- `review` (review_id, user_id, game_id, rating, title, body, created_at, edited), unique on (user_id, game_id)
- `helpful_vote` (review_id, user_id)
- `library_entry` (user_id, game_id, status, added_on)

### Poojitha: Design + AI

- [ ] `prelim.pdf`: title, problem, solution, user interfaces, preliminary ER diagram, technologies
- [ ] `db_design.pdf`: ER model, resulting tables, functional dependencies, normalization to BCNF/3NF, comparison of both table sets
- [ ] `ddl.sql`
- [ ] Gemini integration in `AssistantService.java`

### Liam: Data + performance 

- [ ] Docker MySQL setup
- [ ] Load the games dataset
- [ ] Generate users (BCrypt-hashed passwords), reviews, votes and library entries; at least one table over 1000 rows
- [ ] `data.sql` and `datasource.txt`
- [ ] At least 2 indexes, with before and after timings in `perf.txt`

### Aden: Accounts + library 

- [x] Enable MySQL and JDBC in `pom.xml` and `application.properties` (done with Aris's `GameService` work)
- [ ] Connect `UserService.java` and `LibraryService.java` using prepared statements
- [ ] Profile queries, including favorite genre in SQL (`ProfileController.java`)
- [ ] Remove the `MockDataStore.DEMO_PASSWORD` reference in `LoginController.java`
- [ ] Delete `MockDataStore.java` after all services are connected
- [ ] `security.txt`

### Aris: Games + reviews 

- [x] Connect `GameService.java` using prepared statements
- [x] Search, filters, top rated and rating breakdown in SQL
- [x] Post, edit, delete and helpful votes
- [x] Update `Review.java` to take the helpful count and "marked" flag from SQL
- [x] Pagination on the browse page
- [x] Assemble `queries.sql` (games + reviews done; add the account/library/profile and assistant queries when those are connected)

### Order

1. Person 1 drafts `ddl.sql`.
2. Person 3 pushes the JDBC setup.
3. Person 2 loads a small sample, then the full data.
4. Persons 3 and 4 connect their services.
5. Person 2 times the indexes. Person 1 connects Gemini after search works.









