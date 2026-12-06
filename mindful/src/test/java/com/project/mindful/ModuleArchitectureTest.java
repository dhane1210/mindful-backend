package com.project.mindful;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ModuleArchitectureTest {
    private static final String ACCOUNTS = "com.project.mindful.accounts";
    private static final String INTERNAL = ACCOUNTS + ".internal.";

    @Test
    void verifiesModulesAndLimitsLegacyAccountsReferences() throws Exception {
        ApplicationModules modules = ApplicationModules.of(MindfulApplication.class);
        assertThat(modules.getModuleByName("accounts")).isPresent();
        assertThat(modules.getModuleByName("scheduling")).isPresent();
        assertThat(modules.getModuleByName("community")).isPresent();
        assertThat(modules.stream().count()).isEqualTo(3);
        modules.verify();

        var applicationClasses = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.project.mindful");
        assertThat(applicationClasses.stream()
                .filter(type -> !type.getPackageName().equals("com.project.mindful.community")
                        && !type.getPackageName().startsWith("com.project.mindful.community."))
                .flatMap(type -> type.getDirectDependenciesFromSelf().stream())
                .filter(dependency -> dependency.getTargetClass().getName()
                        .startsWith("com.project.mindful.community.internal.")))
                .isEmpty();

        Set<String> references = applicationClasses.stream()
                .filter(type -> !type.getPackageName().equals(ACCOUNTS)
                        && !type.getPackageName().startsWith(ACCOUNTS + "."))
                .flatMap(type -> type.getDirectDependenciesFromSelf().stream())
                .filter(dependency -> dependency.getTargetClass().getName().startsWith(INTERNAL))
                .map(ModuleArchitectureTest::classPair)
                .collect(Collectors.toCollection(TreeSet::new));

        try (var reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/accounts-legacy-dependencies.txt"), StandardCharsets.UTF_8))) {
            assertThat(references).containsExactlyElementsOf(reader.lines().toList());
        }
    }

    private static String classPair(Dependency dependency) {
        return dependency.getOriginClass().getName().split("\\$", 2)[0].replace("com.project.mindful.", "")
                + " -> " + dependency.getTargetClass().getName().replace(INTERNAL, "");
    }
}
