# pedidos360-consumer-service

Consumidores de **RabbitMQ** de las colas de notificaciones, tickets y documentos, con ACK manual. Los mensajes que no se pueden procesar van a su **DLQ**, y un monitor los registra y archiva en `pedidos360.dlq.archivo`. También consume alertas desde Kafka.

| | |
|---|---|
| Puerto del contenedor | 8083 |
| Puerto en el host (local) | **8084** |
| Endpoints | No expone API de negocio (solo consume) |
| Stack | Java 21 · Spring Boot 3.3 · Maven |

Logs útiles: `PROCESADO_OK`, `IRRECUPERABLE -> DLQ`, `[dlq-monitor] MENSAJE EN DLQ`.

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
docker compose logs -f consumer-service
```

Variables de entorno: [`infra/apps/.env.example`](../infra/apps/.env.example) (local) y
[`infra/aws/.env.example`](../infra/aws/.env.example) (AWS). Detalle completo en el
[README principal](../README.md).
