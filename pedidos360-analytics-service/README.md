# pedidos360-analytics-service

Analítica en streaming: consume los eventos de pedidos desde **Kafka**, agrega métricas, las publica en `pedidos360.analitica.metricas` y monitorea el Dead Letter Topic.

| | |
|---|---|
| Puerto del contenedor | 8086 |
| Puerto en el host (local) | **8086** |
| Endpoints | `/api/analitica` |
| Stack | Java 21 · Spring Boot 3.3 · Maven |

Logs útiles: `[analitica] evento aplicado`, `[dlt-monitor]`.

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
docker compose logs -f analytics-service
```

Variables de entorno: [`infra/apps/.env.example`](../infra/apps/.env.example) (local) y
[`infra/aws/.env.example`](../infra/aws/.env.example) (AWS). Detalle completo en el
[README principal](../README.md).
