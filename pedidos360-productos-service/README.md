# pedidos360-productos-service

CRUD del catálogo de productos (PostgreSQL con migraciones Flyway).

| | |
|---|---|
| Puerto del contenedor | 8082 |
| Puerto en el host (local) | **8083** |
| Endpoints | `/api/productos` |
| Stack | Java 21 · Spring Boot 3.3 · Maven |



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
docker compose logs -f productos-service
```

Variables de entorno: [`infra/apps/.env.example`](../infra/apps/.env.example) (local) y
[`infra/aws/.env.example`](../infra/aws/.env.example) (AWS). Detalle completo en el
[README principal](../README.md).
