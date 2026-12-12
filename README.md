<h1 align="center">BeaGi Backend</h1>

<p align="center">
  API REST para administrar el catálogo, las imágenes, el stock y los pedidos de BeaGi ModaCircular, publicar diseños de tazas y recibir solicitudes de personalización.
</p>

<p align="center">
  <a href="https://beagi-backend.onrender.com/api/productos"><strong>Ver API</strong></a>
  ·
  <a href="https://mateocuetoc-hub.github.io/BeaGi-ModaCircular/"><strong>Ver tienda</strong></a>
  ·
  <a href="https://github.com/mateocuetoc-hub/BeaGi-ModaCircular"><strong>Repositorio frontend</strong></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java_21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Spring_Boot_4.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot 4.1">
  <img src="https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL">
  <img src="https://img.shields.io/badge/Cloudinary-3448C5?style=for-the-badge&logo=cloudinary&logoColor=white" alt="Cloudinary">
  <img src="https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white" alt="Docker">
</p>

## Sobre el proyecto

**BeaGi Backend** es la API de una plataforma full stack creada para una pyme de moda circular de San Felipe, Chile. Centraliza la información que utiliza la tienda pública y permite administrar productos, categorías, fotografías, stock y pedidos desde un panel protegido.

El proyecto comenzó como un CRUD de productos y evolucionó hasta incorporar persistencia real, reglas de negocio transaccionales, autenticación administrativa, almacenamiento de imágenes y despliegue en producción.

La solución completa utiliza:

- **GitHub Pages** para el frontend.
- **Render** para ejecutar la API.
- **Neon PostgreSQL** para persistir la información.
- **Cloudinary** para almacenar las fotografías de los productos.

## Funcionalidades

### Productos y categorías

- CRUD completo de productos y categorías.
- Asociación de cada producto con una categoría.
- Validación de nombre, precio, stock, disponibilidad y categoría.
- Atributos comerciales como talla, estado, novedad y producto destacado.
- Respuestas `404 Not Found` para recursos inexistentes.
- Las categorías incluyen `seccion`, con los valores `ABRIGOS`, `CONFECCIONES` y `SUBLIMACION`. Si se omite el campo al crear o actualizar una categoría, se usa `ABRIGOS`.
- Los listados de categorías y productos devuelven las colecciones completas. La sección de cada producto se obtiene de su categoría.
- Al eliminar un producto se eliminan en cascada sus registros de imágenes en la base de datos.

### Imágenes de productos

- El listado de imágenes se ordena por el campo `orden`, de menor a mayor.
- La asociación por URL recibe un JSON con `url` de hasta 1000 caracteres y `orden` mayor o igual a cero.
- La carga de archivos recibe una o más partes llamadas `archivos`. Usa JPG, PNG o WebP, con hasta 8 MB por archivo y 40 MB por solicitud multipart.
- Antes de subir un lote, la API valida los archivos y comprueba que el total de imágenes del producto quede en cinco o menos. A las nuevas imágenes les asigna el orden a partir del mayor `orden` registrado más uno.
- Al eliminar una imagen se borra su registro de la base de datos. La eliminación del archivo en Cloudinary se gestiona por separado.

### Pedidos y stock

- Creación de pedidos con uno o más productos.
- Registro de datos del cliente y observaciones.
- Cálculo de subtotales y total exclusivamente en el servidor.
- Conservación del precio unitario utilizado al crear el pedido.
- Descuento automático de stock.
- El pedido exige al menos un detalle con `productoId` y una `cantidad` mayor que cero. Un producto inexistente devuelve `404` y el stock insuficiente devuelve `400`. La creación del pedido usa el stock como condición de inventario. `disponible` se administra como un atributo separado del catálogo.
- Rollback transaccional si falla cualquier detalle del pedido.
- Consulta de pedidos y filtro opcional por estado.
- Flujo controlado de estados: `PENDIENTE`, `CONFIRMADO`, `ENTREGADO` y `CANCELADO`.
- Reposición automática del stock al cancelar un pedido pendiente o confirmado.
- Bloqueo de transiciones inválidas mediante `409 Conflict`.

