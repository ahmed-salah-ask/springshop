# Shop Order Spring Application
**Author:** Ahmed Salah  
## Executive Summary
Spring Boot 3 / Java 17 backend with Docker Compose orchestration (Postgres + Redis), H2 profile for fast local runs, JWT security, Chain of Responsibility discount system, comprehensive testing.

---

## 1. Architecture & Package Structure ✅

**Structure:**
```
com.company.shop
├── api/
│   ├── controller/ (AuthController, ProductController, OrderController)
│   ├── dto/ (auth, product, order, common/PageResponse)
│   └── mapper/ (ProductMapper, OrderMapper)
├── application/
│   └── service/ (AuthService, ProductService, OrderService, PlaceOrderResult)
├── domain/
│   ├── model/ (Role, User, Product, Order, OrderItem)
│   ├── discount/ (DiscountStrategy, strategies, resolver, allocation)
│   └── exception/ (NotFoundException, InsufficientStockException, ForbiddenException)
└── infrastructure/
    ├── persistence/ (repositories, specifications)
    ├── security/ (JWT filter, config)
    ├── config/ (Flyway, actuator, logging)
    └── web/ (exception handlers, correlation ID filter)
```

**Revision Notes:**
- ✅ Structure is clean and follows DDD principles
- ✅ Add `infrastructure/web/` for global exception handlers and correlation ID filter
- ✅ Consider `infrastructure/cache/` if Redis caching is implemented

---

## 2. Database & Flyway Migrations 



**Migration Files:**
- `V1__init_schema.sql` - Tables (users, products, orders, order_items)
- `V2__seed_users.sql` - Admin, Premium, Regular users with BCrypt hashes
- `V3__seed_products.sql` (optional) - Sample products for testing


---

## 3. Docker Compose Configuration ✅ **MINOR REVISIONS**

### **REVISED docker-compose.yml:**

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:16-alpine
    container_name: shop-postgres
    environment:
      POSTGRES_DB: shopdb
      POSTGRES_USER: shop
      POSTGRES_PASSWORD: shop
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U shop"]
      interval: 5s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: shop-redis
    ports:
      - "6379:6379"
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 5s
      timeout: 3s
      retries: 5

  shop-api:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: shop-api
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/shopdb
      SPRING_DATASOURCE_USERNAME: shop
      SPRING_DATASOURCE_PASSWORD: shop
      APP_JWT_SECRET: ${APP_JWT_SECRET:-change-me-in-production-use-32-plus-chars-secret}
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PORT: 6379
    ports:
      - "8080:8080"
    depends_on:
      postgres:
        condition: service_healthy
      redis:
        condition: service_healthy
    restart: unless-stopped

volumes:
  postgres_data:
```

- ✅ Added healthchecks for all services
- ✅ Added container names for easier debugging
- ✅ Redis healthcheck
- ✅ JWT secret with default (override via .env file)
- ✅ `restart: unless-stopped` for production-like behavior

---

## 4. Spring Profiles Configuration ✅

### **application.yml (Base):**
```yaml
spring:
  application:
    name: shop-api
  jpa:
    open-in-view: false
    show-sql: false
    properties:
      hibernate:
        format_sql: true
        use_sql_comments: true
  flyway:
    enabled: true
    baseline-on-migrate: true
  jackson:
    serialization:
      write-dates-as-timestamps: false

server:
  port: 8080
  error:
    include-message: always
    include-binding-errors: always

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: when-authorized

logging:
  level:
    root: INFO
    com.company.shop: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level [%X{correlationId}] %logger{36} - %msg%n"

app:
  jwt:
    secret: ${APP_JWT_SECRET:CHANGE_ME_IN_PRODUCTION}
    expiration-ms: 86400000 # 24 hours
```


### **application-docker.yml:**
```yaml
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://postgres:5432/shopdb}
    username: ${SPRING_DATASOURCE_USERNAME:shop}
    password: ${SPRING_DATASOURCE_PASSWORD:shop}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: validate
    database-platform: org.hibernate.dialect.PostgreSQLDialect
  flyway:
    enabled: true
  data:
    redis:
      host: ${SPRING_DATA_REDIS_HOST:redis}
      port: ${SPRING_DATA_REDIS_PORT:6379}
  cache:
    type: redis
    redis:
      time-to-live: 3600000 # 1 hour
```

**Revisions:**
- ✅ Added correlation ID logging pattern
- ✅ JWT expiration configurable
- ✅ Cache type differs per profile (simple for H2, redis for docker)
- ✅ H2 console path specified
- ✅ Database platform explicitly set

---

## 5. Security Implementation Details 

### **JWT Security Stack:**
- Spring Security with JWT filter
- Role-based access control (ADMIN, PREMIUM, USER)
- Ownership checks for orders

### **Roles & Permissions:**
```
ADMIN:
  - Full CRUD on products
  - View all orders
  - Soft delete products

PREMIUM:
  - View products
  - Place orders (with premium discounts)
  - View own orders

USER:
  - View products
  - Place orders
  - View own orders
