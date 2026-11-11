# JustMutuals – API REST (backend para Angular)

Base URL: `http://localhost:8080/api`. Todas las peticiones y respuestas son JSON.

## Autenticación

- `register` y `login` devuelven `{ token, user }`.
- Guarda el `token` (p.ej. en `localStorage`) y envíalo en cada petición:
  `Authorization: Bearer <token>`. Lo más sencillo es un `HttpInterceptor`.
- Si una petición devuelve **401**, la sesión ha caducado o no es válida: redirige al login.
- Los errores devuelven `{ "message": "..." }` con el código HTTP correspondiente.

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| POST | `/auth/register` | `{ email, password, displayName, interests?, plans? }` | 201 `{ token, user }` · 409 si el email ya existe |
| POST | `/auth/login` | `{ email, password }` | `{ token, user }` · 401 |
| POST | `/auth/logout` | – | 204 |
| POST | `/auth/forgot-password` | `{ email }` | `{ message }` (siempre 200, no revela si el email existe) |
| POST | `/auth/reset-password` | `{ token, newPassword }` | `{ message }` · 400 si el enlace caducó o ya se usó |
| POST | `/auth/change-password` | `{ currentPassword, newPassword }` (requiere sesión) | `{ token, user }` con un token **nuevo** (las demás sesiones se cierran) · 400 si la actual no es correcta |

**Olvidé mi contraseña:** el email contiene un enlace a
`RESET_PASSWORD_URL?token=XXX` (por defecto `http://localhost:4200/reset-password?token=XXX`).
Crea esa ruta en Angular, lee el `token` de los query params y llama a `/auth/reset-password`.
El enlace caduca en 30 minutos, es de un solo uso y al usarlo se cierran todas las sesiones del usuario.

## Perfil, gustos y planes

Cada usuario tiene **gustos** (`interests`, p.ej. "senderismo", "cine") y **planes** que le gustaría hacer
(`plans`, p.ej. "hacer una ruta", "ir a un concierto"). Se guardan en minúsculas, sin duplicados,
máximo 20 de cada, y se devuelven ordenados alfabéticamente.

`user.profileComplete` es `false` mientras no tenga al menos un gusto y un plan: úsalo para llevarle
a una pantalla de onboarding tras el registro.

| Método | Ruta | Body / Query | Respuesta |
|---|---|---|---|
| GET | `/users/me` | – | `MyProfile` |
| PUT | `/users/me` | `{ displayName, bio?, birthDate? (yyyy-MM-dd), city?, interests[], plans[] }` (gustos y planes obligatorios, mín. 1) | `MyProfile` |
| PUT | `/users/me/location` | `{ latitude, longitude }` (usa `navigator.geolocation`) | `MyProfile` |
| GET | `/users/{id}` | – | `PublicProfile` (sin email ni coordenadas) |
| GET | `/users/interests/popular` | – | `[{ value, users }]` sugerencias para autocompletar |
| GET | `/users/plans/popular` | – | `[{ value, users }]` |

```ts
interface MyProfile {
  id: string; email: string; displayName: string; bio: string | null;
  birthDate: string | null; age: number | null; city: string | null;
  interests: string[]; plans: string[]; hasLocation: boolean; profileComplete: boolean;
}
```

## Gente cercana

`GET /users/nearby?radiusKm=25&interest=cine&plan=ir al cine` (todos los parámetros opcionales;
radio por defecto 25 km, máximo 300). Devuelve 409 si el usuario aún no ha enviado su ubicación.

Orden: primero quien tiene más en común (`score` = gustos comunes + planes comunes), y a igualdad, el más cercano.
Nunca se exponen coordenadas, solo `distanceKm` redondeada.

```ts
interface NearbyUser {
  id: string; displayName: string; bio: string | null; age: number | null; city: string | null;
  interests: string[]; plans: string[];
  sharedInterests: string[]; sharedPlans: string[]; score: number; distanceKm: number;
}
```

## Chat 1 a 1

| Método | Ruta | Body / Query | Respuesta |
|---|---|---|---|
| GET | `/chats` | – | `ConversationSummary[]` (más recientes primero, con `unread`) |
| POST | `/chats` | `{ userId }` | `ConversationSummary` (devuelve el existente si ya había chat) |
| GET | `/chats/{id}` | – | `ConversationSummary` |
| GET | `/chats/{id}/messages` | `afterId?` | `Message[]` (sin `afterId`: últimos 100; marca como leídos los recibidos) |
| POST | `/chats/{id}/messages` | `{ content }` (máx. 2000) | 201 `Message` |

```ts
interface ConversationSummary { id: string; otherUserId: string; otherUserName: string;
  lastMessage: string | null; lastMessageAt: string | null; unread: number; }
interface Message { id: number; senderId: string; mine: boolean; content: string; createdAt: string; read: boolean; }
```

Para tiempo real, haz polling cada 3 s con `afterId` = id del último mensaje recibido
(p.ej. `interval(3000).pipe(switchMap(...))` de RxJS). Para el contador global de no leídos, suma
`unread` de `GET /chats`.

## Grupos de WhatsApp

| Método | Ruta | Body / Query | Respuesta |
|---|---|---|---|
| GET | `/groups` | `interest?`, `q?` (texto libre), `radiusKm?` | `Group[]` |
| POST | `/groups` | `{ name, description?, inviteLink, interest, city?, useMyLocation? }` | 201 `Group` · 409 si el enlace ya está publicado |
| DELETE | `/groups/{id}` | – | 204 · 403 si no eres quien lo publicó |

- `inviteLink` debe ser `https://chat.whatsapp.com/...`.
- `interest` es el tema del grupo: puede ser un gusto o un plan.
- `useMyLocation: true` → grupo local situado en la ubicación del creador; si no, es un grupo online.
- Con `radiusKm` se devuelven los grupos locales dentro del radio **más** los grupos online.
- Orden: primero los que encajan con tus gustos o planes (`matchesMe`), luego por distancia.

```ts
interface Group { id: string; name: string; description: string | null; inviteLink: string;
  interest: string; city: string | null; distanceKm: number | null; matchesMe: boolean;
  mine: boolean; ownerName: string; createdAt: string; }
```

## Configuración (variables de entorno)

| Variable | Por defecto |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/justmutuals?createDatabaseIfNotExist=true...` |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / vacío |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` (separadas por comas) |
| `RESET_PASSWORD_URL` | `http://localhost:4200/reset-password` |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | sin SMTP → el enlace de recuperación se escribe en el log |

Las tablas se crean solas al arrancar (`ddl-auto=update`).

## Levantar con Docker

```bash
docker compose up -d --build     # MySQL + API + Mailpit
docker compose logs -f app       # logs del backend
docker compose down              # parar (con -v borra tambien los datos de MySQL)
```

- API: `http://localhost:8080/api`
- MySQL: `localhost:3307` (usuario/contraseña `justmutuals`/`justmutuals`, root/`root`)
- Mailpit: `http://localhost:8025` — aquí llegan los emails de "olvidé mi contraseña"

Para cambiar puertos, credenciales o usar un SMTP real, copia `.env.example` a `.env`.