### Tazas

- El administrador publica diseños con nombre, descripción opcional e imagen. La tienda recibe los diseños activos en orden descendente por ID.
- El cliente envía una solicitud con su nombre, teléfono, foto original y los ajustes de escala y posición de la vista previa. La API registra la versión de plantilla `TAZA_11OZ_V1`.
- Cloudinary guarda la foto original de la solicitud con acceso autenticado. El panel administrativo puede consultar las solicitudes y descargar la foto mediante la API.
- Los diseños publicados y las solicitudes personalizadas se guardan como recursos independientes.

### Seguridad

- Autenticación HTTP Basic para las operaciones administrativas.
- API sin sesiones mediante una política `STATELESS`.
- Credenciales obtenidas desde variables de entorno.
- La lectura de productos, imágenes de productos, categorías y diseños de tazas es pública. Se permiten `GET` y `HEAD` en esas rutas.
- Los `POST` de pedidos y de solicitudes de tazas son públicos. Las demás operaciones de la API requieren el rol `ADMIN`. Las consultas y descargas de solicitudes de tazas quedan reservadas al administrador.
- El administrador se configura al arrancar con `BEAGI_ADMIN_USERNAME` y `BEAGI_ADMIN_PASSWORD`. Spring Security lo mantiene en memoria y autentica cada petición mediante HTTP Basic.
- En `/api/**`, CORS permite el origen de GitHub Pages `https://mateocuetoc-hub.github.io` y los orígenes HTTP de `localhost` y `127.0.0.1` con cualquier puerto. Los métodos permitidos son `GET`, `HEAD`, `OPTIONS`, `POST`, `PUT`, `PATCH` y `DELETE`.
- Trazas y excepciones internas ocultas en las respuestas de producción.

> [!IMPORTANT]
> Las credenciales de administración, PostgreSQL y Cloudinary no se almacenan en el repositorio. Deben configurarse mediante variables de entorno.

## Arquitectura

```mermaid
flowchart TD
    F[Frontend en GitHub Pages] --> A[API Spring Boot en Render]
    A --> P[(PostgreSQL en Neon)]
    A --> C[Imágenes en Cloudinary]
    T[Pruebas de integración] --> H[(H2 en memoria)]
```

Las pruebas de integración levantan el contexto de Spring con el perfil `test` y usan H2 en memoria.

La aplicación sigue una arquitectura por capas: los controladores reciben las solicitudes, los servicios ejecutan la lógica de negocio y los repositorios administran la persistencia. La integración con Cloudinary se encapsula en un servicio especializado.

| Capa | Responsabilidad |
| --- | --- |
| Controller | Recibir solicitudes HTTP y construir las respuestas de la API |
| DTO | Definir y validar los datos de entrada |
| Service | Ejecutar reglas de negocio y operaciones transaccionales |
| Repository | Acceder a los datos mediante Spring Data JPA |
| Model | Representar las entidades y sus relaciones |
| Exception | Traducir errores de validación y negocio a respuestas HTTP |
| Config | Configurar seguridad, CORS, Cloudinary y componentes de Spring |

## Modelo de datos

```mermaid
erDiagram
    CATEGORIA ||--o{ PRODUCTO : agrupa
    PRODUCTO ||--o{ PRODUCTO_IMAGEN : contiene
    PEDIDO ||--|{ DETALLE_PEDIDO : incluye
    PRODUCTO ||--o{ DETALLE_PEDIDO : referencia

    CATEGORIA {
        long id PK
        string nombre
        string seccion
    }
    PRODUCTO {
        long id PK
        string nombre
        int precio
        int stock
        boolean disponible
        long categoria_id FK
    }
    PRODUCTO_IMAGEN {
        long id PK
        string url
        int orden
        long producto_id FK
    }
    PEDIDO {
        long id PK
        string estado
        int total
        datetime fecha_creacion
    }
    DETALLE_PEDIDO {
        long id PK
        int cantidad
        int precio_unitario
        int subtotal
    }
```