```

### **Security Filter Chain:**
```
1. CorrelationIdFilter (adds correlation ID to MDC)
2. JwtAuthenticationFilter (extracts token, validates, sets SecurityContext)
3. Spring Security filters
4. Controller
```


## 6. Discount Chain of Responsibility

### **Current Strategy Order:**
1. Premium10PlusLarge5Strategy (premium + order > 500 → 15%)
2. Premium10Strategy (premium + order ≤ 500 → 10%)
3. LargeOrder5Strategy (non-premium + order > 500 → 5%)
4. NoDiscountStrategy (fallback)

### **Discount Context:**
```java
public class DiscountContext {
    private User user;
    private List<OrderItem> items;
    private BigDecimal subtotal;
    // Getters
}
```

### **Discount Allocation:**
- Allocate total discount to line items proportionally
- Last item gets rounding correction to ensure total matches

---

## 7. Order Service Transactional Safety ✅

### **Implementation:**
```java
@Transactional
public PlaceOrderResult placeOrder(Long userId, CreateOrderRequest request) {
    // 1. Load products with PESSIMISTIC_WRITE lock
    // 2. Validate stock
    // 3. Compute totals and discount
    // 4. Persist order and items
    // 5. Decrement inventory
    // 6. Return result with pricing breakdown
}
```

**Locking Strategy:**
- Use `@Lock(LockModeType.PESSIMISTIC_WRITE)` on product queries
- Prevents concurrent overselling

---

## 8. Testing 

### **Unit Tests:**
- ✅ Discount strategies (boundary conditions, applied labels)
- ✅ Discount allocation (rounding correctness)
- ✅ OrderService logic with mocks
- ✅ JWT token generation/validation
- ✅ Mapper tests

### **Integration Tests:**
- Use H2 profile for fast tests
- `@SpringBootTest` with `@ActiveProfiles("h2")`
- Test full flow: login → create product → place order → verify discount


**Recommendation:** Start with Option A, mention Option B in comments/README

### **Test Coverage Goals:**
- Discount strategies: 100%
- OrderService: >80%
- Controllers: >70%
- Overall: >75%

---

## 9. API Endpoints Specification ✅

### **AuthController:**
```
POST /api/auth/login
  Request: { username, password }
  Response: { token, user: { id, username, role } }

GET /api/auth/me
  Headers: Authorization: Bearer <token>
  Response: { id, username, role }
```

### **ProductController:**
```
GET /api/products
  Query params: page, size, sort, name, minPrice, maxPrice, category
  Response: PageResponse<ProductResponse>

GET /api/products/{id}
  Response: ProductResponse

POST /api/products (ADMIN only)
  Request: CreateProductRequest
  Response: ProductResponse

PUT /api/products/{id} (ADMIN only)
  Request: UpdateProductRequest
  Response: ProductResponse

DELETE /api/products/{id} (ADMIN only - soft delete)
  Response: 204 No Content
```

### **OrderController:**
```
POST /api/orders
  Request: CreateOrderRequest { items: [{ productId, quantity }] }
  Response: OrderResponse { id, items, subtotal, totalDiscount, total, appliedDiscount }

GET /api/orders/{id}
  Response: OrderResponse (ownership check)

GET /api/orders
  Query params: page, size, sort
  Response: PageResponse<OrderResponse> (filtered by ownership)
```

---

## 10. DTOs & Response Structure ✅

### **OrderResponse (Enhanced for Interview):**
```json
{
  "id": 1,
  "userId": 2,
  "items": [
    {
      "productId": 10,
      "productName": "Laptop",
      "quantity": 2,
      "unitPrice": 500.00,
      "subtotal": 1000.00,
      "discountApplied": 100.00
    }
  ],
  "subtotal": 1000.00,
  "totalDiscount": 100.00,
  "total": 900.00,
  "appliedDiscount": {
    "strategy": "Premium10PlusLarge5Strategy",
    "percentage": 15,
    "description": "Premium user with large order discount"
  },
  "createdAt": "2024-01-15T10:30:00Z"
}
```

**Rationale:** Shows discount computation transparency for interview discussion.

---

## 11. OpenAPI/Swagger Configuration ✅

### **Dependencies:**
```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.3.0</version>
</dependency>
```

### **Configuration:**
```java
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI shopApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Shop API")
                .version("1.0.0")
                .description("E-commerce backend API"));
    }
}
```

**Access:** `http://localhost:8080/swagger-ui/index.html`

---

## 12. Dockerfile (Multi-Stage) ✅

```dockerfile
# Build stage
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Revisions:**
- ✅ Use Alpine for smaller image size
- ✅ Multi-stage build for optimization
- ✅ Skip tests in Docker build (run separately)

---

## 13. Additional Considerations

### **Global Exception Handler:**
```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(...)
    
    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(...)
    
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(...)
}
```



---

## 14. Implementation Order 

1. ✅ Project setup (pom.xml, package structure)
2. ✅ Domain models (User, Product, Order, Role)
3. ✅ Flyway migrations (V1, V2)
4. ✅ JPA repositories
5. ✅ Security configuration (JWT)
6. ✅ Auth service & controller
7. ✅ Product service & controller
8. ✅ Discount strategies & resolver
9. ✅ Order service & controller
10. ✅ DTOs & mappers
11. ✅ Exception handlers
12. ✅ Tests (unit + integration)
13. ✅ Dockerfile
14. ✅ docker-compose.yml
15. ✅ README.md
16. ✅ Final testing & polish

---

## Roles in the System

The application defines three roles (defined in `Role` enum):
- **ADMIN**: Full access to all resources, including product management
- **PREMIUM**: Premium users with access to special discounts
- **USER**: Standard users with basic access

Note: The database seeds three users: **`admin`**, **`premium`**, and **`user`**, all with password **`password123`**.

## 15. Running Project

1. **Make Sure docker & docker-compose are installed:**    
2. **in the base project folder,use the following command to run the project :** docker compose up -d --build .
3. **browse** : http://localhost:8080/swagger-ui/index.html to see the swagger endpoints.
4. ** You may also Check and use the attached collection in the repo ( Shop-API.postman_collection.json) for postman consumption**  :
 import the collection in the postman and replace baseUrl with : http://localhost:8080 to start consuming the collection.

6. use the pre-generated users in the **Roles in the System** section above to consume the endpoints.
7. **You may stop the project by running:** docker compose down -v .
