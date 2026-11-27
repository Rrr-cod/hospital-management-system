package com.hms;

import com.hms.shared.domain.TenantScopedEntity;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Entity;
import org.hibernate.annotations.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.hms");

    @Test
    void controllersShouldNotInjectRepositoriesDirectly() {
        noClasses()
                .that().areAnnotatedWith(RestController.class)
                .should().dependOnClassesThat().areAssignableTo(Repository.class)
                .check(classes);
    }

    @Test
    void tenantScopedEntitiesMustHaveHibernateTenantFilter() {
        classes()
                .that().areAssignableTo(TenantScopedEntity.class)
                .and().areAnnotatedWith(Entity.class)
                .should().beAnnotatedWith(Filter.class)
                .check(classes);
    }

    @Test
    void authShouldNotDependOnFeatureModulesOutsideTenantAndShared() {
        noClasses()
                .that().resideInAPackage("com.hms.auth..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.hms.patient..",
                        "com.hms.appointment..",
                        "com.hms.clinical..",
                        "com.hms.pharmacy..",
                        "com.hms.lab..",
                        "com.hms.billing.."
                )
                .check(classes);
    }
}
