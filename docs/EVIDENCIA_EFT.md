# Evidencia de la EFT DSY1107: Pedidos360 v1.4.1

Evidencia de que el sistema cumple los 12 indicadores de la rúbrica, **ejecutándose en AWS** (Learner Lab, 2026-12-04).

- **Validación completa:** cada indicador se probó con operaciones reales contra el entorno desplegado. Resultado: **0 fallas**. Salida completa en [`evidencia/validacion-rubrica-aws.txt`](evidencia/validacion-rubrica-aws.txt).
- **Pruebas automatizadas:** 101 del backend en los 8 servicios y 24 del frontend, todas en verde. El build de producción del frontend compila sin errores.
- **Videos** (de 30 a 56 s): adjuntos al [release v1.4.1](https://github.com/victor99a/Cloud-Native/releases/tag/v1.4.1). Ver [§3](#3-videos).

Los identificadores de AWS (user pool, client, endpoints e IPs) se reemplazaron por `<...>`: el entorno del Learner Lab es temporal y esos valores cambian en cada despliegue.

---

## 1. Resumen por indicador

| # | Indicador de la rúbrica | Peso | Evidencia en AWS | Dónde está en el código |
|---|---|---|---|---|
| 1 | Backend completo y sin errores | 11 % | 8 servicios compilan; 101 pruebas, 0 fallos. Errores de cliente con su código correcto: 404, 409 y 400, nunca 500 | `pedidos360-*/src/test`, `GlobalExceptionHandler` de cada servicio |
| 2 | Frontend completo y sin errores | 9 % | Build de producción OK; 24 pruebas; todas las vistas funcionan, también en celular y tablet ([01](#01)–[07](#07)) | `pedidos360-frontend/src/app/features/*` |
| 3 | Frontend integrado con el IDaaS | 6 % | Login OIDC con Amazon Cognito (Authorization Code + PKCE S256); los 3 usuarios del tenant obtienen token ([01](#01), [06](#06)) | `core/auth/auth-config.ts`, `auth.service.ts`, `core/interceptors/auth.interceptor.ts` |
| 4 | Backend valida el JWT | 6 % | 401 sin token, con token alterado o con ID token; 403 con rol insuficiente; 403 si se salta el API Manager ([06](#06)) | `pedidos360-gateway/.../config/SecurityConfig.java`, `AccessTokenValidator.java`; `pedidos360-bff/.../config/SecurityConfig.java` (`@PreAuthorize`) |
| 5 | Base de datos cloud | 6 % | Amazon RDS PostgreSQL 16 privada y cifrada; CRUD completo vía API (201/200/200/204 y 404 tras borrar); Flyway con 3 migraciones ([05](#05)) | `entity/*`, `repository/*Repository.java`, `db/migration/V*__*.sql`, `application.yml` (`spring.datasource`, `sslmode=require`) |
| 6 | Clúster RabbitMQ con docker-compose | 8 % | 3 nodos en clúster; tolera la caída de uno ([08](#08)–[11](#11)) | `infra/aws/docker-compose.messaging.yml`, `infra/apps/docker-compose.yml` |
| 7 | Microservicios producen y consumen en colas | 12 % | El pedido PED-000005 se procesó en notificaciones, tickets y documentos (`RECIBIDO → PROCESADO_OK`), incluso con un nodo caído ([11](#11)) | Productor: `pedidos-service/.../messaging/PedidoEventPublisher.java`. Consumidores: `consumer-service/.../{notifications,tickets,documents}/consumer/*` |
| 8 | DLQ con registro en logs | 6 % | Un mensaje inválido se rechazó, pasó a la DLQ y el monitor lo registró con su contexto, archivándolo con `x-death` ([12](#12), [13](#13)) | `consumer-service/.../messaging/RechazoMensaje.java`, `deadletter/DeadLetterQueueMonitor.java` |
| 9 | Administrador de RabbitMQ | 6 % | Crea cola, exchange y binding (201/201/201) y los elimina (200/204/204); 401 sin token, 403 con rol cliente | `pedidos360-admin-service/.../controller/RabbitAdminController.java`, `service/RabbitAdminService.java` |
| 10 | Kafka con 3 ZooKeeper + 3 brokers | 15 % | 6 contenedores sanos; ZooKeeper con 1 líder y 2 seguidores; 3 brokers con 177/177 réplicas en sincronía ([14](#14)) | `infra/aws/docker-compose.messaging.yml`; Kafka UI en `infra/aws/docker-compose.kafka-ui.yml` |
| 11 | Microservicios producen y consumen en tópicos | 10 % | El evento de PED-000005 se publicó y lo consumió el grupo de alertas; 4 grupos de consumidores estables ([15](#15), [16](#16), [04](#04)) | Productor: `pedidos-service/.../messaging/PedidoEventKafkaProducer.java`. Consumidores: `analytics-service/.../consumer/*`, `consumer-service/.../streaming/consumer/PedidoAlertasConsumer.java` |
| 12 | Administrador de Kafka | 5 % | Crea un tópico de 3×3 (201), modifica `retention.ms` (200), sube a 6 particiones (200) y lo elimina (204); 401 sin token | `pedidos360-kafka-admin-service/.../controller/KafkaAdminController.java`, `service/KafkaAdminService.java` |

**Aspectos formales:** el código está en GitHub con ramas por funcionalidad, pull requests hacia `develop`, releases a `main` con tag (v1.0.0 → v1.4.1) y [`CHANGELOG.md`](../CHANGELOG.md).

---

## 2. Capturas

Todas se tomaron sobre el entorno desplegado en AWS.

### Frontend e IDaaS

<a id="01"></a>**01 · Login con Amazon Cognito (OIDC + PKCE).** La app redirige al login del tenant `pedidos360-tenant`.
![Login Cognito](evidencia/01_login_cognito_oidc.jpg)

<a id="02"></a>**02 · Dashboard del administrador** después del login.
![Dashboard](evidencia/02_dashboard_admin.jpg)

<a id="03"></a>**03 · Creación de un pedido.** La llamada va con el JWT por API Gateway hasta pedidos-service.
![Crear pedido](evidencia/03_crear_pedido.jpg)

<a id="04"></a>**04 · Analítica en tiempo real**, alimentada por los consumidores de Kafka.
![Analítica](evidencia/04_analitica_tiempo_real_kafka.jpg)

<a id="05"></a>**05 · CRUD de productos sobre Amazon RDS.** El operador creó el producto MON-1901.
![Productos](evidencia/05_productos_crud_rds.jpg)

<a id="06"></a>**06 · Control de acceso por rol.** El cliente no ve Productos y no puede cambiar estados.
![Rol cliente](evidencia/06_rol_cliente_sin_permiso.jpg)

<a id="07"></a>**07 · Responsive en un celular**: menú lateral y listado en tarjetas.
![Responsive](evidencia/07_responsive_movil.jpg)

### RabbitMQ: clúster, colas y DLQ

<a id="08"></a>**08 · Clúster de 3 nodos** en la consola de administración.
![3 nodos](evidencia/08_rabbitmq_cluster_3_nodos.jpg)

<a id="09"></a>**09 · Se detiene `rabbitmq1`:** el nodo queda caído y los otros 2 siguen atendiendo.
![Nodo caído](evidencia/09_rabbitmq_nodo_caido.jpg)

<a id="10"></a>**10 · Las 7 colas quorum siguen disponibles** con el nodo caído.
![Colas quorum](evidencia/10_rabbitmq_colas_quorum.jpg)

<a id="11"></a>**11 · Producción y consumo con un nodo caído.** El pedido PED-000007 (HTTP 201) se recibe y procesa en notificaciones y tickets.
![Consumo](evidencia/11_consumo_con_nodo_caido.jpg)

<a id="12"></a>**12 · DLQ registrada en el log.** El mensaje inválido es rechazado y `DeadLetterQueueMonitor` registra la cola original, el motivo, el exchange y el `correlationId`.
![DLQ log](evidencia/12_dlq_log_monitor.jpg)

<a id="13"></a>**13 · Mensaje archivado** en `pedidos360.dlq.archivo` con sus headers `x-death`, conservado 7 días.
![DLQ archivo](evidencia/13_dlq_archivo_x_death.jpg)

### Kafka (Kafka UI)

<a id="14"></a>**14 · 3 brokers** en línea, con todas las réplicas en sincronía.
![Brokers](evidencia/14_kafka_ui_3_brokers.jpg)

<a id="15"></a>**15 · Tópicos de 3 particiones y 3 réplicas**: eventos, métricas (compactado) y DLT.
![Tópicos](evidencia/15_kafka_ui_topicos_3x3.jpg)

<a id="16"></a>**16 · 4 grupos de consumidores estables**: alertas, analytics, dlt-monitor y reporting.
![Consumer groups](evidencia/16_kafka_ui_consumer_groups.jpg)

---

## 3. Videos

Adjuntos al [release v1.4.1](https://github.com/victor99a/Cloud-Native/releases/tag/v1.4.1), en la sección *Assets*.

| Video | Duración | Qué muestra | Indicadores |
|---|---|---|---|
| `01_login_cognito_y_pedido.mp4` | 52 s | Login con Cognito, creación y avance de un pedido, Analítica en vivo | 2, 3, 11 |
| `02_productos_catalogo_rds.mp4` | 45 s | El operador crea un producto y ajusta su stock (RDS) | 2, 5 |
| `03_rol_cliente_permisos.mp4` | 32 s | Restricciones del rol cliente | 3, 4 |
| `04_responsive_movil.mp4` | 41 s | La app en un celular | 2 |
| `05_responsive_tablet.mp4` | 30 s | La app en una tablet | 2 |
| `06_rabbitmq_caida_nodo.mp4` | 56 s | Se detiene un nodo, el pedido se procesa igual y el nodo se reincorpora | 6, 7 |
| `07_rabbitmq_dlq.mp4` | 43 s | Mensaje inválido → DLQ → log del monitor → archivo con `x-death` | 8 |

---

## 4. Cómo reproducir la validación

1. Desplegar con `bash infra/aws/deploy.sh` (ver [`DESPLIEGUE_AWS.md`](DESPLIEGUE_AWS.md)). El script termina verificando: frontend, 401 sin token o con token inválido, 200 con token válido, catálogo en RDS y 403 directo a la EC2.
2. Pruebas: `mvn test` en cada `pedidos360-*` y `npm run test:ci` en `pedidos360-frontend`.
3. Los comandos de cada indicador (curl contra la API y los administradores, `rabbitmqctl` y `docker compose ps` en las EC2) están en [`DESPLIEGUE_AWS.md`](DESPLIEGUE_AWS.md) y [`CREDENCIALES_DEMO.md`](CREDENCIALES_DEMO.md).
