# Contexto Técnico: Desarrollo Web en Entorno Servidor con Spring Boot

Este documento sirve como referencia teórica y especificación de requisitos para el desarrollo de la aplicación web SSR y API REST con Spring Boot (2º DAW · IES Celia Viñas · Curso 2026/2027).

---

## Parte 1: Fundamentos de Spring Boot (Comparativa con Laravel)

Spring Boot es una capa sobre el framework Spring que elimina la configuración manual mediante autoconfiguración, *starters* y un servidor web embebido (Tomcat).

### 1.1. Tabla comparativa: Laravel vs Spring Boot

| Concepto | Laravel (PHP) | Spring Boot (Java) |
| :--- | :--- | :--- |
| **ORM / Modelo** | Eloquent `Model` | `@Entity` + JPA/Hibernate |
| **Acceso a BD** | `Product::all()`, `find()` | `JpaRepository` (interfaz generada) |
| **Lógica de negocio** | Directamente en Controlador | Clase `@Service` |
| **Controlador** | `ProductController.php` | `ProductController.java` |
| **Vistas (SSR)** | Blade (`.blade.php`) | Thymeleaf (`.html`) |
| **Rutas** | `routes/web.php` | Anotaciones en el controlador (`@GetMapping`, etc.) |
| **Configuración** | `.env` + `config/` | `application.properties` |
| **Migraciones** | `php artisan migrate` | Hibernate `ddl-auto` (genera/actualiza tablas) |
| **Inyección de Dependencias** | Service Container (implícito) | IoC Container (`@Autowired` o constructor) |

### 1.2. Conceptos Clave
* **Autoconfiguración:** Analiza las dependencias del proyecto y configura automáticamente los componentes necesarios (servidor HTTP, conexiones a BD, etc.).
* **Starter dependencies:** Agrupaciones de librerías listas para usar (ej. `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`).
* **Servidor web embebido:** Incluye Tomcat por defecto; se ejecuta como una aplicación Java estándar mediante el método `main()` anotado con `@SpringBootApplication`.
* **Inversión de Control (IoC) e Inyección de Dependencias (DI):** Spring instancia y conecta los componentes (`@Controller`, `@Service`, `@Repository`). La forma recomendada de inyectar dependencias es mediante **constructor**.

### 1.3. Configuración (`application.properties`)
```properties
# Conexión a MySQL
spring.datasource.url=jdbc:mysql://localhost:3306/mi_base_de_datos
spring.datasource.username=root
spring.datasource.password=mi_password

# Generación/actualización automática de tablas (desarrollo: update, create, create-drop | producción: none, validate)
spring.jpa.hibernate.ddl-auto=update

# Mostrar consultas SQL en consola (útil para detectar problemas N+1)
spring.jpa.show-sql=true
```
*Nota: En Spring Boot 3.x no es necesario especificar `spring.jpa.database-platform`, Hibernate detecta el dialecto automáticamente.*

### 1.4. Arquitectura por Capas y Código Base

#### Entity (Mapeo Objeto-Relacional)
```java
import jakarta.persistence.*;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column
    private String description;

    @Column(nullable = false)
    private Double price;

    public Product() {} // Constructor vacío obligatorio para JPA
    // Getters y setters (o usar @Data de Lombok)
}
```

#### Repository (Acceso a Datos)
```java
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    // Métodos heredados: findAll(), findById(), existsById(), count(), save(), deleteById(), delete()...
    // Métodos derivados por nombre:
    List<Product> findByNameContaining(String keyword);
}
```

#### Service (Lógica de Negocio)
```java
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<Product> findAll() { return repository.findAll(); }
    public Product findById(Long id) {
        return repository.findById(id)
               .orElseThrow(() -> new RuntimeException("Producto no encontrado"));
    }
    public Product save(Product product) { return repository.save(product); }
    public void delete(Long id) { repository.deleteById(id); }
}
```

#### Controladores: `@Controller` (SSR) vs `@RestController` (API REST)
* **`@Controller` (SSR):** Recibe un objeto `Model` para pasar atributos a la vista y devuelve un `String` con el nombre de la plantilla Thymeleaf (o `"redirect:/ruta"`). Usa `@ModelAttribute` para recibir formularios HTML.
* **`@RestController` (API REST):** Devuelve objetos Java o `ResponseEntity<T>` que se serializan automáticamente a JSON. Usa `@RequestBody` para recibir JSON.

