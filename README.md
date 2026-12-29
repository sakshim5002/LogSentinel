# LogSentinel

LogSentinel is a real-time Java log-file analyzer and alerting service.

## Requirements

- Java 17+
- Maven
- PostgreSQL 14+ or MySQL 8+ for production

Out of the box, LogSentinel uses a local H2 database in `./data/`.

## Run

```powershell
mvn clean package
java -jar target/logsentinel-1.0.0-jar-with-dependencies.jar
```

Generate test traffic in another terminal:

```powershell
java -cp target/logsentinel-1.0.0-jar-with-dependencies.jar com.logsentinel.simulator.LogSimulator 30
```

## Configuration

Environment variables or `-D` system properties:

| Setting | Default | Description |
|---|---|---|
| `LOG_DIRECTORY` | `./logs` | Directory watched for `.log` files |
| `PORT` | `7070` | HTTP API port |
| `ALERT_WINDOW_SECONDS` | `10` | Sliding alert window |
| `ALERT_THRESHOLD` | `5` | Trigger when count is greater than this value |
| `WORKER_THREADS` | `4` | Fixed processing pool size |
| `JDBC_URL` | H2 local file | JDBC connection URL |
| `JDBC_USERNAME` | `sa` | Database user |
| `JDBC_PASSWORD` | empty | Database password |
| `JDBC_DRIVER` | `org.h2.Driver` | JDBC driver class |

Example PostgreSQL configuration:

```powershell
$env:JDBC_URL="jdbc:postgresql://localhost:5432/logsentinel"
$env:JDBC_USERNAME="postgres"
$env:JDBC_PASSWORD="postgres"
$env:JDBC_DRIVER="org.postgresql.Driver"
java -jar target/logsentinel-1.0.0-jar-with-dependencies.jar
```

## API

- `GET /health`
- `GET /logs/errors?limit=20`
- `GET /stats/summary`
- `GET /alerts?limit=20`

## Log format

```text
2026-12-29T11:11:49.587Z [ERROR] [payments] Database timeout
```