El módulo de tazas agrega dos tablas independientes al modelo.

| Tabla | Datos que guarda |
| --- | --- |
| `diseno_taza` | Nombre, descripción, URL de imagen, referencia interna de Cloudinary y estado activo |
| `solicitud_taza` | Nombre, teléfono, observaciones, referencia y formato de la foto original, escala, posiciones, versión de plantilla y fecha de creación |

## Tecnologías

| Área | Tecnologías |
| --- | --- |
| Lenguaje y framework | Java 21, Spring Boot 4.1 |
| API | Spring Web MVC, REST y JSON |
| Persistencia | Spring Data JPA, Hibernate y PostgreSQL |
| Validación | Jakarta Validation y DTOs |
| Seguridad | Spring Security y HTTP Basic |
| Imágenes | Cloudinary y carga multipart |
| Pruebas | JUnit, MockMvc, Mockito y H2 |
| Construcción | Maven Wrapper |
| Despliegue | Docker, Render y Neon PostgreSQL |
| Control de versiones | Git y GitHub |

## Estructura principal

```text
beagi-backend/
├── .mvn/                           # Maven Wrapper
├── src/
│   ├── main/
│   │   ├── java/cl/mateocuetoc/beagibackend/
│   │   │   ├── config/             # Seguridad, CORS y Cloudinary
│   │   │   ├── controller/         # Endpoints REST
│   │   │   ├── dto/                # Solicitudes y validaciones
│   │   │   ├── exception/          # Errores de negocio y manejadores
│   │   │   ├── model/              # Entidades JPA
│   │   │   ├── repository/         # Acceso a datos
│   │   │   ├── service/            # Lógica de negocio
│   │   │   └── BeagiBackendApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/                    # Pruebas unitarias y de integración
│       └── resources/
│           └── application-test.properties
├── scripts/
│   └── run-local.sh
├── Dockerfile
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Endpoints

### Categorías

| Método | Endpoint | Acceso | Descripción |
| --- | --- | --- | --- |
| `GET` | `/api/categorias` | Público | Listar categorías |
| `GET` | `/api/categorias/{id}` | Público | Buscar una categoría |
| `POST` | `/api/categorias` | Admin | Crear una categoría |
| `PUT` | `/api/categorias/{id}` | Admin | Actualizar una categoría |
| `DELETE` | `/api/categorias/{id}` | Admin | Eliminar una categoría |

### Productos

| Método | Endpoint | Acceso | Descripción |
| --- | --- | --- | --- |
| `GET` | `/api/productos` | Público | Listar productos |
| `GET` | `/api/productos/{id}` | Público | Buscar un producto |
| `POST` | `/api/productos` | Admin | Crear un producto |
| `PUT` | `/api/productos/{id}` | Admin | Actualizar un producto |
| `DELETE` | `/api/productos/{id}` | Admin | Eliminar un producto |

### Imágenes

| Método | Endpoint | Acceso | Descripción |
| --- | --- | --- | --- |
| `GET` | `/api/productos/{productoId}/imagenes` | Público | Listar imágenes ordenadas |
| `POST` | `/api/productos/{productoId}/imagenes` | Admin | Asociar una URL de imagen |
| `POST` | `/api/productos/{productoId}/imagenes/archivos` | Admin | Subir archivos a Cloudinary |
| `DELETE` | `/api/productos/{productoId}/imagenes/{imagenId}` | Admin | Eliminar una imagen asociada |

### Pedidos

| Método | Endpoint | Acceso | Descripción |
| --- | --- | --- | --- |
| `POST` | `/api/pedidos` | Público | Crear un pedido |
| `GET` | `/api/pedidos` | Admin | Listar o filtrar pedidos |
| `GET` | `/api/pedidos/{id}` | Admin | Buscar un pedido |
| `PATCH` | `/api/pedidos/{id}/estado` | Admin | Actualizar el estado |

El listado administrativo permite filtrar mediante:

```http
GET /api/pedidos?estado=CONFIRMADO
```

### Diseños de tazas

| Método | Endpoint | Acceso | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/disenos-tazas` | Público | `200` con los diseños activos |
| `POST` | `/api/disenos-tazas` | Admin | `201` con el diseño publicado |

