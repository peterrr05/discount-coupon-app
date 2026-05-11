package adapters.persistence.jpa;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootConfiguration
@EnableAutoConfiguration(exclude = {
    RedisAutoConfiguration.class,
    RedisRepositoriesAutoConfiguration.class
})
@EntityScan(basePackages = "adapters.persistence.jpa.entity")
@EnableJpaRepositories(basePackages = "adapters.persistence.jpa.repository")
@ComponentScan(basePackages = {
    "adapters.persistence.jpa.adapter",
    "adapters.persistence.jpa.mapper"
})
public class PersistenceTestBootConfig {
}
