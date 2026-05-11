package adapters;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {

    private static final String CORE_PACKAGE = "core..";
    private static final String USECASES_PACKAGE = "usecases..";
    private static final String USECASES_API_PACKAGE = "usecases.api..";
    private static final String USECASES_SPI_PACKAGE = "usecases.spi..";
    private static final String USECASES_SERVICE_PACKAGE = "usecases.service..";
    private static final String ADAPTERS_PACKAGE = "adapters..";
    private static final String ADAPTERS_WEB_PACKAGE = "adapters.web..";
    private static final String ADAPTERS_PERSISTENCE_PACKAGE = "adapters.persistence..";
    private static final String ADAPTERS_JPA_ENTITY_PACKAGE = "adapters.persistence.jpa.entity..";

    private static final String SPRING_PACKAGE = "org.springframework..";
    private static final String JAKARTA_PERSISTENCE_PACKAGE = "jakarta.persistence..";
    private static final String JAKARTA_SERVLET_PACKAGE = "jakarta.servlet..";
    private static final String JAKARTA_VALIDATION_PACKAGE = "jakarta.validation..";
    private static final String JACKSON_PACKAGE = "com.fasterxml.jackson..";
    private static final String HIBERNATE_PACKAGE = "org.hibernate..";

    private static final String INBOUND_PORT_SUFFIX = "ApiPort";
    private static final String OUTBOUND_PORT_SUFFIX = "SpiPort";

    private static final String REST_CONTROLLER_ANNOTATION = "org.springframework.web.bind.annotation.RestController";
    private static final String JPA_ENTITY_ANNOTATION = "jakarta.persistence.Entity";

    private static JavaClasses importedClasses;

    @BeforeAll
    static void importProductionClasses() {
        importedClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("core", "usecases", "adapters");
    }

    @Test
    void givenDomainModuleWhenInspectedThenDoesNotDependOnSpring() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(CORE_PACKAGE)
            .should().dependOnClassesThat().resideInAPackage(SPRING_PACKAGE)
            .because("the domain model must remain framework-free");

        rule.check(importedClasses);
    }

    @Test
    void givenDomainModuleWhenInspectedThenDoesNotDependOnJpaServletJacksonOrHibernate() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(CORE_PACKAGE)
            .should().dependOnClassesThat().resideInAnyPackage(
                JAKARTA_PERSISTENCE_PACKAGE,
                JAKARTA_SERVLET_PACKAGE,
                JAKARTA_VALIDATION_PACKAGE,
                JACKSON_PACKAGE,
                HIBERNATE_PACKAGE)
            .because("the domain model must remain framework-free");

        rule.check(importedClasses);
    }

    @Test
    void givenDomainModuleWhenInspectedThenDoesNotDependOnAdapters() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(CORE_PACKAGE)
            .should().dependOnClassesThat().resideInAPackage(ADAPTERS_PACKAGE)
            .because("the dependency rule forbids inner layers from referencing outer adapters");

        rule.check(importedClasses);
    }

    @Test
    void givenDomainModuleWhenInspectedThenDoesNotDependOnApplication() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(CORE_PACKAGE)
            .should().dependOnClassesThat().resideInAPackage(USECASES_PACKAGE)
            .because("the domain model is the innermost layer and depends on nothing else in the system");

        rule.check(importedClasses);
    }

    @Test
    void givenApplicationModuleWhenInspectedThenDoesNotDependOnSpring() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(USECASES_PACKAGE)
            .should().dependOnClassesThat().resideInAPackage(SPRING_PACKAGE)
            .because("application services and ports must remain framework-free");

        rule.check(importedClasses);
    }

    @Test
    void givenApplicationModuleWhenInspectedThenDoesNotDependOnJpaServletJacksonOrHibernate() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(USECASES_PACKAGE)
            .should().dependOnClassesThat().resideInAnyPackage(
                JAKARTA_PERSISTENCE_PACKAGE,
                JAKARTA_SERVLET_PACKAGE,
                JAKARTA_VALIDATION_PACKAGE,
                JACKSON_PACKAGE,
                HIBERNATE_PACKAGE)
            .because("application services and ports must remain framework-free");

        rule.check(importedClasses);
    }

    @Test
    void givenApplicationModuleWhenInspectedThenDoesNotDependOnAdapters() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(USECASES_PACKAGE)
            .should().dependOnClassesThat().resideInAPackage(ADAPTERS_PACKAGE)
            .because("the application layer must not reach into infrastructure adapters");

        rule.check(importedClasses);
    }

    @Test
    void givenInboundPortPackageWhenInspectedThenAllTypesAreInterfaces() {
        ArchRule rule = classes()
            .that().resideInAPackage(USECASES_API_PACKAGE)
            .and().haveSimpleNameEndingWith(INBOUND_PORT_SUFFIX)
            .should().beInterfaces()
            .because("inbound ports define behaviour contracts and must be interfaces");

        rule.check(importedClasses);
    }

    @Test
    void givenOutboundPortPackageWhenInspectedThenAllTypesAreInterfaces() {
        ArchRule rule = classes()
            .that().resideInAPackage(USECASES_SPI_PACKAGE)
            .and().haveSimpleNameNotEndingWith("Exception")
            .should().beInterfaces()
            .because("outbound ports are abstractions implemented by adapters and must be interfaces");

        rule.check(importedClasses);
    }

    @Test
    void givenInboundPortInterfacesWhenInspectedThenUseApiPortSuffix() {
        ArchRule rule = classes()
            .that().resideInAPackage(USECASES_API_PACKAGE)
            .and().areInterfaces()
            .should().haveSimpleNameEndingWith(INBOUND_PORT_SUFFIX)
            .because("inbound ports must be discoverable through a consistent suffix");

        rule.check(importedClasses);
    }

    @Test
    void givenOutboundPortInterfacesWhenInspectedThenUseSpiPortSuffix() {
        ArchRule rule = classes()
            .that().resideInAPackage(USECASES_SPI_PACKAGE)
            .and().areInterfaces()
            .should().haveSimpleNameEndingWith(OUTBOUND_PORT_SUFFIX)
            .because("outbound ports must be discoverable through a consistent suffix");

        rule.check(importedClasses);
    }

    @Test
    void givenApplicationServicesWhenInspectedThenImplementInboundPorts() {
        ArchRule rule = classes()
            .that().resideInAPackage(USECASES_SERVICE_PACKAGE)
            .and().areNotInterfaces()
            .should().implement(com.tngtech.archunit.base.DescribedPredicate.describe(
                "an inbound port interface",
                javaClass -> javaClass.getPackageName().equals("usecases.api")
                    && javaClass.isInterface()
                    && javaClass.getSimpleName().endsWith(INBOUND_PORT_SUFFIX)))
            .because("application services exist to fulfil the inbound port contracts");

        rule.check(importedClasses);
    }

    @Test
    void givenRestControllersWhenInspectedThenLiveOnlyInAdaptersWebPackage() {
        ArchRule rule = classes()
            .that().areAnnotatedWith(REST_CONTROLLER_ANNOTATION)
            .should().resideInAPackage(ADAPTERS_WEB_PACKAGE)
            .because("REST controllers are inbound adapters and belong in adapters.web");

        rule.check(importedClasses);
    }

    @Test
    void givenJpaEntitiesWhenInspectedThenLiveOnlyInAdaptersJpaEntityPackage() {
        ArchRule rule = classes()
            .that().areAnnotatedWith(JPA_ENTITY_ANNOTATION)
            .should().resideInAPackage(ADAPTERS_JPA_ENTITY_PACKAGE)
            .because("JPA entities are persistence concerns isolated to the JPA adapter");

        rule.check(importedClasses);
    }

    @Test
    void givenWebAdapterWhenInspectedThenDoesNotDependOnPersistenceAdapter() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(ADAPTERS_WEB_PACKAGE)
            .should().dependOnClassesThat().resideInAPackage(ADAPTERS_PERSISTENCE_PACKAGE)
            .because("inbound and outbound adapters must remain independent and communicate via ports");

        rule.check(importedClasses);
    }

    @Test
    void givenPersistenceAdapterWhenInspectedThenDoesNotDependOnWebAdapter() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(ADAPTERS_PERSISTENCE_PACKAGE)
            .should().dependOnClassesThat().resideInAPackage(ADAPTERS_WEB_PACKAGE)
            .because("inbound and outbound adapters must remain independent and communicate via ports");

        rule.check(importedClasses);
    }

    @Test
    void givenAdaptersModuleWhenInspectedThenDoesNotReferenceBootstrapModule() {
        ArchRule rule = noClasses()
            .that().resideInAPackage(ADAPTERS_PACKAGE)
            .should().dependOnClassesThat().resideInAPackage("app..")
            .because("adapters must not depend on the Spring Boot bootstrap module");

        rule.check(importedClasses);
    }
}
