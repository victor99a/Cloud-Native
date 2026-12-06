# pedidos360-bff

Backend-For-Frontend: valida el JWT y los roles (`ADMIN`, `OPERADOR`, `CLIENTE`) y reparte las llamadas del frontend entre los microservicios.

| | |
|---|---|
| Puerto del contenedor | 8080 |
| Puerto en el host (local) | **8081** |
| Endpoints | `/api/pedidos`, `/api/productos`, `/api/analitica`, `/api/health` |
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
docker compose logs -f bff
```

Variables de entorno: [`infra/apps/.env.example`](../infra/apps/.env.example) (local) y
[`infra/aws/.env.example`](../infra/aws/.env.example) (AWS). Detalle completo en el
[README principal](../README.md).
