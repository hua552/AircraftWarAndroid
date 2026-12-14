package com.example.aircraftwarserver;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public final class RelayServer {
    public static void main(String[] args) throws Exception {
        Path database = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"), "leaderboard.db");
        LeaderboardDao dao = new LeaderboardDao(database);
        RoomManager rooms = new RoomManager();
        Set<ClientSession> sessions = ConcurrentHashMap.newKeySet();
        AtomicLong ids = new AtomicLong();
        ThreadPoolExecutor clients = new ThreadPoolExecutor(0, 128, 60, TimeUnit.SECONDS,
                new SynchronousQueue<>());
        ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor();

        try (ServerSocket tcp = new ServerSocket()) {
            tcp.bind(new InetSocketAddress("0.0.0.0", 8888));

            try (LeaderboardServer http = new LeaderboardServer(8080, dao)) {
                http.start();//http服务启动，用于数据库读取
                heartbeat.scheduleAtFixedRate(
                        () -> sessions.forEach(ClientSession::heartbeat), 10, 10, TimeUnit.SECONDS);
                Thread shutdown = new Thread(() -> {
                    try {
                        tcp.close();
                    } catch (IOException ignored) {
                    }
                }, "shutdown");
                Runtime.getRuntime().addShutdownHook(shutdown);
                System.out.println("Aircraft War server listening on TCP 8888 and HTTP 8080");
                try {
                    while (!tcp.isClosed()) {
                        Socket socket = tcp.accept();
                        ClientSession session = new ClientSession(socket, rooms, "P" + ids.incrementAndGet());
                        sessions.add(session);
                        try {
                            clients.execute(() -> {
                                try {
                                    session.run();
                                } finally {
                                    sessions.remove(session);
                                }
                            });
                        } catch (RejectedExecutionException e) {
                            sessions.remove(session);
                            session.close();
                        }
                    }
                } catch (IOException e) {
                    if (!tcp.isClosed()) {
                        throw e;
                    }
                }
            }
        } finally {
            heartbeat.shutdownNow();
            sessions.forEach(ClientSession::close);
            clients.shutdownNow();
        }
    }
}
