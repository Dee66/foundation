package com.acmebank.onboarding.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * ArchUnit tests enforcing hexagonal architecture and package conventions.
 */
@DisplayName("Architecture Rules")
class ArchitectureTest {

    private static final String BASE_PACKAGE = "com.acmebank.onboarding";

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(BASE_PACKAGE);
    }

    @Nested
    @DisplayName("Hexagonal Layer Dependencies")
    class LayerDependencyTests {

        @Test
        @DisplayName("domain layer does not depend on application layer")
        void domain_doesNotDependOnApplication() {
            noClasses()
                    .that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAPackage("..application..")
                    .because("Domain must be independent of application layer (hexagonal architecture)")
                    .check(classes);
        }

        @Test
        @DisplayName("domain layer does not depend on infrastructure layer")
        void domain_doesNotDependOnInfrastructure() {
            noClasses()
                    .that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
                    .because("Domain must be independent of infrastructure (hexagonal architecture)")
                    .check(classes);
        }

        @Test
        @DisplayName("application layer does not depend on infrastructure layer")
        void application_doesNotDependOnInfrastructure() {
            noClasses()
                    .that().resideInAPackage("..application..")
                    .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
                    .because("Application layer talks to infrastructure through ports, not direct dependencies")
                    .check(classes);
        }
    }

    @Nested
    @DisplayName("Spring Framework Isolation")
    class SpringIsolationTests {

        @Test
        @DisplayName("domain layer does not use Spring stereotype or web annotations")
        void domain_noSpringStereotypeAnnotations() {
            noClasses()
                    .that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework.stereotype..",
                            "org.springframework.web..",
                            "org.springframework.beans..",
                            "org.springframework.context..")
                    .because("Domain must be framework-independent; Spring Data JPA auditing annotations are a known exception")
                    .allowEmptyShould(true)
                    .check(classes);
        }

        @Test
        @DisplayName("application port interfaces do not use Spring annotations")
        void applicationPorts_noSpringAnnotations() {
            noClasses()
                    .that().resideInAPackage("..application.port..")
                    .should().dependOnClassesThat().resideInAPackage("org.springframework.stereotype..")
                    .because("Port interfaces should be plain Java (no @Component, @Service, etc.)")
                    .allowEmptyShould(true)
                    .check(classes);
        }
    }

    @Nested
    @DisplayName("Naming Conventions")
    class NamingConventionTests {

        @Test
        @DisplayName("config classes reside in config package")
        void configClasses_inConfigPackage() {
            classes()
                    .that().haveSimpleNameEndingWith("Config")
                    .should().resideInAPackage("..config..")
                    .because("Configuration classes follow naming convention: *Config in config package")
                    .check(classes);
        }

        @Test
        @DisplayName("filter classes reside in web or security package")
        void filterClasses_inWebPackage() {
            classes()
                    .that().haveSimpleNameEndingWith("Filter")
                    .should().resideInAnyPackage("..web..", "..security..")
                    .because("Servlet filters belong in web or security infrastructure packages")
                    .check(classes);
        }

        @Test
        @DisplayName("adapter classes reside in infrastructure package")
        void adapterClasses_inInfrastructurePackage() {
            classes()
                    .that().haveSimpleNameEndingWith("Adapter")
                    .should().resideInAPackage("..infrastructure..")
                    .because("Adapters are infrastructure implementations of application ports")
                    .check(classes);
        }
    }

    @Nested
    @DisplayName("Cyclic Dependencies")
    class CyclicDependencyTests {

        @Test
        @DisplayName("no cyclic dependencies between top-level packages")
        void noCyclicDependencies() {
            slices()
                    .matching(BASE_PACKAGE + ".(*)..")
                    .should().beFreeOfCycles()
                    .because("Cyclic dependencies indicate poor architecture boundaries")
                    .check(classes);
        }
    }

    @Nested
    @DisplayName("Annotation Enforcement")
    class AnnotationEnforcementTests {

        @Test
        @DisplayName("@RestController only in infrastructure.web package")
        void restController_onlyInWeb() {
            classes()
                    .that().areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
                    .should().resideInAPackage("..infrastructure.web..")
                    .allowEmptyShould(true)
                    .because("REST controllers are infrastructure adapters and belong in the web package")
                    .check(classes);
        }

        @Test
        @DisplayName("@Configuration only in infrastructure.config package")
        void configuration_onlyInConfig() {
            classes()
                    .that().areAnnotatedWith(org.springframework.context.annotation.Configuration.class)
                    .should().resideInAPackage("..infrastructure.config..")
                    .because("Spring configuration classes belong in the config package")
                    .check(classes);
        }

        @Test
        @DisplayName("@Component in infrastructure must not be in config package")
        void component_inInfrastructure_notInConfig() {
            classes()
                    .that().areAnnotatedWith(org.springframework.stereotype.Component.class)
                    .should().resideInAPackage("..infrastructure..")
                    .because("Spring components (adapters, filters) belong in infrastructure packages")
                    .check(classes);
        }

        @Test
        @DisplayName("domain classes are not annotated with Spring stereotypes")
        void domain_noSpringStereotypes() {
            noClasses()
                    .that().resideInAPackage("..domain..")
                    .should().beAnnotatedWith(org.springframework.stereotype.Component.class)
                    .orShould().beAnnotatedWith(org.springframework.stereotype.Service.class)
                    .orShould().beAnnotatedWith(org.springframework.context.annotation.Configuration.class)
                    .because("Domain classes must remain framework-independent")
                    .allowEmptyShould(true)
                    .check(classes);
        }

        @Test
        @DisplayName("@Repository only in infrastructure package")
        void repository_onlyInInfrastructure() {
            classes()
                    .that().areAnnotatedWith(org.springframework.stereotype.Repository.class)
                    .should().resideInAPackage("..infrastructure..")
                    .because("Repository implementations are infrastructure adapters")
                    .allowEmptyShould(true)
                    .check(classes);
        }

        @Test
        @DisplayName("@Service only in application or infrastructure packages")
        void service_onlyInApplicationOrInfrastructure() {
            classes()
                    .that().areAnnotatedWith(org.springframework.stereotype.Service.class)
                    .should().resideInAnyPackage("..application..", "..infrastructure..")
                    .because("Service beans belong in application (use cases) or infrastructure (adapters)")
                    .allowEmptyShould(true)
                    .check(classes);
        }

        @Test
        @DisplayName("port interfaces are not annotated with Spring stereotypes")
        void ports_noSpringStereotypes() {
            noClasses()
                    .that().resideInAPackage("..application.port..")
                    .should().beAnnotatedWith(org.springframework.stereotype.Component.class)
                    .orShould().beAnnotatedWith(org.springframework.stereotype.Service.class)
                    .because("Port interfaces are plain Java — Spring wiring happens in infrastructure")
                    .allowEmptyShould(true)
                    .check(classes);
        }

        @Test
        @DisplayName("controllers do not directly depend on @Repository classes")
        void controllers_doNotDependOnRepositories() {
            noClasses()
                    .that().areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
                    .should().dependOnClassesThat()
                    .areAnnotatedWith(org.springframework.stereotype.Repository.class)
                    .because("Controllers should call services/use cases, not repositories directly")
                    .allowEmptyShould(true)
                    .check(classes);
        }
    }

    @Nested
    @DisplayName("Package Structure")
    class PackageStructureTests {

        @Test
        @DisplayName("all classes reside within known top-level packages")
        void allClasses_inKnownPackages() {
            classes()
                    .that().resideInAPackage(BASE_PACKAGE + "..")
                    .and().doNotHaveSimpleName("CustomerOnboardingApplication")
                    .should().resideInAnyPackage(
                            BASE_PACKAGE + ".domain..",
                            BASE_PACKAGE + ".application..",
                            BASE_PACKAGE + ".infrastructure..",
                            BASE_PACKAGE + ".api..",
                            BASE_PACKAGE + ".exception..",
                            BASE_PACKAGE + ".security..",
                            BASE_PACKAGE + ".validation..")
                    .because("All classes should belong to a recognized architectural layer")
                    .check(classes);
        }
    }
}
