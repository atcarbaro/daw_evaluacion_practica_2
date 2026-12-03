# Evaluación práctica 2

API REST para registrar, consultar, actualizar y eliminar libros de una biblioteca, y reservar ejemplares descontando el stock. Usa Java 25, Spring Boot, Spring Data JPA, Lombok y SQL Server.

La conexión local usa **autenticación integrada de Windows**. La configuración está en [application.properties](src/main/resources/application.properties).

## Endpoints

URL base `http://localhost:8080`.

| Método | Ruta | Respuestas |
| --- | --- | --- |
| GET | `/api/libros` | `200` con el listado ordenado por ID. |
| GET | `/api/libros/{id}` | `200` con el libro, `404` si no existe. |
| POST | `/api/libros` | `201` con el libro y el encabezado `Location`, `400` por datos inválidos, `409` por ISBN duplicado. |
| PUT | `/api/libros/{id}` | `200` con el libro actualizado, `400` por datos inválidos, `404` si no existe, `409` si el ISBN pertenece a otro libro. |
| DELETE | `/api/libros/{id}` | `204` sin cuerpo, `404` si el libro no existe. |
| POST | `/api/libros/{id}/reservas` | `200` con el stock restante, `400` por cantidad inválida, `404` si el libro no existe, `409` si el stock es cero, `422` si la cantidad supera el stock disponible. |

Al eliminar un libro, la respuesta `204` incluye el encabezado `X-Message: Libro eliminado correctamente`. En Postman puedes verlo en **Headers** de la respuesta.

Los errores devuelven `timestamp`, `status`, `error`, `message` y `path`. Un fallo inesperado devuelve `500` con un mensaje general. Las rutas del contrato están abiertas para probarlas desde Postman.

### Cuerpo de POST y PUT de libros

Usa `Content-Type: application/json`. El título y el autor admiten hasta 100 caracteres. El ISBN debe contener exactamente 13 dígitos y el stock debe ser un entero no negativo.

```json
{
  "titulo": "Clean Code",
  "autor": "Robert C. Martin",
  "isbn": "9780132350884",
  "stock": 10
}
```

### Cuerpo de POST de reservas

Usa el ID devuelto al registrar el libro y envía una cantidad entera mayor que cero.

```json
{ "cantidad": 3 }
```
