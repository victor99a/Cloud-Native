# Clúster RabbitMQ (3 nodos)

Compose independiente con el clúster de mensajería transaccional de Pedidos360: 3 nodos
`rabbitmq:3.13-management` que se unen solos (peer discovery, `../apps/rabbitmq/rabbitmq.conf`)
y replican las **colas quorum**. El clúster sigue operando si cae 1 de los 3 nodos.

## Levantar

```bash
cd infra/rabbitmq
cp .env.example .env      # opcional
docker compose up -d
docker compose ps         # rabbitmq1..3 en estado "healthy" (~1 min)
docker compose exec rabbitmq1 rabbitmqctl cluster_status   # 3 nodos en "Running Nodes"
docker compose down -v    # bajar y borrar datos
```

## Puertos y URLs

| Nodo | AMQP | Consola web |
|------|------|-------------|
| `rabbitmq1` | 5672 | http://localhost:15672 |
| `rabbitmq2` | 5673 | http://localhost:15673 |
| `rabbitmq3` | 5674 | http://localhost:15674 |

Usuario / clave de la consola: `guest` / `guest` (valores locales de `.env.example`).

## Colas y DLQ

Los exchanges (`pedidos360.topic`, `pedidos360.direct`, `pedidos360.dlx`), las 3 colas quorum de
negocio, sus 3 **DLQ** (`pedidos360.*.dlq`) y `pedidos360.dlq.archivo` los declaran los microservicios
al arrancar. Para verlos con mensajes, levantar el sistema completo con
`infra/apps/docker-compose.yml` (que incluye este mismo clúster) y seguir la sección
*Verificación en vivo → RabbitMQ* del [README principal](../../README.md#rabbitmq).

> No levantar este compose y `infra/apps` a la vez: usan los mismos puertos.
