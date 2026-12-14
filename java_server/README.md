# Aircraft War 服务端（Relay & Leaderboard Server）

基于纯 Java（`ServerSocket` + `HttpServer`）实现的《飞机大战》双人联机中继与云排行榜服务端，使用 SQLite 持久化排行榜数据，并支持通过 Docker 容器化部署至云服务器。

## 技术栈

- **运行环境**：Java 11 或更高版本
- **构建工具**：Gradle
- **双人联机（TCP）**：`ServerSocket` + `ExecutorService`（一连接一线程）+ `ConcurrentHashMap`
- **云排行榜（HTTP）**：JDK 内置 `com.sun.net.httpserver.HttpServer`
- **数据持久化**：SQLite（`sqlite-jdbc`）
- **JSON 处理**：JDK 原生零依赖实现（自研轻量 `JsonUtil`，不引入第三方 JSON 库）
- **部署方式**：Docker

## 项目结构

服务端作为独立的 Java 项目创建（不放入 Android 工程）：

```text
relay-server/
├── build.gradle
├── Dockerfile
├── docker-compose.yml              # 可选，便于一键启动与卷挂载
├── data/                           # SQLite 数据库文件持久化目录
│   └── leaderboard.db
└── src/main/java/com/example/aircraftwarserver/
    ├── RelayServer.java            # 服务端入口，启动 TCP(8888) 与 HTTP(8080) 服务
    ├── ClientSession.java          # 单个客户端 TCP 会话处理与心跳保活
    ├── RoomManager.java            # 房间管理器（基于 ConcurrentHashMap）
    ├── Room.java                   # 房间状态、玩家状态同步、结算与断线处理
    ├── Message.java                # TCP JSON 消息实体
    ├── JsonUtil.java               # 基于 JDK 原生 API 的轻量 JSON 解析与序列化工具
    ├── LeaderboardServer.java      # HTTP 云排行榜接口服务
    └── LeaderboardDao.java         # SQLite 排行榜数据访问层
```

## 网络端口规划

| 功能 | 协议 | 默认端口 | 绑定地址 |
| :--- | :--- | :--- | :--- |
| 云排行榜 | HTTP | `8080` | `0.0.0.0:8080` |
| 双人联机 | TCP | `8888` | `0.0.0.0:8888` |

### 客户端连接地址参考

- **云服务器部署**：填写云服务器公网 IP，TCP 端口 `8888`，HTTP 端口 `8080`。
- **Android 模拟器连接本机 PC**：
  - 服务器地址：`10.0.2.2`
  - 服务器端口：`8888`
- **真机与 PC 处于同一局域网（Wi-Fi）**：
  - 服务器地址：PC 局域网 IP（例如 `192.168.1.20`）
  - 服务器端口：`8888`

---

## TCP 联机协议规范（端口 8888）

### 1. 通信分帧与心跳

- **分帧方式**：采用 **“一行一个 JSON”**（NDJSON），服务端与客户端均使用 `writer.println(json)` 发送、`reader.readLine()` 接收，**每条消息必须以换行符结尾**。
- **心跳保活**：客户端读取超时约为 30 秒，服务端每隔约 **10 秒**向客户端发送一次心跳包：
  ```json
  {"type":"PING"}
  ```
  客户端收到后自动回复：
  ```json
  {"type":"PONG"}
  ```

### 2. 消息接口定义

#### (1) 客户端加入房间（`JOIN`）

客户端 -> 服务端：
```json
{
  "type": "JOIN",
  "roomId": "1001",
  "name": "玩家A"
}
```
服务端处理要求：
- 房间不存在时自动创建房间。
- 每个房间最多容纳 **2 名玩家**。
- 第 1 名进入的玩家成为 **房主**。
- 第 3 名玩家尝试加入时返回 `ROOM_FULL` 错误。
- 服务端为每位玩家分配唯一 `playerId`（如 `P1`、`P2`）。

#### (2) 房间状态广播（`ROOM_STATE`）

服务端 -> 房间内各客户端（分别下发）：
```json
{
  "type": "ROOM_STATE",
  "roomId": "1001",
  "players": 2,
  "isHost": true,
  "status": "WAITING"
}
```
- `isHost` 需按接收者区分：房主收到 `true`，另一名玩家收到 `false`。
- 客户端根据 `players` 和 `isHost` 控制难度选择按钮。

#### (3) 房主选择难度并请求开局（`START_REQUEST`）

客户端 -> 服务端：
```json
{
  "type": "START_REQUEST",
  "difficulty": "MEDIUM"
}
```
允许的难度值：`EASY`、`MEDIUM`、`HARD`。

服务端校验条件：
- 房间中正好有 2 名玩家。
- 发送者必须是房主。
- `difficulty` 属于合法枚举值。
- 两名玩家均在线。

#### (4) 开局广播（`START`）

服务端 -> 两名客户端（同时发送）：
```json
{
  "type": "START",
  "matchId": "match-001",
  "playerId": "P1",
  "difficulty": "MEDIUM",
  "seed": 184392
}
```
- `matchId`：标识本局比赛。
- `playerId`：按接收客户端分别填写。
- `difficulty` 与 `seed`：两名客户端必须完全一致。
- 客户端收到后创建对应难度对局并进入 `BaseGame`。

#### (5) 客户端上报分数与存活状态（`PLAYER_STATE`）

客户端 -> 服务端：
```json
{
  "type": "PLAYER_STATE",
  "matchId": "match-001",
  "score": 350,
  "alive": true
}
```
触发时机：开局时（`score=0, alive=true`）、本地分数变化时、本地飞机死亡时（`alive=false`）。

