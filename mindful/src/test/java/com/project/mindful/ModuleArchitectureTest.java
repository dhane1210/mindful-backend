package com.project.mindful;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ModuleArchitectureTest {
    private static final String BASE_PACKAGE = "com.project.mindful.";
    private static final Map<String, Set<String>> DEPENDENCIES = Map.of(
            "accounts", Set.of(),
            "scheduling", Set.of("accounts"),
            "community", Set.of("accounts"),
            "assessments", Set.of("accounts"),
            "analysis", Set.of("accounts", "community"),
            "doctorportal", Set.of("accounts", "scheduling", "community")
    );
    private static final Set<String> BOOTSTRAP = Set.of(
            MindfulApplication.class.getName(),
            BASE_PACKAGE + "config.ModelMapperConfig",
            BASE_PACKAGE + "config.DemoConfiguration",
            BASE_PACKAGE + "config.DemoDataLoader",
            BASE_PACKAGE + "config.DemoFixtures"
    );

    @Test
    void verifiesSixClosedModulesAndBusinessCodeOwnership() throws Exception {
        ApplicationModules modules = ApplicationModules.of(MindfulApplication.class);
        assertThat(modules.stream().map(org.springframework.modulith.core.ApplicationModule::getName))
                .containsExactlyInAnyOrderElementsOf(DEPENDENCIES.keySet());
        for (var entry : DEPENDENCIES.entrySet()) {
            var metadata = Class.forName(BASE_PACKAGE + entry.getKey() + ".package-info")
                    .getPackage().getAnnotation(ApplicationModule.class);
            assertThat(metadata.type()).as(entry.getKey()).isEqualTo(ApplicationModule.Type.CLOSED);
            assertThat(metadata.allowedDependencies()).as(entry.getKey())
                    .containsExactlyInAnyOrderElementsOf(entry.getValue());
        }
        modules.verify();

        var applicationClasses = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages(MindfulApplication.class.getPackageName());
        assertThat(applicationClasses.stream()
                .filter(type -> !modules.contains(type))
                .filter(type -> !BOOTSTRAP.contains(type.getName().split("\\$", 2)[0])))
                .as("production classes outside the modules or application bootstrap")
                .isEmpty();

        for (String module : DEPENDENCIES.keySet()) {
            String modulePackage = BASE_PACKAGE + module;
            assertThat(applicationClasses.stream()
                    .filter(type -> !type.getPackageName().equals(modulePackage)
                            && !type.getPackageName().startsWith(modulePackage + "."))
                    .flatMap(type -> type.getDirectDependenciesFromSelf().stream())
                    .filter(dependency -> dependency.getTargetClass().getPackageName()
                            .startsWith(modulePackage + ".internal")))
                    .as("external references to %s internals", module)
                    .isEmpty();
        }
    }
}
