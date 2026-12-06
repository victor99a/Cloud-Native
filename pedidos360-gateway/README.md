# pedidos360-gateway

API Gateway (Spring Cloud Gateway): es el único punto de entrada al backend. Valida el JWT del IDaaS (Keycloak en local, Cognito en AWS) y el secreto de origen, y enruta las peticiones hacia el BFF.

| | |
|---|---|
| Puerto del contenedor | 8080 |
| Puerto en el host (local) | **8080** |
| Endpoints | `/api/**` → BFF |
| Stack | Java 21 · Spring Boot 3.3 · Maven |

El frontend llama solo a este servicio: `http://localhost:8080/api/...` (sin token responde **401**).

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
docker compose logs -f gateway
```

Variables de entorno: [`infra/apps/.env.example`](../infra/apps/.env.example) (local) y
[`infra/aws/.env.example`](../infra/aws/.env.example) (AWS). Detalle completo en el
[README principal](../README.md).
