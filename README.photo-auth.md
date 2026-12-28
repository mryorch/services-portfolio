# Microservicios Java: gestión de fotografías (AWS S3) y login (JWT)

Dos microservicios Spring Boot sobre **Java 17** con base de datos **H2 en memoria**.

| Servicio | Puerto | Descripción |
|---|---|---|
| [`auth-service`](auth-service) | 8084 | Registro y login con usuario/contraseña; emite JWT (HS256) |
| [`photo-service`](photo-service) | 8083 | Subida/listado/borrado de fotos: ficheros en **AWS S3**, metadatos en BD |

```
 cliente ──login──► auth-service ──► JWT
    │
    └──Bearer JWT──► photo-service ──► S3 (ficheros)  +  H2 (metadatos)
```
`photo-service` valida los JWT con el mismo secreto que `auth-service` (sin llamadas entre servicios).

## Características
**auth-service**
- Contraseñas con **BCrypt**; política mínima (8–72 caracteres, letra + número).
- Mensaje de error genérico (no revela si el usuario existe) y comparación de relleno para igualar tiempos.
- **Bloqueo temporal** tras 5 intentos fallidos (15 min, configurable) → HTTP 423.
- Endpoint `/me` protegido con el propio JWT.

**photo-service**
- Subida multipart validando tamaño, tipo declarado **y firma real del fichero** (magic bytes): JPEG, PNG, GIF, WebP.
- Clave en S3 `usuario/uuid.ext` (el nombre original nunca forma parte de la clave), cifrado SSE-S3.
- Acceso a la imagen mediante **URL prefirmada** temporal; el bucket no necesita ser público.
- Aislamiento por usuario: pedir la foto de otro devuelve 404.
- Compensación: si falla el guardado en BD tras subir a S3, se borra el objeto.
- Abstracción `PhotoStorage` para poder testear sin AWS.

## Arranque local (con LocalStack, sin cuenta de AWS)
```bash
docker compose up --build
```
Swagger: http://localhost:8084/swagger-ui.html · http://localhost:8083/swagger-ui.html

```bash
# 1. Registro y login
curl -X POST localhost:8084/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"Secret123","email":"alice@example.com"}'
TOKEN=$(curl -s -X POST localhost:8084/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"Secret123"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["accessToken"])')

# 2. Subir una foto
curl -X POST localhost:8083/api/v1/photos -H "Authorization: Bearer $TOKEN" \
  -F file=@foto.jpg -F title="Mis vacaciones" -F description="Playa"

# 3. Listar, obtener URL temporal y borrar
curl -H "Authorization: Bearer $TOKEN" localhost:8083/api/v1/photos
curl -H "Authorization: Bearer $TOKEN" localhost:8083/api/v1/photos/<ID>/url
curl -X DELETE -H "Authorization: Bearer $TOKEN" localhost:8083/api/v1/photos/<ID>
```

## Con AWS real
Define `PHOTOS_BUCKET`, `AWS_REGION` y deja `S3_ENDPOINT` vacío. Se usa la cadena de credenciales por defecto
(rol de IAM del pod/instancia). El rol necesita `s3:PutObject`, `s3:GetObject` y `s3:DeleteObject` sobre el bucket.
Define un `JWT_SECRET` fuerte y común a ambos servicios (p. ej. desde AWS Secrets Manager).

## Tests
```bash
cd auth-service && mvn test
cd photo-service && mvn test
```
Tests unitarios con JUnit 5 + Mockito + AssertJ: lógica de registro/login/bloqueo, emisión y verificación de JWT,
validación de DTOs, reglas de subida de fotos, firma de imágenes y adaptador S3 (cliente AWS mockeado).

## Siguientes pasos
Refresh tokens, roles/administración, persistencia real (MySQL + migraciones), métricas con Micrometer/Prometheus,
tests de integración con Testcontainers/LocalStack, pipeline Jenkins y despliegue en Kubernetes (ArgoCD).
