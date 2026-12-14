package com.example.aircraftwarserver;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class RoomManager {
    private final ConcurrentHashMap<String, Room> rooms = new ConcurrentHashMap<>();

    // Serialize room transitions. send() only enqueues and never writes to a socket.
    synchronized boolean handle(ClientSession player, Map<String, Object> message) {
        String type = Message.string(message, "type");
        switch (type) {
            case "PONG":
                player.pong();
                return true;
            case "JOIN":
                return join(player, message);
            case "START_REQUEST":
            case "PLAYER_STATE":
                if (player.room == null) {
                    player.error("ROOM_NOT_FOUND", "请先加入房间", false);
                } else if (type.equals("START_REQUEST")) {
                    player.room.start(player, Message.string(message, "difficulty"));
                } else {
                    player.room.update(player, message);
                }
                return true;
            default:
                player.error("INVALID_MESSAGE", "未知消息类型", false);
                return true;
        }
    }

    private boolean join(ClientSession player, Map<String, Object> message) {
        String id = Message.string(message, "roomId").strip();
        String name = Message.string(message, "name").strip();
        if (player.room != null || id.isEmpty() || id.length() > 64
                || id.chars().anyMatch(Character::isISOControl)) {
            player.error("INVALID_MESSAGE", "房间号无效或已加入房间", false);
            return true;
        }
        if (!Message.validName(name)) {
            player.error("INVALID_NAME", "玩家名称非法", false);
            return true;
        }
        Room room = rooms.computeIfAbsent(id, Room::new);
        if (room.players.size() == 2) {
            player.error("ROOM_FULL", "房间已满", true);
            return false;
        }
        player.room = room;
        room.players.add(player);
        room.broadcastWaiting();
        return true;
    }

    synchronized void leave(ClientSession player) {
        Room room = player.room;
        if (room == null) {
            return;
        }

        player.room = null;
        room.players.remove(player);
        if (room.players.isEmpty()) {
            rooms.remove(room.id, room);
            return;
        }

        if (room.matchId != null) {
            room.players.get(0).send(Message.of("MATCH_ABORTED", "matchId", room.matchId));
            room.matchId = null;
        }
        room.broadcastWaiting();
    }
}