#### (6) 服务端转发对手状态（`OPPONENT_STATE`）

服务端 -> 对手客户端：
```json
{
  "type": "OPPONENT_STATE",
  "matchId": "match-001",
  "playerId": "P1",
  "score": 350,
  "alive": true
}
```
- 服务端保存双方最新分数和存活状态，仅转发给房间内的另一名玩家。
- 分数必须为非负整数，建议拒绝明显倒退的异常分数。

#### (7) 双方死亡后的结算（`MATCH_RESULT`）

当两名玩家的 `alive` 均为 `false` 时，服务端分别向两名玩家下发：
```json
{
  "type": "MATCH_RESULT",
  "matchId": "match-001",
  "yourScore": 350,
  "opponentScore": 280,
  "result": "WIN"
}
```
另一名玩家收到对应的 `result: "LOSE"`（若平局可返回 `"DRAW"`）。

#### (8) 连接断开通知（`MATCH_ABORTED`）

当任意一方主动退出或连接异常断开时，服务端向另一方发送：
```json
{
  "type": "MATCH_ABORTED",
  "matchId": "match-001"
}
```

#### (9) 错误消息（`ERROR`）

服务端 -> 客户端：
```json
{
  "type": "ERROR",
  "message": "房间已满",
  "fatal": true
}
```
建议覆盖的错误类型：
- `ROOM_FULL`（房间已满）
- `ROOM_NOT_FOUND`（房间不存在）
- `INVALID_NAME`（玩家名称非法）
- `INVALID_DIFFICULTY`（难度参数非法）
- `NOT_HOST`（非房主无权操作）
- `MATCH_ALREADY_STARTED`（对局已开始）
- `INVALID_MESSAGE`（消息格式或类型错误）

### 3. 服务端房间核心逻辑清单

- 房间最多容纳 2 名玩家，第 1 名玩家为房主。
- 第 2 名玩家加入后立即广播房间人数变化。
- 仅房主可以选择难度并触发开局。
- `START` 必须同时发送给两名玩家，且使用相同的 `matchId` 和 `difficulty`。
- 服务端保存双方最新分数与存活状态，校验非负整数并拒绝明显倒退的分数。
- 双方均死亡后广播最终对局结果 `MATCH_RESULT`。
- 任意一方断开连接时向另一方发送 `MATCH_ABORTED` 并清理房间资源。
- 定时发送 `PING` 并处理 `PONG` 保持长连接活跃。

---

## HTTP 云排行榜与 SQLite 设计（端口 8080）

排行榜服务基于 JDK 内置 `HttpServer` 实现，数据存储于本地 SQLite 数据库（如 `/app/data/leaderboard.db`）。

### 数据表结构参考

```sql
CREATE TABLE IF NOT EXISTS leaderboard (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    player_name TEXT    NOT NULL,
    score       INTEGER NOT NULL,
    difficulty  TEXT    NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

### 接口规划参考

- **查询排行榜**：`GET /api/leaderboard?difficulty=MEDIUM&limit=20`
  - 返回按 `score` 降序排列的排行榜 JSON 列表。
- **提交成绩**：`POST /api/leaderboard`
  - 请求体示例：
    ```json
    {
      "name": "玩家A",
      "score": 1250,
      "difficulty": "MEDIUM"
    }
    ```
- **健康检查**：`GET /health`
  - 返回 `200 OK`，用于容器或云平台存活探测。

---

## 本地运行与 Docker 部署

### 本地运行与依赖说明

```bash
gradle run
```

本地需要 JDK 11+ 和 Gradle 8.x。数据库默认写入项目下的 `data/`，也可用环境变量 `DATA_DIR` 指定目录。

- **JSON 零外部依赖**：标准 JDK 11+ 不像 Android SDK 那样内置 `org.json`，因此本项目通过 `JsonUtil` 使用纯 JDK 字符串与基础 API 处理协议中的扁平 JSON 报文，无需引入 Gson 或其他第三方 JSON 库。
- **Gradle 仍需引入的依赖**：JDK 内置的 `java.sql.*` 仅包含 JDBC 接口规范，不包含 SQLite 数据库引擎，因此 `build.gradle` 仍需引入 SQLite 驱动（`org.xerial:sqlite-jdbc`）。

HTTP 查询默认使用 `MEDIUM` 和 `limit=20`，支持 1–100 条。成绩提交成功返回 HTTP 201。TCP 错误消息另含 `code` 字段。

### Docker 容器化部署（云服务器）

推荐用 `docker compose up -d --build` 启动。上传、端口映射、数据卷与验证步骤见 [云服务器部署教程](DEPLOY.md)。也可以直接使用以下 Docker 命令。

1. **构建镜像**：
   ```bash
   docker build -t aircraft-war-server:latest .
   ```

2. **启动容器**（先创建并授权宿主机挂载目录，再启动）：
   ```bash
   sudo install -d -o 10001 -g 10001 /opt/aircraft-war/data
   ```
   ```bash
   docker run -d \
     --name aircraft-war-server \
     --restart unless-stopped \
     -p 8888:8888 \
     -p 8080:8080 \
     -v /opt/aircraft-war/data:/app/data \
     aircraft-war-server:latest
   ```

3. **云服务器防火墙 / 安全组配置**：
   - 放行入方向 **TCP 8888**（双人联机）与 **TCP 8080**（云排行榜）。
