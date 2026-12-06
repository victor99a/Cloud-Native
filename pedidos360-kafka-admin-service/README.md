# pedidos360-kafka-admin-service

Microservicio **administrador de Kafka**: crea, configura y elimina tópicos, agrega particiones y consulta consumer groups y offsets. Requiere un token con rol `ADMIN`.

| | |
|---|---|
| Puerto del contenedor | 8087 |
| Puerto en el host (local) | **8087** |
| Endpoints | `/api/v1/kafka/topics`, `/api/v1/kafka/consumer-groups` |
| Stack | Java 21 · Spring Boot 3.3 · Maven |

Ejemplos con `curl`: sección *Verificación en vivo → Kafka* del [README principal](../README.md#kafka).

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
docker compose logs -f kafka-admin-service
```

Variables de entorno: [`infra/apps/.env.example`](../infra/apps/.env.example) (local) y
[`infra/aws/.env.example`](../infra/aws/.env.example) (AWS). Detalle completo en el
[README principal](../README.md).