El `POST` recibe `multipart/form-data` con `nombre` obligatorio de hasta 120 caracteres, `descripcion` opcional de hasta 500 e `imagen` obligatoria en JPG, PNG o WebP, de hasta 8 MB. La ficha pública incluye `id`, `nombre`, `descripcion`, `imagenUrl` y `activo`.

### Solicitudes de tazas

| Método | Endpoint | Acceso | Respuesta |
| --- | --- | --- | --- |
| `POST` | `/api/solicitudes-tazas` | Público | `201` con `id` y `fechaCreacion` |
| `GET` | `/api/solicitudes-tazas` | Admin | `200` con hasta 100 solicitudes, de más reciente a más antigua |
| `GET` | `/api/solicitudes-tazas/{id}` | Admin | `200` con los datos y ajustes de la solicitud |
| `GET` | `/api/solicitudes-tazas/{id}/imagen` | Admin | `200` con la foto original como archivo adjunto |

El `POST` recibe `multipart/form-data`.

| Campo | Requisito |
| --- | --- |
| `nombreCliente` | Obligatorio, hasta 120 caracteres |
| `telefonoCliente` | Obligatorio, hasta 30 caracteres. Admite un `+` inicial, dígitos, espacios, paréntesis y guiones |
| `observaciones` | Opcional, hasta 1000 caracteres |
| `escala` | Obligatorio, decimal entre 0.5 y 3.0, equivalente al 50–300 % |
| `posicionHorizontal` | Obligatorio, decimal entre −180° y 180° |
| `posicionVertical` | Obligatorio, decimal entre −100 y 100 |
| `imagen` | Obligatoria, JPG, PNG o WebP, hasta 8 MB |

La consulta administrativa incluye los datos del cliente, los ajustes, `versionPlantilla` y `fechaCreacion`. La descarga devuelve un archivo llamado `solicitud-taza-{id}.{formato}`. Las respuestas de consulta y descarga usan `Cache-Control: no-store`.

## Estados de un pedido

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE
    PENDIENTE --> CONFIRMADO
    PENDIENTE --> CANCELADO
    CONFIRMADO --> ENTREGADO
    CONFIRMADO --> CANCELADO
    ENTREGADO --> [*]
    CANCELADO --> [*]
```

- `PENDIENTE` y `CONFIRMADO` se pueden cancelar.
- Una cancelación devuelve al inventario las unidades del pedido.
- `ENTREGADO` y `CANCELADO` son estados finales.
- Repetir un estado o intentar una transición no permitida devuelve `409 Conflict`.

## Ejecutar localmente

Para ejecutar el backend necesitas JDK 21 y una instancia PostgreSQL disponible. El repositorio incluye Maven Wrapper.

### 1. Clonar el repositorio

```bash
git clone https://github.com/mateocuetoc-hub/beagi-backend.git
cd beagi-backend
chmod +x mvnw
```

### 2. Preparar PostgreSQL

Crea una base de datos y un usuario local. La configuración predeterminada espera:

```text
Base de datos: beagi_db
Usuario: beagi_user
Puerto: 5432
```

### 3. Configurar variables de entorno

```bash
export BEAGI_DB_URL='jdbc:postgresql://localhost:5432/beagi_db'
export BEAGI_DB_USERNAME='beagi_user'
export BEAGI_DB_PASSWORD='TU_CONTRASENA_LOCAL'

