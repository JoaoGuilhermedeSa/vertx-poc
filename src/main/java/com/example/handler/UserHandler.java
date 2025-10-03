package com.example.handler;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;

import java.util.Map;

public class UserHandler {

    private final Map<String, JsonObject> users;

    public UserHandler(Map<String, JsonObject> users) {
        this.users = users;
    }

    public void listUsers(RoutingContext ctx) {
        JsonArray result = new JsonArray();
        users.values().forEach(result::add);

        ctx.response()
            .putHeader("content-type", "application/json")
            .end(result.encodePrettily());
    }

    public void getUser(RoutingContext ctx) {
        String id = ctx.pathParam("id");
        JsonObject user = users.get(id);

        if (user != null) {
            ctx.response()
                .putHeader("content-type", "application/json")
                .end(user.encodePrettily());
        } else {
            ctx.response()
                .setStatusCode(404)
                .end(new JsonObject()
                    .put("error", "User not found")
                    .encodePrettily());
        }
    }

    public void createUser(RoutingContext ctx) {
        JsonObject newUser = ctx.body().asJsonObject();
        String id = String.valueOf(users.size() + 1);

        newUser.put("id", id);
        users.put(id, newUser);

        ctx.response()
            .setStatusCode(201)
            .putHeader("content-type", "application/json")
            .end(newUser.encodePrettily());
    }

    public void updateUser(RoutingContext ctx) {
        String id = ctx.pathParam("id");

        if (!users.containsKey(id)) {
            ctx.response()
                .setStatusCode(404)
                .end(new JsonObject()
                    .put("error", "User not found")
                    .encodePrettily());
            return;
        }

        JsonObject updatedUser = ctx.body().asJsonObject();
        updatedUser.put("id", id);
        users.put(id, updatedUser);

        ctx.response()
            .putHeader("content-type", "application/json")
            .end(updatedUser.encodePrettily());
    }

    public void deleteUser(RoutingContext ctx) {
        String id = ctx.pathParam("id");
        JsonObject removed = users.remove(id);

        if (removed != null) {
            ctx.response()
                .setStatusCode(204)
                .end();
        } else {
            ctx.response()
                .setStatusCode(404)
                .end(new JsonObject()
                    .put("error", "User not found")
                    .encodePrettily());
        }
    }
}
