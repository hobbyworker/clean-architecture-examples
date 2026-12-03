package com.example.todo;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** The dependency rule, checked by ArchUnit (mise run layers) on the compiled classes. */
@AnalyzeClasses(packages = "com.example.todo", importOptions = ImportOption.DoNotIncludeTests.class)
class LayerRulesTest {

    // The composition root may use everything; the web and data layers may use the domain but not each other.
    @ArchTest
    static final ArchRule layers = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Container").definedBy("com.example.todo")
            .layer("Web").definedBy("com.example.todo.web..")
            .layer("Data").definedBy("com.example.todo.data..")
            .layer("Domain").definedBy("com.example.todo.domain..")
            .whereLayer("Container").mayNotBeAccessedByAnyLayer()
            .whereLayer("Web").mayOnlyBeAccessedByLayers("Container")
            .whereLayer("Data").mayOnlyBeAccessedByLayers("Container")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Container", "Web", "Data");

    // The domain is plain Java: no web, database or server framework.
    @ArchTest
    static final ArchRule domainUsesNoFramework = noClasses()
            .that().resideInAPackage("com.example.todo.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "tools.jackson..", "com.fasterxml.jackson..", "jakarta..",
                    "org.apache..", "org.sqlite..", "java.sql..", "javax.sql..", "org.slf4j..");
}
