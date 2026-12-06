# Changelog — Pedidos360

## Sin publicar

### Entrega EFT (formato solicitado por el docente)
- `infra/rabbitmq/docker-compose.yml`: compose independiente con el clúster RabbitMQ de 3 nodos.
- `infra/kafka/docker-compose.yml`: compose independiente con 3 Zookeeper, 3 brokers, `kafka-init` y Kafka UI.
- README breve en cada carpeta (frontend, los 8 microservicios, `infra/rabbitmq` e `infra/kafka`) y una
  sección "Inicio rápido" en el README principal con puertos, URLs, comandos y usuarios de prueba.
- `.env.example` con los usuarios de prueba del IDaaS (Keycloak local; Cognito sin claves reales) y
  nuevos `.env.example` en `infra/rabbitmq` e `infra/kafka`.
- `docs/GUIA_DE_ESTUDIO_EP5.pdf` versionado; `presentation/` queda fuera de git (archivos pesados).

### Documentación
- `docs/EVIDENCIA_EFT.md`: evidencia de los 12 indicadores de la rúbrica validados en AWS (0 fallas), con 16 capturas
  en `docs/evidencia/` y la salida de la validación sin identificadores de AWS. Los 7 videos están adjuntos al release v1.4.1.
- README: sección final "Evidencia de la EFT".

## v1.4.1 — 2026-12-04

