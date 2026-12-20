# Photovoltaic Project Management

Spring Boot microservices for managing solar installation and maintenance work.

The backend contains identity, request, commercial, project, inventory, and
intervention services. The services use separate PostgreSQL databases in the
local Docker Compose stack. H2 remains available for running an individual
service directly during development.

## Run the backend locally

Start Docker Desktop, then run from the repository root:

```sh
docker compose up --build -d
docker compose ps
```

The services are available on these local ports:

| Service | Port |
| --- | ---: |
| Users | 8080 |
| Requests | 8081 |
| Projects | 8082 |
| Commercial | 808 |
| Inventory | 8084 |
| Interventions | 8085 |
| PostgreSQL | 5432 |

The local database password defaults to `pv-local-only`. Set
`POSTGRES_PASSWORD` in the environment to override it. Database, JWT signing
keys, and intervention photos are stored in Docker volumes and survive a
container restart.

To follow one service's logs:

```sh
docker compose logs -f intervention-service
```

Stop the services while keeping their data:

```sh
docker compose down
```

See [DEVOPS_GUIDE.md](DEVOPS_GUIDE.md) for the CI/CD workflow and repository
commands.
