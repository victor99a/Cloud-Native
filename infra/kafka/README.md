# Arquitectura Kafka (3 Zookeeper + 3 brokers + Kafka UI)

Compose independiente con el clúster de streaming de Pedidos360:

- **3 nodos Zookeeper** en quórum (toleran la caída de 1).
- **3 brokers Kafka** (`replication.factor=3`, `min.insync.replicas=2`).
- **kafka-init**: crea `pedidos360.pedidos.eventos`, `pedidos360.analitica.metricas` y el Dead Letter
  Topic `pedidos360.pedidos.eventos.dlt`, cada uno con 3 particiones y 3 réplicas
  (script `../apps/kafka/create-topics.sh`).
- **Kafka UI** para administrar brokers, tópicos, mensajes y consumer groups.

## Levantar

```bash
cd infra/kafka
docker compose up -d
docker compose ps        # zookeeper1..3 y kafka1..3 "healthy"; kafka-init "exited (0)"
docker compose exec kafka1 kafka-topics --bootstrap-server localhost:29092 --describe
docker compose down -v   # bajar y borrar datos
```

## Puertos y URLs

| Componente | Puerto host | Acceso |
|------------|-------------|--------|
| Kafka UI | 8091 | http://localhost:8091 |
| `kafka1` / `kafka2` / `kafka3` | 9092 / 9093 / 9094 | `localhost:9092,localhost:9093,localhost:9094` |
| `zookeeper1` / `zookeeper2` / `zookeeper3` | 2181 / 2182 / 2183 | `localhost:2181` … |

No requiere credenciales (red Docker local). Variables de referencia en [`.env.example`](.env.example).

## Probar publicación y consumo

```bash
# Publicar
docker compose exec kafka1 kafka-console-producer --bootstrap-server localhost:29092 \
  --topic pedidos360.pedidos.eventos
# Consumir (otra terminal)
docker compose exec kafka2 kafka-console-consumer --bootstrap-server localhost:29093 \
  --topic pedidos360.pedidos.eventos --from-beginning
```

Con el sistema completo (`infra/apps`), los eventos los publica `pedidos-service` y los consumen
`analytics-service` y `consumer-service`; ver *Verificación en vivo → Kafka* en el
[README principal](../../README.md#kafka).

> No levantar este compose y `infra/apps` a la vez: usan los mismos puertos.
