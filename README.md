# Leave Management — leave-service

Spring Boot + Kotlin + Netflix DGS subgraph that owns leaves. It handles `applyLeave(days)` and `myLeaves`, and extends the federated `User` type with `leaves` and `remainingLeaves`. It calls user-service over gRPC to read each user's `totalLeaves`.

The user comes only from the `x-user-id` header that the gateway sets after checking the JWT. Don't expose this service directly: it trusts that header.

| What | Where |
| --- | --- |
| GraphQL subgraph | `http://localhost:8081/graphql` |
| gRPC client → user-service | `localhost:9091` |

## Prerequisites

- JDK 17 (the Gradle toolchain is pinned to 17 and does not download it)
- A PostgreSQL database (the default config points at Supabase; tables go in the `leave_service` schema)
- The [user-schema](https://github.com/prateek48/leave-management-user-schema) library published to your local Maven repo:

  ```bash
  # in the user-schema repo
  ./gradlew publishToMavenLocal
  ```

- [user-service](https://github.com/prateek48/leave-management-user-service) running. Without it, leave calls fail after the gRPC timeout.

## Configuration

| Variable | Required | Purpose |
| --- | --- | --- |
| `DB_PASSWORD` | yes | Password for the Postgres user in `spring.datasource.url` |
| `SPRING_DATASOURCE_URL` | no | Use a different database instead of the one in `application.properties` |
| `SPRING_DATASOURCE_USERNAME` | no | Database user (default `postgres`) |

The `leave_service` schema and `leaves` table are created automatically on startup.

Two more settings live in `application.properties`. Override them with `--args` when you need to:

| Property | Default | Purpose |
| --- | --- | --- |
| `spring.grpc.client.channels.user-service.address` | `static://localhost:9091` | Where user-service's gRPC server is |
| `user-service.grpc.timeout-ms` | `2000` | Timeout for each gRPC call to user-service |

```bash
./gradlew bootRun --args='--user-service.grpc.timeout-ms=5000'
```

## Run

```bash
export DB_PASSWORD='your-db-password'
./gradlew bootRun
```

## Test

```bash
./gradlew test
```

## Running the whole system

Start the pieces in this order. The gateway reads both subgraph schemas when it starts, so both services must be up before it.

| Order | Repo | Command | Port |
| --- | --- | --- | --- |
| 1 | [user-schema](https://github.com/prateek48/leave-management-user-schema) | `./gradlew publishToMavenLocal` | — |
| 2 | [user-service](https://github.com/prateek48/leave-management-user-service) | `./gradlew bootRun` | 8080, 9091 |
| 3 | **leave-service** (this repo) | `./gradlew bootRun` | 8081 |
| 4 | [gateway](https://github.com/prateek48/leave-management-gateway) | `npm start` | 4000 |
| 5 | [web](https://github.com/prateek48/leave-management-web) | `npm run dev` | 5173 |

Then open http://localhost:5173/signup.
