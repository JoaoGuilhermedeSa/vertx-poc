package com.example.handler;

import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import io.vertx.redis.client.RedisAPI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Map;

public class RedisHandler {

    private static final Logger logger = LoggerFactory.getLogger(RedisHandler.class);
    private final RedisAPI redisApi;
    private final Map<String, JsonObject> users;

    public RedisHandler(RedisAPI redisApi, Map<String, JsonObject> users) {
        this.redisApi = redisApi;
        this.users = users;
    }

    public void redisSet(RoutingContext ctx) {
        if (redisApi == null) {
            ctx.response()
                .setStatusCode(503)
                .end(new JsonObject()
                    .put("error", "Redis not available")
                    .encodePrettily());
            return;
        }

        String key = ctx.pathParam("key");
        String value = ctx.pathParam("value");

        redisApi.set(Arrays.asList(key, value))
            .onComplete(ar -> {
                if (ar.succeeded()) {
                    ctx.response()
                        .putHeader("content-type", "application/json")
                        .end(new JsonObject()
                            .put("success", true)
                            .put("message", "Key set successfully")
                            .put("key", key)
                            .put("value", value)
                            .encodePrettily());
                } else {
                    ctx.response()
                        .setStatusCode(500)
                        .end(new JsonObject()
                            .put("error", ar.cause().getMessage())
                            .encodePrettily());
                }
            });
    }

    public void redisGet(RoutingContext ctx) {
        if (redisApi == null) {
            ctx.response()
                .setStatusCode(503)
                .end(new JsonObject()
                    .put("error", "Redis not available")
                    .encodePrettily());
            return;
        }

        String key = ctx.pathParam("key");

        redisApi.get(key)
            .onComplete(ar -> {
                if (ar.succeeded()) {
                    String value = ar.result() != null ? ar.result().toString() : null;
                    ctx.response()
                        .putHeader("content-type", "application/json")
                        .end(new JsonObject()
                            .put("key", key)
                            .put("value", value)
                            .put("found", value != null)
                            .encodePrettily());
                } else {
                    ctx.response()
                        .setStatusCode(500)
                        .end(new JsonObject()
                            .put("error", ar.cause().getMessage())
                            .encodePrettily());
                }
            });
    }

    public void cacheUserExample(RoutingContext ctx) {
        if (redisApi == null) {
            ctx.response()
                .setStatusCode(503)
                .end(new JsonObject()
                    .put("error", "Redis not available")
                    .encodePrettily());
            return;
        }

        String userId = ctx.pathParam("userId");
        String cacheKey = "user:" + userId;

        // Try to get from cache first
        redisApi.get(cacheKey)
            .onComplete(ar -> {
                if (ar.succeeded()) {
                    if (ar.result() != null) {
                        // Cache hit
                        logger.info("Cache HIT for user {}", userId);
                        ctx.response()
                            .putHeader("content-type", "application/json")
                            .putHeader("X-Cache", "HIT")
                            .end(ar.result().toString());
                    } else {
                        // Cache miss - get from "database" and cache it
                        logger.info("Cache MISS for user {}", userId);
                        JsonObject user = users.get(userId);

                        if (user != null) {
                            String userJson = user.encode();
                            // Cache for 60 seconds
                            redisApi.setex(cacheKey, "60", userJson)
                                .onSuccess(v -> logger.info("User {} cached", userId))
                                .onFailure(err -> logger.error("Failed to cache user", err));

                            ctx.response()
                                .putHeader("content-type", "application/json")
                                .putHeader("X-Cache", "MISS")
                                .end(userJson);
                        } else {
                            ctx.response()
                                .setStatusCode(404)
                                .end(new JsonObject()
                                    .put("error", "User not found")
                                    .encodePrettily());
                        }
                    }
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
