# pedidos360-frontend

SPA en **Angular 18** de Pedidos360. El inicio de sesión usa el IDaaS con OAuth 2.0 / OpenID Connect
(Authorization Code + PKCE): Keycloak en local y Amazon Cognito en AWS. Todas las llamadas van al
API Gateway con `Authorization: Bearer <JWT>`.

| | Local | AWS |
|---|---|---|
| URL de la app | http://localhost:4200 | la imprime `infra/aws/deploy.sh` |
| API Gateway | http://localhost:8080 | Amazon API Gateway (URL de `deploy.sh`) |
| IDaaS | Keycloak http://localhost:8090 (realm `pedidos360`) | Amazon Cognito (Hosted UI) |

**Usuarios de prueba** (local): `admin` / `admin123`, `operador` / `operador123`,
`cliente` / `cliente123`. Los de la nube se describen en [`docs/CREDENCIALES_DEMO.md`](../docs/CREDENCIALES_DEMO.md).

## Comandos

```bash
npm ci
npm start                                 # ng serve -> http://localhost:4200 (necesita el backend arriba)
npm run build                             # ng build
npx ng build --configuration production   # build de producción (dist/)
npm run test:ci                           # pruebas unitarias en Chrome headless
```

Con Docker, el frontend se levanta junto con todo el sistema:

```bash
cd ../infra/apps && cp .env.example .env && docker compose up --build -d
```

## Configuración

- Desarrollo: `src/app/environments/environment.ts` (issuer de Keycloak, `clientId` `pedidos360-spa` y URL del gateway).
- Contenedor / nube: al arrancar, nginx genera `/config.json` a partir de las variables `API_BASE_URL`,
  `AUTH_ISSUER`, `AUTH_CLIENT_ID`, `AUTH_SCOPE`, `AUTH_REQUIRE_HTTPS` y `AUTH_LOGOUT_URL`
  (ver `docker/40-runtime-config.sh`). Así la misma imagen sirve para cualquier cuenta.

Estructura: `src/app/core` (auth, config, interceptors, services), `features` (dashboard, pedidos,
productos, analítica) y `shared`.
