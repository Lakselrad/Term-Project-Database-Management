Gettit - Video Game Review Site
CSCI 4370/6370 Term Project, Group 1

Team members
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
- First keyword-based version of the game assistant; README.md; renamed the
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
- Submission checklist and demo video script in README.md.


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


DATABASE CONNECTION (JDBC, set in src/main/resources/application.properties)

- Database name: critical_hit
- Username:      root
- Password:      mysqlpass
- URL:           jdbc:mysql://localhost:33306/critical_hit  (MySQL on port 33306)


TEST ACCOUNTS (from data.sql)

  Username        Password
  maya_plays      levelup2026
  jordan_k        controller88
  sam_speedruns   speedrun2026

Every other user in data.sql has the password gettit2026.


HOW TO RUN

1. Start MySQL 8 on port 33306 with root password mysqlpass, e.g. with Docker:
     docker run --name critical-hit-db -e MYSQL_ROOT_PASSWORD=mysqlpass -p 33306:3306 -d mysql:8.4
2. Create the schema and load the data (from the project folder):
     docker exec -i critical-hit-db mysql -uroot -pmysqlpass < ddl.sql
     docker exec -i critical-hit-db mysql -uroot -pmysqlpass critical_hit < data.sql
3. Optional: set a Gemini API key for the game assistant. Without a key the
   assistant uses keyword matching instead.
     export GEMINI_API_KEY="your-key-here"
4. Compile and start:
     mvn clean compile
     mvn spring-boot:run
5. Open http://localhost:8080 and log in with a test account above.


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