### 1.5. Vistas con Thymeleaf (Comparativa con Blade)

| Thymeleaf | Blade (Laravel) | Propósito |
| :--- | :--- | :--- |
| `th:text="${var}"` | `{{ $var }}` | Imprimir variable (escapando HTML) |
| `th:each="item : ${list}"` | `@foreach($list as $item)` | Iterar sobre colecciones |
| `th:if="${condicion}"` | `@if($condicion)` | Condicional |
| `th:href="@{/ruta/{id}(id=${obj.id})}"` | `route('nombre', $obj->id)` | Generar enlaces dinámicos |
| `th:action="@{/ruta}"` | `action="{{ route(...) }}"` | Acción de formulario (inyecta token CSRF automáticamente) |
| `th:object="${objeto}"` | — | Vincular objeto a formulario |
| `th:field="*{campo}"` | `name="campo" value="{{ old(...) }}"` | Enlazar input con propiedad del objeto |
| `th:replace="~{frag :: nombre}"` | `@include('partial')` | Reutilizar fragmentos HTML |

### 1.6. Relaciones entre Entidades y Rendimiento (EAGER, LAZY y N+1)

* **Relación 1:1 (`@OneToOne`):** El lado propietario lleva `@JoinColumn(name = "clave_ajena_id")`. El lado inverso lleva `@OneToOne(mappedBy = "atributoPropietario")`.
* **Relación 1:N (`@ManyToOne` / `@OneToMany`):** La clave ajena siempre va en el lado N (`@ManyToOne` + `@JoinColumn`). El lado 1 lleva `@OneToMany(mappedBy = "atributo")`.
* **Relación N:N (`@ManyToMany`):** El lado propietario define la tabla intermedia con `@JoinTable(name = "tabla_pivote", joinColumns = @JoinColumn(...), inverseJoinColumns = @JoinColumn(...))`. El lado inverso usa `mappedBy`.

#### Estrategias de Carga (FetchType)
* Por defecto en JPA: `@OneToOne` y `@ManyToOne` son **EAGER** (carga inmediata); `@OneToMany` y `@ManyToMany` son **LAZY** (carga perezosa al acceder a la colección).
* **Problema N+1:** Ocurre cuando se ejecuta 1 consulta para traer $N$ registros principales y luego $N$ consultas adicionales para cargar sus relaciones.
* **Soluciones recomendadas:**
  1. Configurar relaciones como `fetch = FetchType.LAZY` y desactivar `spring.jpa.open-in-view=false` en `application.properties` si se desea evitar conexiones abiertas innecesarias.
  2. Usar **`@EntityGraph(attributePaths = {"relacion1", "relacion2"})`** sobre los métodos del `Repository` para forzar un `LEFT JOIN` en una consulta concreta sin escribir JPQL.
  3. Usar **`@Query("SELECT c FROM Curso c JOIN FETCH c.listaAlum")`** en el `Repository`.

### 1.7. Seguridad con Spring Security
* **SSR (Sesiones y Formularios):**
  * Clase `@Configuration` con un `@Bean` de `SecurityFilterChain` para definir rutas públicas (`permitAll()`), rutas protegidas (`authenticated()`, `hasRole(...)`), `formLogin` (los inputs HTML deben llamarse `username` y `password`) y `logout` (siempre mediante formulario `POST` por protección CSRF).
  * `PasswordEncoder` usando `BCryptPasswordEncoder`.
  * Implementación de `UserDetailsService` (`loadUserByUsername`) para cargar usuarios desde base de datos.
  * Dialecto Thymeleaf (`thymeleaf-extras-springsecurity6`) con namespace `xmlns:sec="http://www.thymeleaf.org/extras/spring-security"` para usar `sec:authorize="isAuthenticated()"`, `sec:authorize="hasRole('ADMIN')"`, etc.
* **API REST (JWT - Stateless):**
  * Deshabilitar CSRF (`.csrf(csrf -> csrf.disable())`) y configurar sesión sin estado (`SessionCreationPolicy.STATELESS`).
  * Filtro personalizado (`OncePerRequestFilter`) registrado antes de `UsernamePasswordAuthenticationFilter` que extrae la cabecera `Authorization: Bearer <token>`, la valida con `jjwt` y establece la autenticación en `SecurityContextHolder`.

---

## Parte 2: Especificación de la Práctica Final (Tienda Online)

