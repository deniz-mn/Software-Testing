# CA6 · To-do list testing

The [course application](https://github.com/UT-SWT/F05-CA6/tree/c30de26f217968ed51a792334145a43cbe6d95e0) serves a Persian to-do list and a JSON API from one Spring Boot process. Restarting the process clears its in-memory tasks.

Run the commands below from `CA6` with JDK 17 or 21. The Maven wrapper downloads Maven and dependencies on first use. On Windows, use `.\mvnw.cmd` in place of `./mvnw`.

## API tests with Postman

1. Start the server with `./mvnw spring-boot:run`. Wait for `Started TodoApplication`. The app is available at <http://localhost:8080>.
2. Import [Todo.postman_collection.json](Postman/Todo.postman_collection.json) into Postman.
3. Choose **Run collection** and run all three requests in order. Each request includes the corresponding post-response script below. No environment or manual ID entry is needed.

| Request | Expected result | Script |
| --- | --- | --- |
| `POST /tasks` with a padded title | `201`, a positive integer ID and the trimmed title | [Create](Postman/01-create-task.js) |
| `GET /tasks` | `200`, a JSON array containing the new task exactly once by ID | [List](Postman/02-list-tasks.js) |
| `POST /tasks` with `{}` | `400` and `{"error":"Title is required"}` | [Missing title](Postman/03-missing-title.js) |

The create script saves the returned task in the collection variable `createdTask`. The list check uses its ID because duplicate titles are valid. Each successful run adds one task. Refresh the browser to see it.

With Node.js and npm installed, the same collection can be run from a second terminal without the Postman desktop app.

```sh
npx --yes newman@6 run Postman/Todo.postman_collection.json
```

## UI tests with Selenium and JUnit 5

Install Google Chrome and run the following command. Selenium Manager may need network access to obtain a matching ChromeDriver on first use.

```sh
./mvnw test
```

[TaskUiTest](src/test/java/todo/TaskUiTest.java) starts a separate Spring Boot server on a free port, so it can run independently of Postman. Chrome runs headlessly by default. To watch the actions, use `./mvnw -Dheadless=false test`.

- **Create** enters a unique Persian title, clicks the add button, checks the visible text and cleared input, then reloads and verifies the same task by ID.
- **Delete** adds two tasks with identical titles and clicks delete on the second row. It checks that only that row disappears. After reloading, it waits for the retained row before checking the deleted ID, so an empty page during loading cannot produce a false pass.

Each test opens a fresh browser and quits it in `@AfterEach`. Maven writes the JUnit results to `target/surefire-reports/`.
