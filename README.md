# VYRAID

Plataforma compañera multi-juego. Los jugadores conectan cuentas oficiales, consultan estadísticas, inventario, partidas y desafíos, y comparan rendimiento cuando los datos son públicos o están autorizados.

Tres aplicaciones independientes comparten el mismo backend:

| App | Stack |
| --- | --- |
| `backend/` | Java 21, Spring Boot, Spring Security, JPA, OAuth2 client, PostgreSQL, Redis, OpenAPI |
| `web/` | Angular 19, TypeScript |
| `mobile/` | Flutter, Dart — Android `com.sentencia.sql.hub`, iOS `com.sentencia.sql.hub` |

Destiny 2 es la primera integración funcional (Bungie API + OAuth). League of Legends, Steam, VALORANT y Call of Duty quedan preparados con estados reales (`REQUIRES_CREDENTIALS`, `REQUIRES_APPROVAL`, `PLANNED`). Nada se presenta como operativo si faltan credenciales o aprobación.

## Requisitos

- JDK 21, Maven 3.8+
- Node 22+
- Flutter 3.5+ (estable)
- PostgreSQL 16
- Redis 7
- Credenciales de proveedor **solo en variables de entorno**, nunca en el código

## Configuración rápida

```bash
cp .env.example .env
# Edita .env con secretos propios. No subas .env al repositorio.
```

### PostgreSQL y Redis

Con Docker:

```bash
docker compose up -d postgres redis
```

Sin Docker, crea la base `vyraid` y un usuario con los valores de `.env.example`.

### Backend

```bash
cd backend
# Exporta las variables de .env o usa un fichero de entorno del sistema.
mvn spring-boot:run
```

API: `http://localhost:8080/api/v1`  
OpenAPI UI: `http://localhost:8080/api/v1/docs`  
JSON OpenAPI: `http://localhost:8080/api/v1/openapi`

### Angular

```bash
cd web
npm install
npm start
```

Abre `http://localhost:4200`. El proxy reenvía `/api` al backend.

### Flutter

```bash
cd mobile
flutter pub get
dart run flutter_launcher_icons
dart run flutter_native_splash:create
flutter run
```

API por defecto: `http://127.0.0.1:8080/api/v1`. En emulador Android usa:

```bash
flutter run --dart-define=API_BASE=http://10.0.2.2:8080/api/v1
```

#### Compilar Android

```bash
cd mobile
flutter build apk --release --dart-define=API_BASE=https://tu-api/api/v1
```

Application ID: `com.sentencia.sql.hub`.

#### Compilar iOS

```bash
cd mobile
flutter build ios --release --dart-define=API_BASE=https://tu-api/api/v1
```

Bundle Identifier: `com.sentencia.sql.hub`. Requiere Xcode en macOS.

## Variables de entorno

| Variable | Uso |
| --- | --- |
| `VYRAID_JWT_SECRET` | Firma HMAC de JWT (mín. 32 caracteres en producción) |
| `VYRAID_TOKEN_ENCRYPTION_KEY` | AES-GCM para tokens de proveedores |
| `VYRAID_CORS_ORIGINS` | Orígenes permitidos, separados por coma |
| `VYRAID_FRONTEND_URL` | Destino tras OAuth (web) |
| `POSTGRES_*` / `REDIS_*` | Infraestructura |
| `BUNGIE_API_KEY` / `BUNGIE_CLIENT_ID` / `BUNGIE_CLIENT_SECRET` | Destiny 2. Crea la app en https://www.bungie.net/en/Application |
| `BUNGIE_REDIRECT_URI` | Debe coincidir con la URL registrada: `/api/v1/integrations/bungie/callback` |
| `STEAM_API_KEY` | Steam Web API. https://steamcommunity.com/dev/apikey |
| `RIOT_API_KEY` | Riot. https://developer.riotgames.com/ — un producto de terceros en producción necesita Riot Sign On |

No hay API keys en Angular ni Flutter.

## Integraciones

### Destiny 2 — funcional

Proveedor: [Bungie API](https://bungie-net.github.io/multi/).

- OAuth oficial, tokens cifrados, renovación
- `GetMembershipsForCurrentUser`, `GetProfile` (personajes, inventario, equipo, progresión)
- `GetHistoricalStatsForAccount`, `GetActivityHistory`
- `GroupV2` para clan
- Manifiesto oficial para nombres e iconos de objetos
- Rate limit y caché Redis; la UI lee PostgreSQL, no Bungie, en cada navegación

### League of Legends — preparado

Endpoints públicos oficiales (`account-v1`, `summoner-v4`, `league-v4`, `match-v5`) si hay `RIOT_API_KEY`. Un producto comercial requiere aprobación y Riot Sign On. Sin clave, el catálogo muestra `REQUIRES_CREDENTIALS`.

### VALORANT — requiere aprobación

Los datos de jugador no están en la API pública de Riot sin asociación. El adaptador existe y permanece inactivo.

### Steam — perfiles públicos

OpenID 2.0 y consulta de perfil/juegos/logros públicos con `STEAM_API_KEY`. Respeta la privacidad de Steam: si el perfil oculta juegos, VYRAID lo indica.

### Call of Duty — planificado

No hay API oficial estable. No se usa scraping ni endpoints comunitarios no autorizados.

## Sincronización

- Manual: `POST /api/v1/sync/{accountId}`
- Programada cada 30 minutos, con intervalo mínimo y candado Redis
- Historial en `sync_history`
- Reintentos controlados y registro de error
- Las pantallas leen snapshots locales y muestran `lastSyncedAt`

## Seguridad

- JWT propio para sesiones VYRAID
- BCrypt para contraseñas locales
- Tokens de Bungie/Steam cifrados; nunca se guardan contraseñas de proveedores
- Autorización por usuario en cuentas, perfiles e historial
- Comparación solo con perfiles públicos o cuentas del propio usuario
- CORS restringido a orígenes configurados

## Identidad visual

Recursos en `branding/` (logo, símbolo, variantes claro/oscuro/mono, densidades Android/iOS/web). El icono y el splash de Flutter usan assets locales.

## Estructura del backend

Monolito modular por paquetes: `identity`, `users`, `games`, `connectedaccounts`, `profiles`, `statistics`, `inventory`, `equipment`, `matches`, `challenges`, `comparisons`, `integrations`, `synchronization`, `notifications`, `infrastructure`.

El contrato de integración es `GameAdapter` + `GameCapability`. Cada juego declara lo que realmente puede ofrecer.
