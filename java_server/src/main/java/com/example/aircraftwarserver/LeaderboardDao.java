package com.example.aircraftwarserver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class LeaderboardDao {
    private final String url;

    LeaderboardDao(Path file) throws IOException, SQLException {
        Path absolute = file.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        url = "jdbc:sqlite:" + absolute;
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS leaderboard ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, player_name TEXT NOT NULL, "
                    + "score INTEGER NOT NULL, difficulty TEXT NOT NULL, "
                    + "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)");
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS leaderboard_rank "
                    + "ON leaderboard(difficulty, score DESC, id)");
        }
    }

    synchronized void insert(String name, int score, String difficulty) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement query = connection.prepareStatement(
                     "INSERT INTO leaderboard(player_name, score, difficulty) VALUES (?, ?, ?)")) {
            query.setString(1, name);
            query.setInt(2, score);
            query.setString(3, difficulty);
            query.executeUpdate();
        }
    }

    synchronized List<Map<String, Object>> list(String difficulty, int limit) throws SQLException {
        List<Map<String, Object>> entries = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement query = connection.prepareStatement(
                     "SELECT id, player_name, score, difficulty, created_at FROM leaderboard "
                             + "WHERE difficulty = ? ORDER BY score DESC, id LIMIT ?")) {
            query.setString(1, difficulty);
            query.setInt(2, limit);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("id", rows.getLong("id"));
                    entry.put("name", rows.getString("player_name"));
                    entry.put("score", rows.getInt("score"));
                    entry.put("difficulty", rows.getString("difficulty"));
                    entry.put("createdAt", rows.getString("created_at"));
                    entries.add(entry);
                }
            }
        }
        return entries;
    }
}
