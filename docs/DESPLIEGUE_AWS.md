# Despliegue en AWS (AWS Academy Learner Lab)

Arquitectura desplegada en la nube para la EP6. Todo corre en la cuenta del Learner Lab
(región `us-east-1`).

```
Navegador ──HTTPS──► Amazon API Gateway (HTTP API "pedidos360-api-manager")  ◄── API Manager
                       │  GET /, GET /{proxy+}  ──────────────► EC2 apps :4200  (frontend nginx)
                       │  ANY /api/{proxy+}  [JWT authorizer] ─► EC2 apps :8080  (Spring Gateway → BFF → microservicios)
                       │
Navegador ──HTTPS──► Amazon Cognito (User Pool "pedidos360-tenant")            ◄── IDaaS (tenant + usuarios)
                       Hosted UI: login OAuth 2.0 / OIDC, Authorization Code + PKCE

EC2 "pedidos360-apps"      (t3.large) : 8 microservicios Spring Boot + frontend
Amazon RDS "pedidos360-db" (db.t3.micro): PostgreSQL 16 administrado, privado, cifrado, TLS  ◄── BD cloud
EC2 "pedidos360-messaging" (t3.large) : 3 Zookeeper + 3 brokers Kafka + Kafka UI + RabbitMQ (3 nodos, colas quorum)
```

> El Learner Lab limita las instancias a `t3.large` (8 GB), por eso la plataforma se divide en
> dos hosts. Los microservicios llegan a Kafka/RabbitMQ por la **IP privada** del host
> `messaging` (estable aunque se apague el lab).

## Recursos creados

| Recurso | Nombre / ID | Rol en la rúbrica |
|---------|-------------|-------------------|
| API Gateway (HTTP API) | `pedidos360-api-manager` — `https://<api-id>.execute-api.<región>.amazonaws.com` | API Manager; valida JWT (rechaza inválidos con 401) |
| JWT authorizer | `cognito-jwt` (issuer Cognito, audience = client id) | Validación de JWT en el API Manager |
| Cognito User Pool | `pedidos360-tenant` — `<región>_<id>` | Tenant del IDaaS |
| Cognito App client | `pedidos360-spa` — `<client-id>` (público, PKCE) | Login OIDC del frontend |
| Cognito domain | `https://pedidos360-<cuenta>.auth.<región>.amazoncognito.com` | Hosted UI |
| Grupos | `ADMIN`, `OPERADOR`, `CLIENTE` | Roles (claim `cognito:groups`) |
| EC2 | `pedidos360-apps` (EIP `<IP_APPS>`), `pedidos360-messaging` (EIP `<IP_MSG>`) | Backend + frontend desplegados |
| Security group | `pedidos360-sg` | 8080/4200 abiertos (API Gateway); 22/8091/15672 solo IP admin |
| Amazon RDS for PostgreSQL | `pedidos360-db` (`db.t3.micro`, 20 GB gp3, sin acceso público) | Base de datos cloud; el esquema lo crea Flyway al arrancar los servicios |
| Security group RDS | `pedidos360-rds-sg` | 5432 solo desde `pedidos360-sg` (las EC2) |

Las **IPs elásticas** mantienen las direcciones públicas fijas entre sesiones del lab, así las
integraciones del API Gateway no se rompen al reiniciar.

> Los IDs, IPs y URLs cambian en cada cuenta del lab: `deploy.sh` los muestra al terminar.
> Por eso este documento usa marcadores (`<api-id>`, `<client-id>`, `<IP_MSG>`, …) en lugar de valores reales.

### Credenciales

El repositorio **no contiene claves de AWS**:
- Claves de los usuarios de Cognito: `deploy.sh` las genera al azar la primera vez y las guarda en
  `infra/aws/.env.credenciales` (ignorado por git, permisos 600); los despliegues siguientes las reutilizan.
  Para fijarlas: `ADMIN_PASSWORD=... OPERADOR_PASSWORD=... CLIENTE_PASSWORD=... bash infra/aws/deploy.sh`.
- Clave maestra de RDS, clave de RabbitMQ, cookie de Erlang y secreto `X-Origin-Verify`: al azar, solo en
  el `.env` de las EC2.
- Credenciales del Learner Lab y PEM: solo en `~/.aws/credentials` y `~/.ssh` del PC que despliega.

## Volver a levantar todo (un solo comando)

