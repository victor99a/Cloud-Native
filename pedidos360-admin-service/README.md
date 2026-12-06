# pedidos360-admin-service

Microservicio **administrador de RabbitMQ**: crea y elimina colas, exchanges y bindings por API REST. Requiere un token con rol `ADMIN`.

| | |
|---|---|
| Puerto del contenedor | 8084 |
| Puerto en el host (local) | **8085** |
| Endpoints | `/api/v1/admin/queues`, `/api/v1/admin/exchanges`, `/api/v1/admin/bindings` |
| Stack | Java 21 · Spring Boot 3.3 · Maven |

Ejemplos con `curl`: sección *Verificación en vivo → RabbitMQ* del [README principal](../README.md#rabbitmq).

## Comandos

```bash
mvn clean verify          # compila y ejecuta las pruebas
mvn clean package         # genera target/*.jar
```

El servicio depende de PostgreSQL, el IDaaS y la mensajería, por eso se levanta junto con todo el
sistema desde `infra/apps`:

```bash
cd ../infra/apps
cp .env.example .env
docker compose up --build -d
docker compose logs -f admin-service
```

Variables de entorno: [`infra/apps/.env.example`](../infra/apps/.env.example) (local) y
[`infra/aws/.env.example`](../infra/aws/.env.example) (AWS). Detalle completo en el
[README principal](../README.md).
