package com.example.screenlog.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * Architecture rules of ScreenLog, checked against the compiled production classes.
 */
class ArchitectureTest {
    private static final String CONTROLLERS = "Controllers";
    private static final String SERVICES = "Services";
    private static final String REPOSITORIES = "Repositories";
    private static final String DOMAIN = "Domain";

    private JavaClasses applicationClasses() {
        return new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.example.screenlog");
    }

    @Test
    void layeredArchitectureIsRespected() {
        // Only dependencies between the four layers matter; JDK and Spring types are ignored.
        ArchRule rule = layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer(CONTROLLERS).definedBy("..web.controller..")
                .layer(SERVICES).definedBy("..service..")
                .layer(REPOSITORIES).definedBy("..repository..")
                .layer(DOMAIN).definedBy("..domain..")

                .whereLayer(CONTROLLERS).mayOnlyAccessLayers(SERVICES, DOMAIN)
                .whereLayer(SERVICES).mayOnlyAccessLayers(REPOSITORIES, DOMAIN)
                .whereLayer(REPOSITORIES).mayOnlyAccessLayers(DOMAIN)
                .whereLayer(DOMAIN).mayNotAccessAnyLayer()
                .whereLayer(CONTROLLERS).mayNotBeAccessedByAnyLayer()

                .because("dependencies must point from the web layer down to the domain");

        rule.check(applicationClasses());
    }

    @Test
    void repositoryClassesHaveConsistentNames() {
        ArchRule rule = classes()
                .that().resideInAPackage("..repository..")
                .should().haveSimpleNameEndingWith("Repository")
                .because("a class in the repository package must be recognizable by its name");

        rule.check(applicationClasses());
    }

    @Test
    void mvcControllersLiveInTheControllerPackage() {
        ArchRule rule = classes()
                .that().areAnnotatedWith(Controller.class)
                .or().areAnnotatedWith(RestController.class)
                .should().resideInAPackage("..web.controller..")
                .because("HTTP endpoints belong to the web layer");

        rule.check(applicationClasses());
    }

    @Test
    void servicesDoNotUseFieldInjection() {
        ArchRule rule = noFields()
                .that().areDeclaredInClassesThat().resideInAPackage("..service..")
                .should().beAnnotatedWith(Autowired.class)
                .because("services must receive their dependencies through the constructor");

        rule.check(applicationClasses());
    }
}
