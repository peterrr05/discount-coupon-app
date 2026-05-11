package app.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class HexagonalArchitectureTest {

    private static final String BASE_PACKAGE = "..";

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("core", "usecases", "adapters", "app");
    }

    @Test
    void givenCoreModuleWhenInspectedThenDoesNotDependOnSpringOrJpa() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("core..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework..",
                "jakarta.persistence..",
                "jakarta.servlet..",
                "usecases..",
                "adapters..",
                "app..");
        rule.check(classes);
    }

    @Test
    void givenUsecasesModuleWhenInspectedThenDoesNotDependOnSpringJpaOrAdapters() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("usecases..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework..",
                "jakarta.persistence..",
                "jakarta.servlet..",
                "adapters..",
                "app..");
        rule.check(classes);
    }

    @Test
    void givenControllersWhenInspectedThenOnlyLiveInAdaptersWebPackage() {
        ArchRule rule = classes()
            .that().areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
            .should().resideInAPackage("adapters.web..");
        rule.check(classes);
    }

    @Test
    void givenJpaEntitiesWhenInspectedThenOnlyLiveInAdaptersPersistenceEntityPackage() {
        ArchRule rule = classes()
            .that().areAnnotatedWith("jakarta.persistence.Entity")
            .should().resideInAPackage("adapters.persistence.jpa.entity..");
        rule.check(classes);
    }

    @Test
    void givenAdaptersWhenInspectedThenNotReferencedFromCoreOrUsecases() {
        ArchRule rule = noClasses()
            .that().resideInAnyPackage("core..", "usecases..")
            .should().dependOnClassesThat().resideInAPackage("adapters..");
        rule.check(classes);
    }

    @Test
    void givenInboundPortsWhenInspectedThenNamedWithApiPortSuffix() {
        ArchRule rule = classes()
            .that().resideInAPackage("usecases.api..")
            .and().areInterfaces()
            .should().haveSimpleNameEndingWith("ApiPort");
        rule.check(classes);
    }

    @Test
    void givenOutboundPortsWhenInspectedThenNamedWithSpiPortSuffix() {
        ArchRule rule = classes()
            .that().resideInAPackage("usecases.spi..")
            .and().areInterfaces()
            .should().haveSimpleNameEndingWith("SpiPort");
        rule.check(classes);
    }
}