### 2.1. Visión General y Reglas de Trabajo con IA
Construir una aplicación web de gestión de una **Tienda Online** con dos interfaces sobre los mismos servicios:
1. **Web SSR (`/products`, `/pedidos`, ...):** Vistas HTML generadas con Thymeleaf, con autenticación y autorización obligatorias.
2. **API REST (`/api/...`):** Respuestas en JSON, estrictamente de **solo lectura (únicamente GET)** y pública (sin autenticación).

**Directrices para el asistente/agente:**
* Construir pieza a pieza: Entidad $\rightarrow$ Repositorio $\rightarrow$ Servicio $\rightarrow$ Controlador $\rightarrow$ Vista.
* Explicar claramente las anotaciones, reglas de `SecurityConfig`, funcionamiento de `BCrypt` y el token `CSRF` para que el desarrollador pueda defender oralmente el proyecto.
* **Prohibido:** Ningún controlador puede inyectar o llamar directamente a un `Repository`; siempre deben pasar por la capa `Service`.

### 2.2. Estructura de Paquetes (`com.tuapellido.tienda`)
```text
com.tuapellido.tienda
├── config          # SecurityConfig, DataInitializer
├── model           # Las 8 entidades y el enum OrderStatus
├── repository      # Interfaces JpaRepository
├── service         # Lógica de negocio (CategoryService, OrderService, etc.)
├── dto             # Java records para las respuestas JSON del API (evitar bucles infinitos y datos sensibles)
├── exception       # Excepciones personalizadas y @RestControllerAdvice
└── controller
    ├── web         # Controladores SSR (@Controller)
    └── api         # Controladores REST (@RestController)
```

### 2.3. Dependencias Requeridas (`pom.xml`)
* Spring Web
* Spring Data JPA
* MySQL Driver
* Thymeleaf
* Spring Security
* Validation (`spring-boot-starter-validation`)
* Lombok (opcional)
* `org.thymeleaf.extras:thymeleaf-extras-springsecurity6` (añadir manualmente al `pom.xml`)

### 2.4. Modelo de Datos (8 Entidades + 2 Tablas Pivote)
Todas las entidades tienen `id` (`Long`, autoincrementable) y validaciones (`@NotBlank`, `@NotNull`, `@Min`, `@Positive`, `@Email`, `unique = true`, etc.).

1. **`Category`**: `id`, `name` (único), `description`. Relación `1:N` con `Product`.
2. **`Brand`**: `id`, `name` (único), `country`. Relación `1:N` con `Product`.
3. **`Tag`**: `id`, `name` (único). Relación `N:N` con `Product`.
4. **`Product`**: `id`, `name`, `description` (nullable), `price` (`BigDecimal`), `stock` (`Integer`). Relaciones: `N:1` con `Category`, `N:1` con `Brand`, `N:N` con `Tag` (`@JoinTable`), `1:N` con `OrderItem`.
5. **`Role`**: `id`, `name` (`ADMIN`, `GESTOR`, `CLIENTE`). Relación `N:N` con `AppUser`.
6. **`AppUser`**: `id`, `username` (único), `email` (único), `password` (hash BCrypt), `enabled` (`boolean`). Relaciones: `N:N` con `Role` (`@JoinTable`), `1:N` con `Order`.
7. **`Order`** *(usar `@Table(name = "orders")` para evitar conflicto con palabra reservada SQL `ORDER`)*: `id`, `createdAt` (`LocalDateTime`), `status` (`@Enumerated(EnumType.STRING)` con valores `PENDING`, `CONFIRMED`, `SHIPPED`, `CANCELLED`). Relaciones: `N:1` con `AppUser`, `1:N` con `OrderItem` (`cascade = CascadeType.ALL, orphanRemoval = true`).
8. **`OrderItem`**: `id`, `quantity` (`Integer`), `unitPrice` (`BigDecimal`, guarda el precio en el momento de la compra). Relaciones: `N:1` con `Order`, `N:1` con `Product`.

### 2.5. Requisitos de Repositorios, Servicios y Datos Iniciales

* **Consultas personalizadas en Repositorios (mínimo):**
  * `ProductRepository`: buscar por categoría, buscar por marca, buscar por nombre que contenga un texto ignorando mayúsculas (`ContainingIgnoreCase`).
  * `AppUserRepository`: buscar por `username`, comprobar si existe `username` (`existsByUsername`) o `email` (`existsByEmail`).
  * `RoleRepository`: buscar por nombre (`findByName`).
  * `OrderRepository`: pedidos de un usuario ordenados por fecha descendente (`findByUserOrderByCreatedAtDesc`).
