## Project Overview: `grpc-stream-metrics-service`

A **Quarkus 3.32.1** starter project targeting **Java 25**, set up with gRPC support. It contains a minimal "Hello World" gRPC service as a starting point.

---

## Project Structure

```
grpc-stream-metrics-service/
├── pom.xml                          # Maven build config (the heart of the project)
├── mvnw / mvnw.cmd                  # Maven wrapper (run Maven without installing it)
├── .mvn/wrapper/maven-wrapper.properties  # Wrapper config (Maven 3.9.12)
├── .gitignore                       # Git ignore rules
├── .dockerignore                    # Docker ignore rules
├── .github/workflows/ci.yml         # GitHub Actions CI pipeline
├── README.md                        # Quarkus-generated docs
├── src/
│   ├── main/
│   │   ├── proto/hello.proto                          # gRPC service definition
│   │   ├── java/com/jacoborodicio/HelloGrpcService.java  # Service implementation
│   │   ├── resources/application.properties           # App config (empty for now)
│   │   └── docker/                                    # 4 Dockerfile variants
│   │       ├── Dockerfile.jvm           # Standard JVM mode
│   │       ├── Dockerfile.legacy-jar    # Legacy JAR packaging
│   │       ├── Dockerfile.native        # GraalVM native binary
│   │       └── Dockerfile.native-micro  # Smallest native image
│   └── test/
│       └── java/com/jacoborodicio/HelloGrpcServiceTest.java  # Integration test
```

---

## File-by-File Walkthrough

### 1. `pom.xml` - The Build File

This is your Maven project descriptor. Key things to note:

- **`<packaging>quarkus</packaging>`** - Uses Quarkus-specific packaging instead of the standard `jar`/`war`. This enables Quarkus build-time optimizations.
- **3 dependencies:**
  - `quarkus-grpc` - The gRPC extension. This brings in everything you need: protobuf code generation, gRPC server, Mutiny reactive types.
  - `quarkus-arc` - Quarkus's CDI (dependency injection) container. This is what makes `@GrpcService` work.
  - `quarkus-junit` - Test framework integration.
- **`<maven.compiler.release>25</maven.compiler.release>`** - Targeting Java 25.
- **`dependencyManagement` imports `quarkus-bom`** - This is a Bill of Materials. It means you don't need to specify versions on individual Quarkus dependencies; they're all managed centrally.
- **4 plugins:** `quarkus-maven-plugin` (Quarkus build magic), `maven-compiler-plugin` (compilation), `maven-surefire-plugin` (unit tests), `maven-failsafe-plugin` (integration tests).
- **`native` profile** - Activated with `-Dnative`, enables GraalVM native compilation for instant startup.

### 2. `src/main/proto/hello.proto` - The gRPC Contract

This is **the most important file to understand for learning gRPC**. It defines the contract between client and server using Protocol Buffers (protobuf):

```protobuf
service HelloGrpc {
    rpc SayHello (HelloRequest) returns (HelloReply) {}
}
```

- **`syntax = "proto3"`** - Uses protobuf version 3 (the modern one).
- **`service HelloGrpc`** - Defines a gRPC service with one RPC method called `SayHello`.
- **`rpc SayHello (HelloRequest) returns (HelloReply)`** - This is a **unary RPC**: one request in, one response out. The simplest of the 4 gRPC patterns.
- **`message HelloRequest`** / **`message HelloReply`** - The data structures. Each field has a type and a **field number** (`= 1`), which is how protobuf serializes data (not by name, but by number - much more efficient than JSON).
- **`java_multiple_files = true`** - Generates each message/service as its own `.java` file (instead of inner classes).
- **`java_package`** - Controls the Java package of generated code.

At build time, Quarkus reads this `.proto` file and **auto-generates** Java classes: `HelloRequest`, `HelloReply`, and the `HelloGrpc` interface. You never write these yourself.

### 3. `src/main/java/com/jacoborodicio/HelloGrpcService.java` - The Implementation

```java
@GrpcService
public class HelloGrpcService implements HelloGrpc {
    @Override
    public Uni<HelloReply> sayHello(HelloRequest request) {
        return Uni.createFrom().item("Hello " + request.getName() + "!")
                .map(msg -> HelloReply.newBuilder().setMessage(msg).build());
    }
}
```

