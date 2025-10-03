# Vert.x Proof of Concept

This project is a proof of concept demonstrating various features of the Vert.x framework.

## Technologies Used

*   **Java:** 17
*   **Vert.x:** 4.5.7
*   **Maven:** For dependency management and building
*   **Redis:** For caching and data storage examples
*   **SLF4J with Logback:** For logging

## Available Routes

### REST API

*   `GET /`: Displays a welcome page with a list of available routes.
*   `GET /api/users`: Lists all users.
*   `GET /api/users/:id`: Retrieves a user by their ID.
*   `POST /api/users`: Creates a new user.
*   `PUT /api/users/:id`: Updates an existing user.
*   `DELETE /api/users/:id`: Deletes a user.
*   `GET /api/async`: Demonstrates an asynchronous operation.
*   `GET /api/eventbus`: Shows an example of using the Vert.x event bus.

### Redis Routes

*   `GET /api/redis/set/:key/:value`: Sets a key-value pair in Redis.
*   `GET /api/redis/get/:key`: Retrieves the value for a given key from Redis.
*   `GET /api/redis/cache/:userId`: Demonstrates caching a user's data in Redis.

### WebSocket

*   `GET /websocket`: Provides a simple web page for a WebSocket chat demonstration.
*   `WS /ws`: The WebSocket endpoint for communication.

## How to Run the Application

### Prerequisites

*   Java 17 or higher
*   Maven
*   Redis server running on `localhost:6379`

### Running with Maven

You can run the application directly using the Vert.x Maven plugin:

```bash
mvn compile exec:java -Dexec.mainClass="io.vertx.core.Launcher" -Dexec.args="run com.exemplo.MainVerticle"
```

### Building and Running the Fat Jar

1.  Package the application into a fat JAR:

    ```bash
    mvn package
    ```

2.  Run the application from the generated JAR:

    ```bash
    java -jar target/vertx-poc-1.0.0-fat.jar
    ```

Once the application is running, you can access it at `http://localhost:8080`.