* **Servicios:**
  * `CategoryService`, `BrandService`, `TagService`, `ProductService`: métodos `findAll()`, `findById()`, `save()`, `delete()`.
  * **Regla de borrado:** No se puede borrar una categoría, marca o etiqueta si tiene productos asociados. Lanzar excepción propia y mostrar mensaje amigable al usuario (nunca error 500).
  * `UserService`: registro de usuario (rol por defecto `CLIENTE`, contraseña cifrada con `BCrypt`), listar usuarios, cambiar roles, activar/desactivar cuenta.
  * `OrderService` (anotado con `@Transactional`):
    * Al crear pedido: verificar stock suficiente de cada producto (si no hay, lanzar excepción propia); descontar stock; guardar `unitPrice` actual del producto en cada `OrderItem`.
    * Calcular el total del pedido dinámicamente (no persistirlo como columna).
    * Al cancelar un pedido en estado `PENDING`: cambiar estado a `CANCELLED` y devolver el stock a los productos.
* **Control de N+1:** Verificar SQL en consola en rutas críticas (`GET /products`, `GET /pedidos/nuevo`, `GET /pedidos`, `/api/products`, etc.) y resolver con `@EntityGraph` o `JOIN FETCH`.
* **`DataInitializer`:** Si la BD está vacía, insertar:
  * 3 roles (`ADMIN`, `GESTOR`, `CLIENTE`) y 3 usuarios (`admin`, `gestor`, `cliente` con contraseñas cifradas con BCrypt).
  * Al menos 4 categorías, 4 marcas, 6 etiquetas y 12 productos con etiquetas asignadas.
  * Al menos 2 pedidos de ejemplo para el usuario `cliente`.

### 2.6. Endpoints de Controladores SSR (`controller/web`)

* **Catálogos (`CategoryController` `/categories`, `BrandController` `/brands`, `TagController` `/tags`, `ProductController` `/products`):**
  * `GET /{recurso}`: Listado (`ProductController` debe aceptar parámetros opcionales `?categoryId=` y `?q=`).
  * `GET /{recurso}/nuevo`: Formulario de creación.
  * `POST /{recurso}/guardar`: Crear o actualizar (con validación `@Valid` y `BindingResult`).
  * `GET /{recurso}/editar/{id}`: Formulario de edición.
  * `POST /{recurso}/eliminar/{id}`: Eliminar (siempre mediante `POST` con `th:action` para CSRF, nunca `GET`).
* **Pedidos (`OrderController` `/pedidos`):**
  * `GET /pedidos/nuevo`: Catálogo con campo de cantidad por producto.
  * `POST /pedidos/guardar`: Crear pedido para el usuario autenticado.
  * `GET /pedidos/mis`: Listar pedidos del usuario autenticado.
  * `GET /pedidos/{id}`: Detalle del pedido (líneas y total).
  * `GET /pedidos`: Listado de todos los pedidos (solo `GESTOR` y `ADMIN`).
  * `POST /pedidos/{id}/estado`: Cambiar el estado de un pedido.
  * `POST /pedidos/{id}/cancelar`: Cancelar pedido propio si está en estado `PENDING` (o por `GESTOR`/`ADMIN`).
* **Autenticación (`AuthController`):**
  * `GET /login`: Formulario de login.
  * `GET /registro` y `POST /registro`: Registro de nuevos usuarios (rol `CLIENTE`, validación de unicidad de usuario/email y contraseña $\ge 6$ caracteres).
  * `GET /acceso-denegado`: Vista de error 403.
* **Administración de Usuarios (`UserAdminController` `/admin/usuarios`):**
  * `GET /admin/usuarios`: Lista de usuarios y sus roles.
  * `GET /admin/usuarios/editar/{id}`: Formulario para editar roles.
  * `POST /admin/usuarios/guardar`: Guardar roles.
  * `POST /admin/usuarios/{id}/activar`: Activar/desactivar usuario (un `ADMIN` no puede desactivarse a sí mismo).