Todo el despliegue está automatizado y es **idempotente** en `infra/aws/deploy.sh`:
crea lo que falta, reutiliza lo que existe y termina con una verificación de punta a punta.

1. Iniciar el Learner Lab → **AWS Details** → copiar el bloque *AWS CLI* en `~/.aws/credentials`
   (y, si es otra cuenta, descargar el **PEM** a `~/.ssh/labsuser.pem`).
2. Desde la raíz del repo, en Git Bash:
   ```bash
   bash infra/aws/deploy.sh               # cuenta nueva o cambios de código (~10-15 min)
   SKIP_CODE=1 bash infra/aws/deploy.sh   # misma cuenta, sesión nueva: solo enciende y verifica (~1 min)
   ```
3. El script imprime la URL del API Manager, los usuarios y las URLs de Kafka UI / RabbitMQ.
   Kafka UI corre en el host `messaging` con su propio compose (`docker-compose.kafka-ui.yml`),
   unido a la red del clúster `pedidos360-messaging-net`.

Qué resuelve solo:

| Caso | Qué hace el script |
|------|--------------------|
| Sesión nueva, misma cuenta | Enciende EC2 detenidas, agrega tu IP actual al security group, verifica 401/200 |
| Otra cuenta / otro taller | Crea SG, 2 EC2 + IPs elásticas, Cognito (pool, dominio, client, grupos, usuarios), API Gateway (authorizer JWT, integraciones, rutas), sube el código, genera `.env` y levanta todo |
| Cambios de código | Re-sube el código y reconstruye las imágenes, conservando las claves del `.env` |

El frontend **no tiene IDs de AWS compilados**: nginx genera `/config.json` al arrancar
desde variables de entorno (`AUTH_ISSUER`, `AUTH_CLIENT_ID`, `AUTH_LOGOUT_URL`), así que
la misma imagen sirve en cualquier cuenta.

Para borrar todo: `bash infra/aws/destroy.sh` (pide confirmación).

## Guion de demo (rúbrica EP6)

| Punto de la rúbrica | Qué mostrar |
|---------------------|-------------|
| Instancia de API Manager | Consola → API Gateway → `pedidos360-api-manager` (rutas, integraciones, stage `$default`). |
| Configuración que llama al backend | Ruta `ANY /api/{proxy+}` → integración HTTP `http://<IP_APPS>:8080/api/{proxy}`. |
| Frontend consume vía API Manager | Abrir la URL del API Gateway, iniciar sesión y navegar; en DevTools → Network todas las llamadas van a `…execute-api…/api/...`. |
| API Manager valida JWT | `curl -i <API>/api/pedidos` → **401**; con token inválido → **401**; con token válido → **200** (ver abajo). |
| Tenant IDaaS + usuarios | Consola → Cognito → User pools → `pedidos360-tenant` → Users / Groups. |
| OAuth 2.0 / OIDC + JWT válido | Botón "Iniciar sesión" → Hosted UI de Cognito → vuelta con `?code=` → token en `Authorization: Bearer`. Decodificar en jwt.io. |
| Backend y frontend desplegados | Consola EC2 (2 instancias running) + `docker compose ps`. |
| RabbitMQ 3 nodos en clúster | `http://<IP_MSG>:15672` → Overview → Nodes (rabbit@rabbitmq1/2/3); Queues → tipo `quorum`. |
| 3 colas + DLQ, exchanges direct/topic | RabbitMQ UI → Queues / Exchanges. |
| docker-compose en la nube | `docker compose -f docker-compose.messaging.yml ps` por SSH. |
| Kafka UI: 2 tópicos 3×3 | `http://<IP_MSG>:8091` → Topics. |

### Probar la validación de JWT desde la terminal

```bash
API=https://<api-id>.execute-api.us-east-1.amazonaws.com   # lo imprime deploy.sh
curl -i $API/api/pedidos                                         # 401 sin token
curl -i -H "Authorization: Bearer abc.def.ghi" $API/api/pedidos   # 401 token inválido

TOKEN=$(aws cognito-idp initiate-auth --auth-flow USER_PASSWORD_AUTH \
  --client-id <client-id> \
  --auth-parameters USERNAME=admin,PASSWORD="$(grep ^ADMIN_PASSWORD= infra/aws/.env.credenciales | cut -d= -f2)" \
  --query AuthenticationResult.AccessToken --output text)
curl -i -H "Authorization: Bearer $TOKEN" $API/api/pedidos        # 200
```
