# ScreenLog — Software Testing Assignment Codebase

ScreenLog is a starter codebase for a software-testing assignment. It is a small movie and TV show watchlist application.

The main application is a **single Spring Boot project**: Spring MVC handles HTTP requests, Thymeleaf renders the HTML pages, and browser-side JavaScript supports client-side behavior. A standalone React login form is included only as a fixture for React Testing Library and Snapshot Testing; it is not part of the actual page flow.

All application data is stored in Java collections in memory. There is **no database, JPA, Docker, or external movie API dependency**. Users and watchlist entries disappear when the application is restarted.

## Requirements

- JDK 21 or newer
- Node.js 22 or newer and npm (needed for Jest, React Testing Library, and Cypress)
- Internet access for the first Maven build and `npm install`, so dependencies can be downloaded
- A modern browser for manually inspecting the application; Cypress uses its bundled Electron browser by default

Maven Wrapper scripts are included; a separate Maven installation is not required.

## Run the application

Open a terminal in the project root.

**Windows (CMD or PowerShell):**

```powershell
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**

```bash
./mvnw spring-boot:run
```

Open <http://localhost:8080>. The root path redirects to `/catalog`. To stop the application, press `Ctrl+C` in the terminal running Spring Boot.

## Architecture Testing (Java / ArchUnit)

Run the architecture tests from the project root:

**Windows:**
```cmd
.\mvnw.cmd test
```

**macOS / Linux:**
```bash
./mvnw test
```

The architecture test starter file is located at:

```text
src/test/java/com/example/screenlog/architecture/ArchitectureTest.java
```

Complete the TODO sections to implement the required architecture rules using ArchUnit. After implementing the rules, remove the `@Disabled` annotation from the test class.

The assignment focuses on architecture testing in Java. Java service unit tests are not required.

## JavaScript and React tests

Install dependencies once from the project root:

```bash
npm install
```

Run all Jest tests:

```bash
npm test
```

Run only the plain JavaScript unit tests:

```bash
npm run test:unit
```

Run React Testing Library and Snapshot tests:

```bash
npm run test:react
```

JavaScript test starter files are under `js-tests/`. Jest `test.todo()` entries are placeholders, not completed tests. For Snapshot Testing, write the test and generate the initial snapshot through Jest; do not copy a pre-generated snapshot from another source.

The React component under test is `js/react/LoginForm.jsx`.

## Cypress E2E test

1. Start the Spring Boot application in a first terminal using the command in the Run section.
2. Keep that terminal running.
3. Open a second terminal, change to the project root, and run:

```bash
npm run test:e2e
```

To open Cypress interactively:

```bash
npm run test:e2e:open
```

Cypress expects the application at `http://localhost:8080`. The E2E starter spec is `cypress/e2e/screenlog.cy.js`; implement the TODO scenario there. Keep `cypress/support/e2e.js` in place because Cypress loads it before the specs.

## Application workflow

1. Open `/register` and create an account.
2. Browse or search the catalog.
3. Use **Quick view** to load title details asynchronously from `/api/titles/{id}`.
4. Add titles to **My watchlist**.
5. Change a title's status (Plan to watch / Watching / Completed / Dropped).
6. Log out and log back in.

The catalog is seeded with fourteen sample titles (ten movies and four TV shows). No external movie service is called.

## Project structure

```text
src/main/java/com/example/screenlog/
  domain/model/       Domain records and enums
  repository/         Repository interfaces + in-memory implementations
  service/            Authentication, catalog, and watchlist logic
  web/controller/     Thymeleaf MVC controllers + one JSON API controller

src/main/resources/
  templates/          Thymeleaf pages
  static/css/         Application stylesheet
  static/js/          Browser-side JavaScript

js/react/
  LoginForm.jsx       Standalone React component for testing practice

js-tests/
  unit/               Jest unit-test starter files
  react/              React component and Snapshot test starter files

cypress/
  e2e/                Cypress E2E starter spec
  support/            Cypress support file (keep this directory/file)

src/test/java/        JUnit and ArchUnit starter files
```

## Notes

- This is an educational testing fixture, not a production-ready authentication system.
- Passwords are hashed with the JDK PBKDF2 implementation before being stored in memory.
- There is no password reset, email verification, full authorization framework, or persistent account store.
- Session state and all collections are local to the running application process.
- The browser page uses Thymeleaf, not React. React is kept separate so students can practice component and snapshot testing without adding a separate frontend build system to the main application.
