# Property Hub — Proyecto Completo (con Auth, CI/CD y deploy scripts)

Este repo incluye:
- Backend: Node.js + Express + MongoDB + Socket.IO + Dialogflow + MercadoPago (sandbox) + Auth (JWT) + roles (user/owner/admin)
- Web: Next.js
- Mobile: Expo React Native
- Tests: Jest + Supertest (smoke tests example)
- CI: GitHub Actions (CI + deploy workflow)
- Dockerfile y Procfile (Heroku)
- Instrucciones para integrar Instagram/Facebook Messaging APIs y permisos necesarios.

## Archivos importantes
- `backend/` — servidor, modelos, rutas y tests
- `.github/workflows/` — CI and deploy workflows
- `Dockerfile`, `Procfile` — para Docker / Heroku
- `README.md` — este archivo

## Autenticación (JWT)
- Rutas: `/api/auth/register`, `/api/auth/login`
- Protegemos rutas con `Authorization: Bearer <token>` header.
- Roles soportados: `user`, `owner`, `admin`.
- Implementación básica en `backend/routes/auth.js` y middleware en `backend/middleware/auth.js`.

Recomendación: no uses la clave `JWT_SECRET` en código; configúrala en variables de entorno del servicio de despliegue (Vercel, Railway, Render, Heroku). See Vercel env docs. (https://vercel.com/docs/environment-variables).

## Integración real con Facebook / Instagram (mensajería y cross-posting)
Resumen de pasos mínimos para permitir mensajería empresarial con Instagram/Facebook (esta sección es una guía; revisar docs oficiales):

1. Crear una Facebook Developer App en https://developers.facebook.com y registrar tu app. Necesitarás configurar 'instagram_basic' y 'pages_messaging' / 'instagram_manage_messages' permissions.
2. Conectar una Facebook Page y enlazar una Instagram Professional account (Business/Creator) a la Page. Solo cuentas profesionales pueden usar Messaging APIs.
3. Obtener Access Tokens (Page access token / Instagram account access token). En desarrollo puedes usar tokens de prueba; para producción necesitarás revisar el proceso de revisión de permisos por Meta y verificar la app.
4. Mensajería: usar endpoints de Graph API para enviar/recibir mensajes. Ejemplo de endpoints y requisitos: `/{ig-user-id}/messages` y Graph API `message` object.
5. Webhooks: configurar un endpoint público para recibir eventos de mensajes (Facebook sends POSTs). Debes verificar el webhook with the verify token and subscribe the app to page events.
6. Permisos y revisión: para publicar o leer mensajes en producción necesitas solicitar revisión de permisos (instagram_manage_messages, pages_messaging). Para desarrollo puedes usar roles (admins/testers) en tu app.

**Importante**: la API exige que la cuenta de Instagram sea profesional y esté conectada a una página de Facebook. Consulta la documentación oficial para detalles y límites.

## CI / CD y despliegue: Vercel + Railway / Render / Heroku
- Web (Next.js) — recomendado deploy en Vercel. Configurá variables de entorno en el dashboard de Vercel.
- Backend — Railway o Render son opciones fáciles para Node.js. También podés usar Heroku (Procfile incluido) o desplegar vía Docker en cualquier PaaS.
- GitHub Actions: se incluyeron workflows básicos: `ci.yml` para tests y `deploy.yml` que ejecuta tests y usa `amondnet/vercel-action` para desplegar frontend.

## Tests
- Ejemplo básico con Jest + Supertest en `backend/tests/`.
- Ejecutar tests: `cd backend && npm test`

## Seguridad y producción
- Revisar límites y políticas de MercadoPago y Meta antes de usar en producción.
- Añadir rate limiting, validación, CORS restrictivo, protección contra CSRF si usas cookies, y monitorización.

---
## Recursos oficiales consultados
- Meta / Facebook Permissions & Graph API docs.
- Instagram Messaging / Graph API docs.
- JWT / Passport / jsonwebtoken tutorials.
- Vercel env & Next.js guides.
- Deploy guides: Heroku, Render, Railway overviews.
