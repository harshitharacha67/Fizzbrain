# Fizzbrain
Timed student quizzes. Spring Boot, Thymeleaf, Spring Security, H2.

Run (JDK 17+, Maven): `mvn spring-boot:run`, then open http://localhost:8080

Deploy: push to GitHub, create a Render web service from the repo with the Docker runtime.
H2 saves to local disk, so accounts and scores are lost when a host without persistent storage restarts.

Questions live in `src/main/resources/questions.txt`.
Not yet built: admin panel, AI generation and analysis, bookmarks, multiplayer.