### 2.7. Vistas Thymeleaf (`src/main/resources/templates/`)
* `fragments/layout.html`: Fragmentos reutilizables (header, navbar con visibilidad según rol mediante `sec:authorize`, mensajes flash de éxito/error, footer).
* `index.html`, `login.html`, `registro.html`, `error/403.html` (y opcionalmente `error/404.html`).
* `categories/list.html` y `categories/form.html` (misma estructura para `brands` y `tags`).
* `products/list.html` (con filtro de categoría y buscador) y `products/form.html` (`<select>` para categoría y marca, checkboxes o `<select multiple>` para etiquetas).
* `orders/new.html`, `orders/mine.html`, `orders/detail.html`, `orders/list.html`.
* `admin/users/list.html` y `admin/users/form.html`.
* **Requisitos de vistas:** Mostrar errores de validación junto a los campos con `th:errors`, conservar datos introducidos en caso de error y mostrar feedback visual (alertas) tras operaciones de guardado o borrado.

### 2.8. Matriz de Permisos (Autenticación y Autorización)

| Recurso | Anónimo | CLIENTE | GESTOR | ADMIN |
| :--- | :---: | :---: | :---: | :---: |
| Inicio (`/`), `/login`, `/registro` | Permitido | Permitido | Permitido | Permitido |
| `GET /products`, `/categories`, `/brands`, `/tags` (listados) | Permitido | Permitido | Permitido | Permitido |
| `GET /api/**` | Permitido | Permitido | Permitido | Permitido |
| Crear y editar productos, categorías, marcas y etiquetas (`nuevo`, `editar`, `guardar`) | Prohibido | Prohibido | Permitido | Permitido |
| Eliminar productos, categorías, marcas y etiquetas (`eliminar`) | Prohibido | Prohibido | Prohibido | Permitido |
| Hacer pedidos (`/pedidos/nuevo`, `/pedidos/guardar`) y ver `/pedidos/mis` | Prohibido | Permitido | Prohibido | Prohibido |
| Ver detalle de un pedido (`/pedidos/{id}`) | Prohibido | Solo los suyos | Permitido | Permitido |
| Cancelar un pedido (`/pedidos/{id}/cancelar`) | Prohibido | Solo suyos (`PENDING`) | Permitido | Permitido |
| Listado de todos los pedidos (`/pedidos`) y cambio de estado | Prohibido | Prohibido | Permitido | Permitido |
| Administración de usuarios (`/admin/**`) | Prohibido | Prohibido | Prohibido | Permitido |

*Nota de seguridad:* Ocultar botones en Thymeleaf (`sec:authorize`) **no basta**; todas las rutas deben protegerse en `SecurityConfig` (y/o `@PreAuthorize`) y comprobar la propiedad del pedido en el controlador/servicio para los clientes.

### 2.9. API REST de Solo Lectura (`controller/api`)
Pública (sin autenticación) y exclusivamente `GET`. **No usar `@RepositoryRestResource`**. Usar DTOs (`records`) para evitar exponer datos sensibles o provocar recursión infinita en JSON.

* `GET /api/products`: Lista de productos (admite parámetros opcionales `?categoryId=`, `?brandId=` y `?q=`).
* `GET /api/products/{id}`: Detalle de un producto.
* `GET /api/categories`: Lista de categorías.
* `GET /api/categories/{id}`: Detalle de una categoría.
* `GET /api/categories/{id}/products`: Productos de una categoría.
* `GET /api/brands`: Lista de marcas.
* `GET /api/tags`: Lista de etiquetas.

**Reglas del API:**
1. **No exponer** usuarios, contraseñas ni pedidos.
2. Cualquier petición `POST`, `PUT`, `PATCH` o `DELETE` bajo `/api/**` debe devolver automáticamente `405 Method Not Allowed`.
3. Si un recurso no existe, devolver `404 Not Found` con cuerpo JSON (ej. `{"status": 404, "error": "Producto 99 no encontrado"}`) gestionado mediante `@RestControllerAdvice`.
4. Reutilizar los mismos servicios de la capa `service` que usa la web SSR.

### 2.10. Entregables y Criterios de Evaluación
1. `codigo.zip`: Proyecto completo sin la carpeta `/target`, listo para compilar y ejecutar siguiendo el `README.md`.
2. `video.mp4` (o `.mkv`): Vídeo con voz propia demostrando CRUD, login con los 3 roles, pedido completo y pruebas del API en Postman (incluyendo el error 405).
3. `repo.txt`: Enlace al repositorio público (GitHub/GitLab) con historial de commits atómicos y descriptivos.
4. `conversacion.pdf` (o `.md`, `.txt`): Registro íntegro de la conversación con la IA.
5. `coleccion.json`: Colección exportada de Postman con las pruebas de los endpoints del API.