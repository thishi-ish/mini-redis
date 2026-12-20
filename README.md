# Mini-Redis (Java)

A lightweight, multi-threaded in-memory key-value database inspired by Redis, built from scratch in pure Java 17+ with zero external dependencies.

## Features
- **Thread-safe storage** backed by `ConcurrentHashMap`
- **TTL key expiration** using both lazy eviction on read and a background cleaner thread running every second (`ScheduledExecutorService`)
- **Durability / Persistence** via Append-Only File logging (`appendonly.aof`) that replays write operations on server restart
- **Concurrent TCP server** powered by a fixed thread pool (`ExecutorService`, 16 worker threads) on port `6379`
- **Built-in benchmark client** to measure live client-server throughput (`ops/sec`)

## Supported Commands
| Command | Description |
| :--- | :--- |
| `PING [msg]` | Health check (returns `PONG` or echoes `msg`) |
| `SET key value [EX seconds]` | Store a key-value pair with optional TTL |
| `GET key` | Retrieve the value for a key (returns `(nil)` if missing/expired) |
| `DEL key` | Delete a key |
| `EXISTS key` | Check whether a key exists (`1` or `0`) |
| `EXPIRE key seconds` | Set a TTL on an existing key |
| `TTL key` | Check remaining time to live (`-1` no expiry, `-2` missing) |
| `KEYS` | List all active (non-expired) keys |
| `QUIT` | Close the client connection |

## Benchmark
Measured locally (`127.0.0.1:6379`) using the built-in `Benchmark` client (10,000 sequential `SET` + 10,000 `GET` operations):
```text
Completed 20000 operations in 2701 ms (7405 ops/sec)
```

## Architecture
```text
TCP Client ──► RedisServer (Fixed Thread Pool, Port 6379)
                     │
                     ▼
               CommandParser
                     │
                     ▼
                DataStore (ConcurrentHashMap)
                  ├── Background TTL Sweeper (every 1s)
                  └── appendonly.aof (Write-Ahead Log)
```

## How to Run

### Option A: With Maven
```bash
mvn compile
java -cp target/classes com.miniredis.Main
```

### Option B: Without Maven (JDK 17+ only)
```powershell
mkdir target\classes
javac -d target\classes src/main/java/com/miniredis/Main.java src/main/java/com/miniredis/store/DataStore.java src/main/java/com/miniredis/server/CommandParser.java src/main/java/com/miniredis/server/RedisServer.java src/main/java/com/miniredis/client/Benchmark.java
java -cp target\classes com.miniredis.Main
```

### Run the Benchmark (in a second terminal)
```bash
java -cp target/classes com.miniredis.client.Benchmark
```
