# Testing Guide

This project includes both Java unit/integration tests and API tests (Bruno).

## Java Tests

Tests are located in `src/test/java/de/cyberparcel/apaches/` organized by layer:
- `service/` - Service layer tests
- `controller/` - Controller layer tests (future)
- `repository/` - Repository layer tests (future)

### Running Java Tests Locally

```bash
# Run all tests
./gradlew test

# Run specific test class
./gradlew test --tests UserServiceTest

# Run specific test method
./gradlew test --tests UserServiceTest.testReserveLockers_Incoming

# Run with detailed output
./gradlew test -i

# Run tests with coverage report
./gradlew test jacocoTestReport
```

### Running Tests in Docker

```bash
# Start PostgreSQL (required for tests)
docker-compose up -d db

# Run tests using Docker Compose
docker-compose run --rm test

# Or build and run the test image manually
docker build -f Dockerfile.test -t apaches:test .
docker run --rm --network apaches_default \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/testdb \
  -e SPRING_DATASOURCE_USERNAME=postgres \
  -e SPRING_DATASOURCE_PASSWORD=postgres \
  apaches:test
```

### Test Properties

Tests use the `test` Spring profile with configuration from `src/main/resources/application-test.properties`:
- Connects to PostgreSQL via JDBC
- Disables JPA DDL auto (uses Flyway migrations)
- Enhanced logging for debugging

## API Tests (Bruno)

Bruno API tests are located in `src/bruno/` and test the running application.

### Running API Tests Locally

```bash
# Start the app
./gradlew bootRun --args='--spring.profiles.active=test'

# In another terminal, run Bruno tests
cd src/bruno
bru run --env test --bail
```

## CI/CD Integration

The Forgejo workflow (`.forgejo/workflows/deploy.yaml`) runs both:
1. **Java Tests** - Unit and integration tests (`./gradlew test`)
2. **API Tests** - Bruno tests after app starts

Both must pass before deployment.

## Writing New Tests

### Example: Service Test

```java
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class YourServiceTest {
    
    @Autowired
    private YourService yourService;
    
    @BeforeEach
    void setUp() {
        // Setup test data
    }
    
    @Test
    @DisplayName("Should do something")
    void testSomething() {
        // Arrange
        // Act
        // Assert
    }
}
```

**Key annotations:**
- `@SpringBootTest` - Loads full Spring context
- `@ActiveProfiles("test")` - Uses test database config
- `@Transactional` - Rolls back each test (no data persists)
- `@DisplayName` - Readable test names in reports

## Test Database

Tests use a separate PostgreSQL database (`testdb`) to avoid affecting the development database.

The database is:
- Automatically cleaned/migrated before test runs via Flyway
- Rolled back after each test (via `@Transactional`)
- Available via `docker-compose up db` on port 5432

Access via Adminer: http://localhost:8081

## Coverage

To generate a test coverage report:

```bash
./gradlew test jacocoTestReport
# Report available at: build/reports/jacoco/test/html/index.html
```

## Troubleshooting

**"Connection refused" errors:**
- Ensure PostgreSQL is running: `docker-compose up db`
- Check database credentials in `application-test.properties`

**Tests fail locally but pass in CI:**
- Make sure you're using `--args='--spring.profiles.active=test'` when running app
- Clear Gradle cache: `./gradlew clean`

**Flyway migration errors:**
- Check migration files in `src/main/resources/db/migration/`
- Ensure they run in correct order (versioning: V1__, V2__, etc.)
