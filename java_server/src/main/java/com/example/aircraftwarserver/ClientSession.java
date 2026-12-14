package com.example.aircraftwarserver;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

final class ClientSession implements Runnable {
    private static final int MAX_LINE_LENGTH = 4096;
    private static final String END = "";

    private final Socket socket;
    private final RoomManager rooms;
    private final ArrayBlockingQueue<String> outgoing = new ArrayBlockingQueue<>(64);
    private volatile long lastPong = System.nanoTime();

    final String playerId;
    Room room;
    int score;
    boolean alive;

    ClientSession(Socket socket, RoomManager rooms, String playerId) {
        this.socket = socket;
        this.rooms = rooms;
        this.playerId = playerId;
    }

    @Override
    public void run() {
        Thread writer = new Thread(this::writeLoop, "tcp-writer-" + playerId);
        writer.setDaemon(true);
        writer.start();
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = readLine(reader)) != null) {
                try {
                    if (!rooms.handle(this, JsonUtil.parseObject(line))) {
                        // Let the writer flush the fatal response before closing the socket.
                        if (outgoing.offer(END)) {
                            writer.join(1000);
                        }
                        break;
                    }
                } catch (IllegalArgumentException e) {
                    error("INVALID_MESSAGE", "消息格式错误", false);
                }
            }
        } catch (IOException ignored) {
            // EOF, socket failure, or an oversized frame ends the session.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            close();
            writer.interrupt();
            rooms.leave(this);
        }
    }

    private static String readLine(BufferedReader reader) throws IOException {
        StringBuilder line = new StringBuilder();
        int value;
        while ((value = reader.read()) != -1) {
            if (value == '\n') {
                return line.toString();
            }
            if (line.length() == MAX_LINE_LENGTH) {
                throw new IOException("Frame too long");
            }
            line.append((char) value);
        }
        return null;
    }

    private void writeLoop() {
        try {
            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            String line;
            while (!(line = outgoing.take()).equals(END)) {
                writer.write(line);
                writer.write('\n');
                writer.flush();
            }
        } catch (IOException ignored) {
            // The read loop will release room state when the socket closes.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            close();
        }
    }

    void send(Map<String, Object> message) {
        if (isOnline() && !outgoing.offer(JsonUtil.stringify(message))) {
            close();
        }
    }

    void error(String code, String message, boolean fatal) {
        send(Message.of("ERROR", "code", code, "message", message, "fatal", fatal));
    }

    void pong() {
        lastPong = System.nanoTime();
    }

    void heartbeat() {
        if (System.nanoTime() - lastPong >= TimeUnit.SECONDS.toNanos(30)) {
            close();
        } else {
            send(Message.of("PING"));
        }
    }

    boolean isOnline() {
        return !socket.isClosed();
    }

    void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // The session is being discarded.
        }
    }
}