- **`@GrpcService`** - A Quarkus annotation that registers this class as a gRPC service implementation. The CDI container (ArC) discovers it automatically.
- **`implements HelloGrpc`** - This interface was **auto-generated from your `.proto` file**. You implement it to provide the actual logic.
- **`Uni<HelloReply>`** - This is a **Mutiny reactive type**. Quarkus uses Mutiny (not the standard `StreamObserver` from raw gRPC-Java). `Uni` represents a single async result (like a `CompletableFuture` but reactive).
- **`HelloReply.newBuilder().setMessage(msg).build()`** - Protobuf uses the builder pattern. You don't do `new HelloReply()`, you use the generated builder.

### 4. `src/test/java/com/jacoborodicio/HelloGrpcServiceTest.java` - The Test

```java
@QuarkusTest
class HelloGrpcServiceTest {
    @GrpcClient
    HelloGrpc helloGrpc;

    @Test
    void testHello() {
        HelloReply reply = helloGrpc
                .sayHello(HelloRequest.newBuilder().setName("Neo").build())
                .await().atMost(Duration.ofSeconds(5));
        assertEquals("Hello Neo!", reply.getMessage());
    }
}
```

- **`@QuarkusTest`** - Boots up the full Quarkus application for the test (integration test style).
- **`@GrpcClient HelloGrpc helloGrpc`** - Quarkus injects a **gRPC client stub** automatically. It connects to the server that `@QuarkusTest` started. No manual channel/stub setup needed.
- **`.await().atMost(Duration.ofSeconds(5))`** - Blocks the reactive `Uni` and waits for the result (since tests are synchronous). This is how you "unwrap" a `Uni` in test code.

### 5. `src/main/resources/application.properties` - Configuration

Currently empty. This is where you'd configure things like:
- `quarkus.grpc.server.port=9000` (default is 9000 for gRPC)
- `quarkus.grpc.server.use-separate-server=false` (serve gRPC on the HTTP port instead)
- Database connections, logging levels, etc.

### 6. `mvnw` / `mvnw.cmd` + `.mvn/wrapper/maven-wrapper.properties`

The **Maven Wrapper**. It lets anyone build the project with `./mvnw` without installing Maven globally. The properties file pins it to Maven 3.9.12.

### 7. `.github/workflows/ci.yml` - CI Pipeline

A minimal GitHub Actions workflow:
- Triggers on push/PR to `main`
- Sets up JDK 25 (Temurin distribution)
- Runs `./mvnw verify -B` (compiles, runs tests, packages)

### 8. `src/main/docker/Dockerfile.*` - 4 Container Options

Quarkus gives you 4 ways to containerize:

| Dockerfile | What it does | Image size | Startup |
|---|---|---|---|
| `Dockerfile.jvm` | Runs on JVM with optimized layering | ~200-300MB | ~1-2s |
| `Dockerfile.legacy-jar` | Single fat JAR on JVM | ~200-300MB | ~1-2s |
| `Dockerfile.native` | GraalVM native binary on UBI minimal | ~50-100MB | ~10-50ms |
| `Dockerfile.native-micro` | GraalVM native on micro image | ~20-50MB | ~10-50ms |

### 9. `.gitignore` / `.dockerignore`

Standard ignore files. `.gitignore` covers all major IDEs (IntelliJ, Eclipse, VS Code, NetBeans) plus Maven build output. `.dockerignore` excludes everything except the build artifacts needed for the container.

---

## The gRPC Flow (How It All Connects)

```
hello.proto  ──(build time codegen)──>  HelloGrpc interface + HelloRequest/HelloReply classes
                                                │
                                    HelloGrpcService implements it
                                                │
                                    @GrpcService registers it in Quarkus
                                                │
                                    gRPC server listens on port 9000
                                                │
                              Client sends HelloRequest ──> gets HelloReply
```

## Running It

```bash
./mvnw quarkus:dev    # Start in dev mode with live reload
```

Then you can test with a gRPC client like `grpcurl`:
```bash
grpcurl -plaintext -d '{"name": "Jacobo"}' localhost:9000 hello.HelloGrpc/SayHello
```

This is a clean, minimal starting point. When you're ready to explore streaming (which your project name hints at), you'll modify the `.proto` file to add `stream` keywords to the request/response types.
