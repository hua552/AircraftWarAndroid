# 在 Linux 云服务器上部署 Aircraft War

## 1. 上传项目

云服务器需要安装 Docker Engine 和 Docker Compose 插件。登录后运行 `docker version` 和 `docker compose version` 确认可用。

在你电脑的 PowerShell 中上传项目。把 `ubuntu` 和 `203.0.113.10` 换成你的 SSH 用户名和云服务器公网 IP。

```powershell
scp -r D:/android_code/java_server ubuntu@203.0.113.10:~/
ssh ubuntu@203.0.113.10
```

如果本机已经运行过服务，上传时可以只复制 `src/`、`build.gradle`、`settings.gradle`、`Dockerfile`、`docker-compose.yml` 和 `.dockerignore`，避免一并传输本地构建产物与数据库。

## 2. 构建并启动

在云服务器的 SSH 会话中运行：

```bash
cd ~/java_server
docker compose up -d --build
docker compose ps
docker compose logs --tail=50 server
```

Dockerfile 第一阶段用 Gradle 编译代码并打包运行依赖，第二阶段把生成的应用复制进 Java 17 运行镜像。云主机只需要 Docker。Compose 将宿主机的 TCP 8888 和 8080 分别映射到容器的同名端口，并把 Docker 命名卷挂载到容器的 `/app/data`，供 SQLite 写入。

## 3. 验证服务和数据卷

以下命令在云服务器执行：

```bash
curl -fsS http://127.0.0.1:8080/health
curl -fsS -X POST http://127.0.0.1:8080/api/leaderboard \
  -H 'Content-Type: application/json' \
  -d '{"name":"DockerDemo","score":1250,"difficulty":"MEDIUM"}'
curl -fsS 'http://127.0.0.1:8080/api/leaderboard?difficulty=MEDIUM&limit=20'
```

健康检查应返回 `{"status":"ok"}`，查询结果应包含 `DockerDemo`。在练习环境中删除并重建容器，再查一次：

```bash
docker compose down
docker compose up -d
curl -fsS 'http://127.0.0.1:8080/api/leaderboard?difficulty=MEDIUM&limit=20'
```

如果查询时服务还在启动，等待几秒后重试。`docker compose down` 会保留命名卷，重建后应仍能查到成绩。`docker compose down -v` 会同时删除该卷与其中的排行榜数据。

## 4. 从客户端访问

在云控制台的安全组中为测试客户端公网 IP 放行入站 TCP 8888 和 8080。如果启用了主机防火墙，也放行对应入站连接。Android 客户端的联机地址填写 `公网IP:8888`，排行榜 HTTP 基地址填写 `http://公网IP:8080`。可先在本机访问 `http://公网IP:8080/health` 检查公网访问。

用两台客户端加入相同房间号，房主选难度开局。TCP 调试时可以在不同终端用 `nc 公网IP 8888` 建立连接，并各发送一行 JSON：

```json
{"type":"JOIN","roomId":"1001","name":"PlayerOne"}
```

第二个终端用相同房间号和另一个名字。确认双方收到 `players: 2` 后，第一个终端发送 `{"type":"START_REQUEST","difficulty":"MEDIUM"}`，双方应收到共享 `matchId` 和 `seed` 的 `START`。手动调试收到 `{"type":"PING"}` 时回复 `{"type":"PONG"}`。

本示例使用明文 TCP 和 HTTP。排行榜接受客户端提交的分数，适合在安全组限定来源的练习环境使用。

## 5. 更新代码

上传新版后在原项目目录执行 `docker compose up -d --build`。使用同一项目目录和 Compose 项目名可继续挂载原来的数据卷。用 `docker compose logs -f server` 查看日志，按 Ctrl+C 退出日志查看。