export BEAGI_ADMIN_USERNAME='TU_USUARIO_ADMIN'
export BEAGI_ADMIN_PASSWORD='TU_CONTRASENA_ADMIN'

export CLOUDINARY_CLOUD_NAME='TU_CLOUD_NAME'
export CLOUDINARY_API_KEY='TU_API_KEY'
export CLOUDINARY_API_SECRET='TU_API_SECRET'
```

Cloudinary es necesario para probar la carga real de archivos. El resto de los endpoints puede desarrollarse con las variables correspondientes a PostgreSQL y administración.

El backend usa por defecto PostgreSQL en `localhost:5432/beagi_db` y el puerto HTTP 8080. `BEAGI_DB_URL` permite cambiar la conexión y `PORT` permite cambiar el puerto HTTP. Hibernate actualiza el esquema al iniciar con `spring.jpa.hibernate.ddl-auto=update`.

Como alternativa a exportar las variables manualmente, guárdalas en `.env.local` en la raíz del repositorio. El script `scripts/run-local.sh` carga ese archivo y arranca la aplicación. Git ignora `.env.local`.

Configura `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` y `CLOUDINARY_API_SECRET` para probar las subidas y descargas reales.

### 4. Iniciar la aplicación

```bash
./mvnw spring-boot:run
```

La API quedará disponible en:

```text
http://localhost:8080/api
```

## Pruebas automatizadas

Las pruebas utilizan el perfil `test` y una base H2 en memoria. No se conectan a PostgreSQL ni modifican los datos de producción.

```bash
./mvnw test
```

La suite contiene 66 métodos de prueba en 9 clases. Al expandir los 4 métodos parametrizados se obtienen 83 casos definidos.

- Arranque del contexto de Spring y validaciones de categorías, productos e imágenes.
- Autenticación administrativa, límites y formatos de archivos multipart.
- Creación y consulta de pedidos, cálculo de totales, descuento y reposición de stock, reversión de cambios ante errores y transiciones de estado.
- Publicación de diseños de tazas y listado público de diseños activos.
- Validación de solicitudes de tazas, consulta administrativa, descarga de la foto original y limpieza de la imagen si falla el guardado.

Las pruebas de integración usan MockMvc y H2 en memoria. La suite simula las operaciones de Cloudinary y de descarga externa.

## Ejemplos de uso

### Consultar el catálogo público

```bash
curl -i http://localhost:8080/api/productos
```

### Crear un producto como administrador

Antes debe existir la categoría indicada por `categoriaId`.

```bash
curl -i -u "$BEAGI_ADMIN_USERNAME:$BEAGI_ADMIN_PASSWORD" \
  -X POST http://localhost:8080/api/productos \
  -H "Content-Type: application/json" \
  -d '{
    "nombre": "Abrigo negro",
    "descripcion": "Abrigo largo de mujer",
    "precio": 15990,
    "stock": 5,
    "disponible": true,
    "nuevo": true,
    "destacado": false,
    "categoriaId": 1,
    "talla": "M",
    "estado": "Excelente estado"
  }'
```

### Subir imágenes a un producto

```bash
curl -i -u "$BEAGI_ADMIN_USERNAME:$BEAGI_ADMIN_PASSWORD" \
  -X POST http://localhost:8080/api/productos/1/imagenes/archivos \
  -F "archivos=@frente.jpg" \
  -F "archivos=@detalle.webp"
```

### Crear un pedido público

```bash
curl -i -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{
    "nombreCliente": "Cliente prueba",
    "telefonoCliente": "+56911112222",
    "direccionEntrega": "San Felipe",
    "observaciones": "Contactar antes de entregar",
    "detalles": [
      {
        "productoId": 1,
        "cantidad": 1
      }
    ]
  }'
