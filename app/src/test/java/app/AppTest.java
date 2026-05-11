package app;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

class AppTest {

    private static final String[] EMPTY_ARGS = new String[]{};

    @Test
    void givenAppClassWhenInspectedForSpringBootAnnotationThenIsAnnotated() {
        // given
        Class<App> appClass = App.class;

        // when
        SpringBootApplication annotation = appClass.getAnnotation(SpringBootApplication.class);

        // then
        assertThat(annotation).isNotNull();
        assertThat(annotation.scanBasePackages()).containsExactly("app", "adapters");
    }

    @Test
    void givenAppClassWhenInspectedForEntityScanAnnotationThenTargetsAdaptersEntityPackage() {
        // given
        Class<App> appClass = App.class;

        // when
        EntityScan annotation = appClass.getAnnotation(EntityScan.class);

        // then
        assertThat(annotation).isNotNull();
        assertThat(annotation.basePackages()).containsExactly("adapters.persistence.jpa.entity");
    }

    @Test
    void givenAppClassWhenInspectedForJpaRepositoriesAnnotationThenTargetsAdaptersRepositoryPackage() {
        // given
        Class<App> appClass = App.class;

        // when
        EnableJpaRepositories annotation = appClass.getAnnotation(EnableJpaRepositories.class);

        // then
        assertThat(annotation).isNotNull();
        assertThat(annotation.basePackages()).containsExactly("adapters.persistence.jpa.repository");
    }

    @Test
    void givenMockedSpringApplicationWhenMainInvokedWithoutArgumentsThenDelegatesToSpringApplicationRun() {
        // given
        ConfigurableApplicationContext mockedContext = mock(ConfigurableApplicationContext.class);

        try (MockedStatic<SpringApplication> springApplicationMock = mockStatic(SpringApplication.class)) {
            springApplicationMock
                .when(() -> SpringApplication.run(eq(App.class), any(String[].class)))
                .thenReturn(mockedContext);

            // when
            App.main(EMPTY_ARGS);

            // then
            springApplicationMock.verify(
                () -> SpringApplication.run(App.class, EMPTY_ARGS),
                times(1));
        }
    }

    @Test
    void givenMockedSpringApplicationWhenMainInvokedWithArgumentsThenForwardsArgumentsToSpringApplicationRun() {
        // given
        ConfigurableApplicationContext mockedContext = mock(ConfigurableApplicationContext.class);
        String[] commandLineArguments = {"--server.port=0", "--spring.main.banner-mode=off"};

        try (MockedStatic<SpringApplication> springApplicationMock = mockStatic(SpringApplication.class)) {
            springApplicationMock
                .when(() -> SpringApplication.run(eq(App.class), any(String[].class)))
                .thenReturn(mockedContext);

            // when
            App.main(commandLineArguments);

            // then
            springApplicationMock.verify(
                () -> SpringApplication.run(App.class, commandLineArguments),
                times(1));
        }
    }

    @Test
    void givenAppClassWhenInstantiatedThenInstanceIsNotNull() {
        // given / when
        App app = new App();

        // then
        assertThat(app).isNotNull();
    }
}
