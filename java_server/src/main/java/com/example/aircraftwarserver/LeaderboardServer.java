package com.example.aircraftwarserver;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class LeaderboardServer implements AutoCloseable {
    private final HttpServer server;
    private final ExecutorService workers = Executors.newFixedThreadPool(4);
    private final LeaderboardDao dao;

    LeaderboardServer(int port, LeaderboardDao dao) throws IOException {
        this.dao = dao;
        server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 32);
        server.setExecutor(workers);
        server.createContext("/health", request -> {
            try {
                if (!request.getRequestURI().getPath().equals("/health")) {
                    error(request, 404, "Not found");
                } else if (!request.getRequestMethod().equals("GET")) {
                    methodNotAllowed(request, "GET");
                } else {
                    respond(request, 200, Map.of("status", "ok"));
                }
            } finally {
                request.close();
            }
        });
        server.createContext("/api/leaderboard", this::leaderboard);
    }

    void start() {
        server.start();
    }

    private void leaderboard(HttpExchange request) throws IOException {
        try {
            try {
                if (!request.getRequestURI().getPath().equals("/api/leaderboard")) {
                    error(request, 404, "Not found");
                    return;
                }
                switch (request.getRequestMethod()) {
                    case "GET":
                        list(request);
                        break;
                    case "POST":
                        insert(request);
                        break;
                    default:
                        methodNotAllowed(request, "GET, POST");
                }
            } catch (IllegalArgumentException e) {
                error(request, 400, "Invalid request");
            } catch (SQLException e) {
                System.err.println("SQLite error: " + e.getMessage());
                error(request, 500, "Database error");
            }
        } finally {
            request.close();
        }
    }

    private void list(HttpExchange request) throws IOException, SQLException {
        Map<String, String> parameters = new HashMap<>();
        String query = request.getRequestURI().getRawQuery();
        if (query != null && !query.isEmpty()) {
            for (String parameter : query.split("&")) {
                String[] pair = parameter.split("=", 2);
                if (pair.length != 2) {
                    throw new IllegalArgumentException("Invalid query");
                }
                parameters.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
            }
        }

        String difficulty = parameters.getOrDefault("difficulty", "MEDIUM");
        int limit = Integer.parseInt(parameters.getOrDefault("limit", "20"));
        if (!Message.validDifficulty(difficulty) || limit < 1 || limit > 100) {
            error(request, 400, "Invalid difficulty or limit");
            return;
        }
        respond(request, 200, dao.list(difficulty, limit));
    }

    private void insert(HttpExchange request) throws IOException, SQLException {
        byte[] body = request.getRequestBody().readNBytes(4097);
        if (body.length > 4096) {
            error(request, 413, "Request too large");
            return;
        }
        Map<String, Object> entry = JsonUtil.parseObject(new String(body, StandardCharsets.UTF_8));
        String name = Message.string(entry, "name").strip();
        int score = Message.score(entry);
        String difficulty = Message.string(entry, "difficulty");
        if (!Message.validName(name) || score < 0 || !Message.validDifficulty(difficulty)) {
            error(request, 400, "Invalid name, score or difficulty");
            return;
        }

        dao.insert(name, score, difficulty);
        respond(request, 201, Map.of("status", "created"));
    }

    private static void methodNotAllowed(HttpExchange request, String allow) throws IOException {
        request.getResponseHeaders().set("Allow", allow);
        error(request, 405, "Method not allowed");
    }

    private static void error(HttpExchange request, int status, String message) throws IOException {
        respond(request, status, Map.of("error", message));
    }

    private static void respond(HttpExchange request, int status, Object body) throws IOException {
        byte[] bytes = JsonUtil.stringify(body).getBytes(StandardCharsets.UTF_8);
        request.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        request.sendResponseHeaders(status, bytes.length);
        request.getResponseBody().write(bytes);
    }

    @Override
    public void close() {
        server.stop(1);
        workers.shutdownNow();
    }
}

