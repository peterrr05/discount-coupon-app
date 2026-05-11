package adapters.persistence.jpa;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public abstract class AbstractJpaIntegrationTest {

    private static final AtomicReference<String> CURRENT_DB = new AtomicReference<>(newDatabaseName());

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
        CURRENT_DB.set(newDatabaseName());
        registry.add("spring.datasource.url",
            () -> "jdbc:h2:mem:" + CURRENT_DB.get() + ";MODE=LEGACY;DB_CLOSE_DELAY=-1");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.H2Dialect");
    }

    private static String newDatabaseName() {
        return "it_" + UUID.randomUUID().toString().replace("-", "");
    }
}