```

### Actualizar el estado de un pedido

```bash
curl -i -u "$BEAGI_ADMIN_USERNAME:$BEAGI_ADMIN_PASSWORD" \
  -X PATCH http://localhost:8080/api/pedidos/1/estado \
  -H "Content-Type: application/json" \
  -d '{
    "estado": "CONFIRMADO"
  }'
```

## Códigos HTTP principales

| Código | Uso |
| --- | --- |
| `200 OK` | Consulta o actualización correcta |
| `201 Created` | Recurso creado correctamente |
| `204 No Content` | Recurso eliminado correctamente |
| `400 Bad Request` | Validación fallida, stock insuficiente o categoría inexistente al crear o editar un producto |
| `401 Unauthorized` | Operación administrativa sin credenciales válidas |
| `404 Not Found` | Recurso inexistente |
| `409 Conflict` | Transición de estado no permitida |
| `502 Bad Gateway` | Fallo al subir la imagen de un diseño o de una solicitud de taza, o al recuperar la foto original |
| `503 Service Unavailable` | La API no pudo guardar una solicitud de taza después de subir la foto |

Cuando el manejador común recibe errores de validación de campos, devuelve un objeto JSON que asocia cada campo con su mensaje.

## Despliegue

- **Tienda.** El frontend se publica en GitHub Pages. [Tienda BeaGi](https://mateocuetoc-hub.github.io/BeaGi-ModaCircular/)
- **API.** Render ejecuta el backend con el Dockerfile del repositorio. Maven empaqueta el JAR con Java 21 y el contenedor final lo ejecuta con una JRE 21 y el perfil `production`. La aplicación escucha en el puerto de `PORT`, con 8080 como valor predeterminado. [Consulta pública de productos](https://beagi-backend.onrender.com/api/productos)
- **Base de datos.** El despliegue está documentado con PostgreSQL en Neon. La conexión se configura con `BEAGI_DB_URL`, `BEAGI_DB_USERNAME` y `BEAGI_DB_PASSWORD`.
- **Imágenes.** Cloudinary almacena los archivos que se suben para productos, diseños de tazas y solicitudes personalizadas.

Para comprobar el despliegue, abre la [consulta pública de productos](https://beagi-backend.onrender.com/api/productos). La respuesta esperada es una lista JSON. Si la pantalla de arranque persiste, revisa los registros del servicio en Render para ver si la API inició y se conectó a PostgreSQL.

## Estado actual

- [x] Persistencia con PostgreSQL.
- [x] CRUD de categorías y productos.
- [x] DTOs y validación de solicitudes.
- [x] Pedidos con cálculo de totales y control transaccional de stock.
- [x] Reglas de transición y reposición de stock por cancelación.
- [x] Gestión de imágenes ordenadas por producto.
- [x] Carga de imágenes mediante Cloudinary.
- [x] Seguridad administrativa con HTTP Basic.
- [x] Integración CORS con el frontend.
- [x] Catálogo público de diseños de tazas con publicación administrativa.
- [x] Solicitudes de personalización con consulta administrativa y descarga de la foto original.
- [x] Suite de pruebas automatizadas con H2 en memoria.
- [x] Contenedor Docker y despliegue en Render.
- [ ] Documentación interactiva con OpenAPI/Swagger.
- [ ] Migraciones versionadas con Flyway.
- [ ] Paginación y búsqueda desde la API.
- [ ] Protección adicional frente a pedidos concurrentes.
- [ ] Integración continua con GitHub Actions.

## Repositorios relacionados

- **Backend:** [mateocuetoc-hub/beagi-backend](https://github.com/mateocuetoc-hub/beagi-backend)
- **Frontend:** [mateocuetoc-hub/BeaGi-ModaCircular](https://github.com/mateocuetoc-hub/BeaGi-ModaCircular)

## Autor

Desarrollado por [Mateo Cueto](https://github.com/mateocuetoc-hub), estudiante de Ingeniería en Informática de la Pontificia Universidad Católica de Valparaíso, como solución para una pyme y proyecto de portafolio.
