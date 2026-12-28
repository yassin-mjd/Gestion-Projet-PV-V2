# Photovoltaic Project Management

Spring Boot microservices for managing solar installation and maintenance work.

The backend contains identity, request, commercial, project, inventory, and
intervention services, plus a Spring Cloud Gateway and Eureka discovery
server. The business services use separate PostgreSQL databases in the local
Docker Compose stack. H2 remains available for running an individual service
directly during development.

Authentication tokens include both the user's role and the permissions
derived from that role. Services enforce those permission authorities on their
own endpoints and still check record ownership and assignments in the service
layer.

Each business service runs its own versioned Flyway migrations at startup.
Hibernate validates the schema after migrations. Existing non-empty local
databases are baselined at version 0 so the tracked migrations can add the
missing tables and columns; fresh databases apply the same migrations from
scratch.

## Run the backend locally

Start Docker Desktop, then run from the repository root:

```sh
docker compose up --build -d
docker compose ps
```

The gateway is the backend entry point at `http://localhost:9999`. The Eureka
dashboard is at `http://localhost:8761`.

The local ports are:

| Service | Port |
| --- | ---: |
| Gateway | 9999 |
| Discovery | 8761 |
| PostgreSQL | 5432 |

The local database password defaults to `pv-local-only`. Set
`POSTGRES_PASSWORD` in the environment to override it. Database, JWT signing
keys, and intervention photos are stored in Docker volumes and survive a
container restart.

On a fresh database, set `INITIAL_ADMIN_NAME`, `INITIAL_ADMIN_EMAIL`, and
`INITIAL_ADMIN_PASSWORD` before starting Compose to create the first active
administrator. All three values are required together; the password must be
12 to 72 characters. Public registration creates client accounts, and an
administrator can create and manage staff accounts through Users-Service.
Authenticated users can read or update their profile at `/api/auth/me` and
change their password at `/api/auth/me/password`.

To follow one service's logs:

```sh
docker compose logs -f intervention-service
```

Stop the services while keeping their data:

```sh
docker compose down
```

## Check local startup

After Compose starts, check the gateway and the route to Users Service:

```sh
curl -fsS http://localhost:9999/actuator/health
curl -fsS http://localhost:9999/oauth2/jwks
```

The health endpoint should report `"status":"UP"`, and the second request
should return a JSON `keys` array. The gateway can become healthy before
Eureka has registered Users Service. If the second request fails, retry after
startup and check the running containers and service logs.

```sh
docker compose ps
docker compose logs --tail 100 gateway-service users-service
```

For browser access, run the [Solara frontend](https://github.com/yassin-mjd/Solara-FrontEnd)
at `http://localhost:5173`, the gateway's default allowed origin.

See [DEVOPS_GUIDE.md](DEVOPS_GUIDE.md) for the CI/CD workflow and repository
commands.
