package com.example.aircraftwarserver;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

final class Room {
    final String id;
    final List<ClientSession> players = new ArrayList<>(2);
    String matchId;

    Room(String id) {
        this.id = id;
    }

    void broadcastWaiting() {
        for (ClientSession player : players) {
            player.send(Message.of("ROOM_STATE", "roomId", id, "players", players.size(),
                    "isHost", player == players.get(0), "status", "WAITING"));
        }
    }

    void start(ClientSession sender, String difficulty) {
        if (sender != players.get(0)) {
            sender.error("NOT_HOST", "只有房主可以开局", false);
        } else if (matchId != null) {
            sender.error("MATCH_ALREADY_STARTED", "对局已开始", false);
        } else if (!Message.validDifficulty(difficulty)) {
            sender.error("INVALID_DIFFICULTY", "难度参数非法", false);
        } else if (players.size() != 2 || players.stream().anyMatch(player -> !player.isOnline())) {
            sender.error("NOT_ENOUGH_PLAYERS", "需要两名在线玩家", false);
        } else {
            matchId = UUID.randomUUID().toString();
            int seed = ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE);
            for (ClientSession player : players) {
                player.score = 0;
                player.alive = true;
                player.send(Message.of("START", "matchId", matchId, "playerId", player.playerId,
                        "difficulty", difficulty, "seed", seed));
            }
        }
    }

    void update(ClientSession sender, Map<String, Object> message) {
        int score = Message.score(message);
        Boolean alive = Message.bool(message, "alive");
        if (matchId == null || !matchId.equals(Message.string(message, "matchId"))
                || score < sender.score || alive == null || !sender.alive) {
            sender.error("INVALID_MESSAGE", "对局、分数或存活状态无效", false);
            return;
        }

        sender.score = score;
        sender.alive = alive;
        ClientSession opponent = players.get(sender == players.get(0) ? 1 : 0);
        opponent.send(Message.of("OPPONENT_STATE", "matchId", matchId, "playerId", sender.playerId,
                "score", score, "alive", alive));

        if (!sender.alive && !opponent.alive) {
            result(sender, opponent);
            result(opponent, sender);
            matchId = null;
            broadcastWaiting();
        }
    }

    private void result(ClientSession player, ClientSession opponent) {
        int comparison = Integer.compare(player.score, opponent.score);
        String result = comparison == 0 ? "DRAW" : comparison > 0 ? "WIN" : "LOSE";
        player.send(Message.of("MATCH_RESULT", "matchId", matchId, "yourScore", player.score,
                "opponentScore", opponent.score, "result", result));
    }
}