Corrección detectada en la validación en vivo de la rúbrica en AWS (#44).

### Backend
- BFF: los errores de cliente de los microservicios se propagan con su código y mensaje (404 no encontrado,
  409 SKU duplicado, 400 validación). Antes el BFF respondía **500** en todos esos casos, por ejemplo al pedir
  un producto o pedido inexistente vía API Manager. Un error interno del microservicio responde 502 y un
  servicio caído, 503 (101 pruebas de backend).

## v1.4.0 — 2026-12-04

Cierre de la auditoría de la EFT (#33–#41), desplegado y validado de punta a punta en AWS.

### Aspectos formales
- `deploy.sh` ya no trae claves por defecto para los usuarios de Cognito: las genera al azar la primera vez,
  las guarda en `infra/aws/.env.credenciales` (ignorado por git, permisos 600, excluido del paquete que se
  sube a las EC2) y las reutiliza; se pueden fijar con `ADMIN_PASSWORD`/`OPERADOR_PASSWORD`/`CLIENTE_PASSWORD`.
- La documentación deja de publicar IDs reales de la cuenta AWS (URL del API Gateway, User Pool, client id,
  número de cuenta, IPs elásticas) y claves de Cognito: usa marcadores y explica de dónde obtenerlos.
- `ESTADO_Y_CONTEXTO.md` refleja los 10 pasos actuales de `deploy.sh`; `guia.md` el clúster de 3 nodos;
  los documentos de EP3/EP4/EP5 se marcan como históricos y remiten al README.

### Calidad
- Frontend: pruebas unitarias con Karma + Jasmine (`npm test`, `npm run test:ci`): interceptor JWT, guards,
  roles de Cognito/Keycloak, flujo PKCE, manejo de errores HTTP y refresco de Analítica (24 specs).
- Corregido: al cerrar sesión desde Analítica aparecía por 1-2 s "No se pudieron cargar las métricas" (el
  refresco cada 3 s consultaba sin token durante la redirección). Ahora no consulta sin sesión, y un refresco
  silencioso fallido conserva los datos en pantalla en lugar de reemplazarlos por el error.
- Backend: `ProductoControllerTest` y `PedidoControllerTest` cubren las rutas de error de la API (96 pruebas en total).
- Corregido: un SKU duplicado (o eliminar un producto usado en pedidos) respondía **500**; ahora **409**.
  Un JSON mal formado o un estado desconocido respondía 500; ahora **400**.
- Corregido: la API aceptaba descripciones de hasta 500 caracteres pero la columna era `VARCHAR(255)`
  (migración `V3` de productos-service).
- Limpieza: se eliminan `material.module.ts` (vacío y sin uso) y los `.gitkeep` de carpetas sin contenido.

### Seguridad
- `admin-service` y `kafka-admin-service` validan el JWT del IDaaS (firma, issuer, audience, solo access tokens)
  y exigen rol `ADMIN` en toda su API: 401 sin token, 403 con otro rol. Solo `/actuator/health` es público.

### Mensajería
- `deploy.sh` actualiza despliegues existentes sin romper el clúster: recrea en `pedidos360-messaging-net` los
  contenedores que quedaron en la red antigua, une `rabbitmq3` a mano si el peer discovery falla y detiene el
  `consumer-service` anterior antes de borrar las colas clásicas (si no, las volvía a declarar como clásicas).
  Validado en AWS: 7 colas quorum en 3 nodos; con `rabbitmq1` detenido los pedidos se siguen procesando.
- **Kafka UI** pasa a su propio docker-compose (`docker-compose.kafka-ui.yml`, local y AWS), unido como red
  externa al clúster de 3 ZK + 3 brokers; `deploy.sh` la levanta en el host messaging.
- **Monitor de DLQ** (`DeadLetterQueueMonitor`): registra cada mensaje muerto con el contexto de `x-death` y lo
  archiva en `pedidos360.dlq.archivo` (7 días) para su revisión.
- **RabbitMQ de 3 nodos con colas quorum**: todas las colas (negocio, DLQ y archivo) se replican con Raft en los
  3 nodos y toleran la caída de cualquiera. `deploy.sh` elimina las colas clásicas de despliegues anteriores.

### Base de datos cloud
- En AWS la base de datos pasa a **Amazon RDS for PostgreSQL** (`pedidos360-db`, `db.t3.micro`, privada,
  cifrada, conexión con TLS `sslmode=require`), en lugar del contenedor PostgreSQL de la EC2 de apps.
- `deploy.sh` crea la RDS y su security group (`pedidos360-rds-sg`: 5432 solo desde las EC2), la enciende si
  estaba detenida, escribe `DB_HOST` en el `.env` y verifica el catálogo vía API. `destroy.sh` la elimina.
- Los servicios con base de datos corren en AWS con el perfil `prod`.
- **Flyway** versiona el esquema (`src/main/resources/db/migration`) de `pedidos-service`, `productos-service`
  y `analytics-service`, cada uno con su propio historial (`flyway_schema_history_<servicio>`); Hibernate pasa
  a `ddl-auto: validate` también en `dev`. `productos-service` carga un catálogo inicial de 5 productos.
- Los tests corren las mismas migraciones sobre H2 en modo PostgreSQL y validan el esquema contra las entidades.

## v1.3.1 — 2026-11-22

Mejoras de UX y diseño responsivo del frontend (#30).

### Repositorio
- `CLAUDE.md` deja de versionarse (queda solo como archivo local, en `.gitignore`).

### Frontend
- Móvil: las tablas de Pedidos, Productos y Analítica se apilan como tarjetas (≤ 640 px); antes la columna
  Total y los botones de stock quedaban fuera de la pantalla.
- Los botones para cambiar o cancelar un pedido solo se muestran a ADMIN y OPERADOR (misma regla del BFF);
  el rol CLIENTE ve una nota en lugar de recibir un 403.
- Cancelar un pedido pide confirmación.
- Un error en una acción (crear, cambiar estado, ajustar stock) se muestra como aviso cerrable sin ocultar los
  datos, con el motivo (`ErrorHandlerService`: 401/403/400…).
- Botones bloqueados con spinner mientras hay una escritura en curso (evita doble envío).
- Idioma `es-CL`: montos `$899.990` y fechas `dd-MM-yyyy`; estados con nombre legible ("En preparación").
- Contraste WCAG AA en badges y mensajes de error; objetivos táctiles ≥ 40 px; favicon.

## v1.3.0 — 2026-11-19

### Documentación
- README reestructurado: estructura del repositorio, componentes y puertos, y secciones detalladas de
  **IDaaS** (Authorization Code + PKCE, cadena de validación del JWT, anatomía del token, permisos por rol),
  **RabbitMQ** (clúster, topología, ciclo de vida del mensaje con ACK/DLQ, admin) y **Kafka** (clúster HA,
  tópicos y particiones, flujo de streaming, consumer groups, DLT, configuración, admin, observabilidad),
  con diagramas Mermaid.
- `docs/CREDENCIALES_DEMO.md`: usuarios de prueba de la app (Cognito y Keycloak) y matriz de permisos.
- Decisión registrada: PostgreSQL se mantiene en la EC2 de apps.

### Seguridad
- Gateway y BFF aceptan solo access tokens: un ID token (Cognito `token_use=id`, Keycloak `typ=ID`) se
  rechaza con 401 aunque tenga firma, issuer y audience válidos.

### Analítica (auditoría)
- El BFF expone `GET /api/analitica/reporting` (vista materializada del tópico compactado de métricas): existía
  en analytics-service y estaba documentado, pero no era alcanzable a través del API Manager.
- La vista de reporting oculta los estados que quedaron sin pedidos, igual que el resumen.
- La vista de reporting se reconstruye al arrancar releyendo el tópico compactado desde el inicio
  (`ConsumerSeekAware`); antes quedaba vacía tras un reinicio hasta la siguiente métrica.
- BFF: una ruta inexistente responde 404 (antes 500).

### Higiene (auditoría)
- `.gitignore` raíz: ignora `.env`/`.env.*` en cualquier nivel (excepto `.env.example`), llaves `*.pem`/`*.key`,
  logs y temporales.
- Kafka: se eliminan de los `application.yml` de pedidos y analytics las propiedades `spring.kafka.producer/consumer`
  que no tenían efecto (cada servicio define su `ProducerFactory`/`ConsumerFactory`); la configuración del cliente
  queda en un solo lugar (`KafkaProducerConfig`/`KafkaConsumerConfig`).
- Frontend: se elimina el script `npm test`, que apuntaba a un target inexistente.

## v1.2.0 — 2026-11-19

Cierre de los pendientes P2 de la auditoría, desplegado y validado en AWS.

### Seguridad y consistencia (P2)
- API Manager obligatorio: API Gateway agrega el encabezado secreto `X-Origin-Verify` y el gateway de
  Spring responde 403 a toda petición `/api/**` que no lo trae. Llamar directo a la EC2 (`:8080`) ya no
  se salta el API Manager. `deploy.sh` genera el secreto, lo reutiliza si ya existe y verifica el 403.
- Número de pedido derivado del id (`PED-%06d`): ya no se repite tras eliminar pedidos (antes `count()+1`).
- DLT compartida documentada como decisión de diseño (el origen viaja en los encabezados `kafka_dlt-*`).
- Lag "N/A" en Kafka UI: lo causaba un grupo vacío de consola creado durante la auditoría; ya no existe
  y los 4 grupos muestran lag 0.

## v1.1.0 — 2026-11-19

Endurecimiento de la mensajería (pendientes P1 de la auditoría), desplegado y validado en AWS.

### Mensajería (P1)
- RabbitMQ: publisher confirms y returns activados de verdad (`publisher-confirm-type: correlated`,
  `publisher-returns: true`); antes los callbacks del `RabbitTemplate` nunca se ejecutaban.
- RabbitMQ: los servicios conocen los 2 nodos del clúster (`RABBITMQ_ADDRESSES`) y reparten sus
  conexiones entre ellos (`address-shuffle-mode: random`); si un nodo cae, reconectan al otro.
  Limitación: las colas son *classic* y residen en `rabbitmq1`; para que sobrevivan a la caída de un
  nodo se necesitan colas quorum, que requieren al menos 3 nodos.
- Consumidores RabbitMQ: un error transitorio se reintenta una sola vez; si el mensaje ya fue reentregado
  va a la DLQ (antes podía reencolarse para siempre).
- Eventos de pedido publicados solo después del commit de la transacción (no se anuncian pedidos revertidos).
- `pedidos360.analitica.metricas`: `cleanup.policy=compact,delete` para que `retention.ms` (30 días) aplique;
  `kafka-init` alinea la configuración también en clústeres ya existentes.

## v1.0.0 — 2026-11-19

Primera versión estable, desplegada y validada en AWS (EP5 + EP6).

### Nube (AWS)
- API Manager: Amazon API Gateway (HTTP API) con authorizer JWT de Cognito en `/api/*`.
- IDaaS: Amazon Cognito (`pedidos360-tenant`, usuarios admin/operador/cliente por grupo).
- Despliegue idempotente con `infra/aws/deploy.sh` (y `destroy.sh`) en 2 EC2 (mensajería y apps).
- Frontend con configuración OIDC en tiempo de ejecución (`/config.json`): la misma imagen sirve
  para cualquier cuenta o tenant.

### Mensajería
- RabbitMQ: clúster de 2 nodos, 3 colas + 3 DLQ, exchanges direct/topic/dlx.
  El administrador ahora también **elimina bindings** (`DELETE /api/v1/admin/bindings`).
- Kafka: 3 Zookeeper + 3 brokers, tópicos `pedidos360.pedidos.eventos` y
  `pedidos360.analitica.metricas` (3 particiones × 3 réplicas) + DLT, Kafka UI,
  administrador programático (tópicos, particiones, consumer groups, offsets y lag).

### Analítica (corrección)
- Cada pedido cuenta **una sola vez**, en su estado actual: un cambio de estado resta 1 al
  estado anterior y suma 1 al nuevo, una eliminación descuenta y los eventos repetidos
  (mismo `eventId`) se ignoran. Antes, cada evento sumaba de nuevo e inflaba los totales.
- `PedidoEvent` incorpora `eventId`, `tipoEvento` (`PEDIDO_CREADO`, `ESTADO_ACTUALIZADO`,
  `PEDIDO_ELIMINADO`) y `ocurridoEn`.
- Alertas: el alto valor se alerta solo al crear el pedido; las eliminaciones no alertan.

### Calidad
- 46 pruebas automatizadas en los 8 microservicios (`mvn clean verify`).

### Pendientes conocidos (no bloquean la versión)
- (Resueltos en v1.1.0: confirms, nodos, reintentos, after-commit y política del tópico.)
- Restringir el puerto 8080 de la EC2 de apps al API Gateway (VPC Link).
- La numeración `PED-NNNNNN` usa `count()+1` y puede repetirse tras eliminar pedidos intermedios.
