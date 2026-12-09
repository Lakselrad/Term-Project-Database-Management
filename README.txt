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
- First keyword-based version of the game assistant; the first README; renamed the app to Gettit.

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