# Mini-Redis (Java)

A lightweight, multi-threaded in-memory key-value database inspired by Redis, built from scratch in pure Java (zero external dependencies).

## Features
- **Thread-safe in-memory store** using `ConcurrentHashMap`
- **TTL (Time-To-Live) key expiration** with both lazy cleanup on read and a background sweeper thread
- **Persistence via Append-Only File (`appendonly.aof`)** so data survives server restarts
- **Concurrent TCP Server** using a fixed thread pool (`ExecutorService`)
- **Supported Commands:** `PING`, `SET key value [EX seconds]`, `GET key`, `DEL key`, `EXISTS key`, `EXPIRE key seconds`, `TTL key`, `KEYS`, `QUIT`
- **Built-in Benchmark Client** to measure throughput (`ops/sec`)

## How to Run

### 1. Compile with Maven
```bash
mvn compile
```

### 2. Start the Server (Terminal 1)
```bash
java -cp target/classes com.miniredis.Main
```

### 3. Run the Benchmark (Terminal 2)
```bash
java -cp target/classes com.miniredis.client.Benchmark
```

## Example Usage
```text
SET user alice
OK
GET user
"alice"
SET temp 123 EX 10
OK
TTL temp
(integer) 9
DEL user
(integer) 1
```
