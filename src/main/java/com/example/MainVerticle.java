package com.example;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.http.HttpServer;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import io.vertx.redis.client.Redis;
import io.vertx.redis.client.RedisAPI;
import io.vertx.redis.client.RedisOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.example.handler.RedisHandler;
import com.example.handler.UserHandler;
import com.example.handler.WebSocketHandler;

import java.util.HashMap;
import java.util.Map;

/**
 * Main Verticle demonstrating Vert.x features
 * Including REST API, WebSocket, Redis integration
 */
public class MainVerticle extends AbstractVerticle {

    private static final Logger logger = LoggerFactory.getLogger(MainVerticle.class);

    // Simulating in-memory database
    private final Map<String, JsonObject> users = new HashMap<>();

    // Redis client
    private RedisAPI redisApi;

    @Override
    public void start(Promise<Void> startPromise) {
        // Initialize sample data
        initializeData();

        // Initialize Redis connection
        initializeRedis().onComplete(redisAr -> {
            if (redisAr.succeeded()) {
                logger.info("Redis connected successfully");
            } else {
                logger.warn("Redis connection failed: {}", redisAr.cause().getMessage());
            }

            // Create HTTP router
            Router router = Router.router(vertx);

            // Handler for JSON body parsing
            router.route().handler(BodyHandler.create());

            // Configure routes
            configureRoutes(router);

            // Create and start HTTP server
            HttpServer server = vertx.createHttpServer();

            // WebSocket handler
            WebSocketHandler webSocketHandler = new WebSocketHandler();
            server.webSocketHandler(webSocketHandler::handleWebSocket);

            server.requestHandler(router)
                .listen(8080)
                .onComplete(httpAr -> {
                    if (httpAr.succeeded()) {
                        logger.info("HTTP Server started on port 8080");
                        startPromise.complete();
                    } else {
                        logger.error("Failed to start server", httpAr.cause());
                        startPromise.fail(httpAr.cause());
                    }
                });
        });
    }

    private Future<Void> initializeRedis() {

        RedisOptions options = new RedisOptions()
            .setConnectionString("redis://localhost:6379");

        return Redis.createClient(vertx, options)
            .connect()
            .onSuccess(conn -> {
                redisApi = RedisAPI.api(conn);
                logger.info("Redis connected successfully");
            })
            .onFailure(err -> {
                logger.warn("Redis not available, continuing without it");
            }).mapEmpty();
    }

    private void initializeData() {
        users.put("1", new JsonObject()
            .put("id", "1")
            .put("name", "John Silva")
            .put("email", "john@example.com")
            .put("age", 30));

        users.put("2", new JsonObject()
            .put("id", "2")
            .put("name", "Mary Santos")
            .put("email", "mary@example.com")
            .put("age", 25));
    }

    private void configureRoutes(Router router) {
        UserHandler userHandler = new UserHandler(users);
        RedisHandler redisHandler = new RedisHandler(redisApi, users);
        WebSocketHandler webSocketHandler = new WebSocketHandler();

        // Root route
        router.get("/").handler(this::handleRoot);

        // REST API for users
        router.get("/api/users").handler(userHandler::listUsers);
        router.get("/api/users/:id").handler(userHandler::getUser);
        router.post("/api/users").handler(userHandler::createUser);
        router.put("/api/users/:id").handler(userHandler::updateUser);
        router.delete("/api/users/:id").handler(userHandler::deleteUser);

        // Async operation example
        router.get("/api/async").handler(this::asyncExample);

        // Event Bus example
        router.get("/api/eventbus").handler(this::eventBusExample);

        // Redis routes
        router.get("/api/redis/set/:key/:value").handler(redisHandler::redisSet);
        router.get("/api/redis/get/:key").handler(redisHandler::redisGet);
        router.get("/api/redis/cache/:userId").handler(redisHandler::cacheUserExample);

        // WebSocket test page
        router.get("/websocket").handler(webSocketHandler::websocketPage);
    }

    private void handleRoot(RoutingContext ctx) {
        ctx.response()
            .putHeader("content-type", "text/html; charset=utf-8")
            .end("""
                <html>
                <head><title>Vert.x Demo</title></head>
                <body>
                    <h1>Welcome to Vert.x!</h1>
                    <h2>Available Routes:</h2>
                    <h3>REST API:</h3>
                    <ul>
                        <li><a href="/api/users">GET /api/users</a> - List all users</li>
                        <li>GET /api/users/:id - Get user by ID</li>
                        <li>POST /api/users - Create new user</li>
                        <li>PUT /api/users/:id - Update user</li>
                        <li>DELETE /api/users/:id - Delete user</li>
                        <li><a href="/api/async">GET /api/async</a> - Async example</li>
                        <li><a href="/api/eventbus">GET /api/eventbus</a> - Event Bus example</li>
                    </ul>
                    <h3>Redis Examples:</h3>
                    <ul>
                        <li><a href="/api/redis/set/mykey/myvalue">GET /api/redis/set/:key/:value</a> - Set Redis key</li>
                        <li><a href="/api/redis/get/mykey">GET /api/redis/get/:key</a> - Get Redis key</li>
                        <li><a href="/api/redis/cache/1">GET /api/redis/cache/:userId</a> - Cache user example</li>
                    </ul>
                    <h3>WebSocket:</h3>
                    <ul>
                        <li><a href="/websocket">WebSocket Chat Demo</a></li>
                    </ul>
                </body>
                </html>
                """);
    }

    private void asyncExample(RoutingContext ctx) {
        // Simulates async operation (e.g., database query)
        vertx.setTimer(2000, id -> {
            JsonObject result = new JsonObject()
                .put("message", "Async operation completed!")
                .put("timestamp", System.currentTimeMillis());

            ctx.response()
                .putHeader("content-type", "application/json")
                .end(result.encodePrettily());
        });
    }

    private void eventBusExample(RoutingContext ctx) {
        // Register a consumer (if not already exists)
        vertx.eventBus().consumer("example.channel", message -> {
            logger.info("Message received on Event Bus: {}", message.body());
            message.reply(new JsonObject()
                .put("response", "Processed successfully!")
                .put("original", message.body()));
        });

        // Send message through Event Bus
        JsonObject message = new JsonObject()
            .put("action", "process")
            .put("data", "Event Bus example");

        vertx.eventBus()
            .<JsonObject>request("example.channel", message)
            .onComplete(ar -> {
                if (ar.succeeded()) {
                    ctx.response()
                        .putHeader("content-type", "application/json")
                        .end(ar.result().body().encodePrettily());
                } else {
                    ctx.response()
                        .setStatusCode(500)
                        .end(new JsonObject()
                            .put("error", ar.cause().getMessage())
                            .encodePrettily());
                }
            });
    }
}