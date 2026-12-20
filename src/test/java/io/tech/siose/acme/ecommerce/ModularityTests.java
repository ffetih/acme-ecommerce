package io.tech.siose.acme.ecommerce;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

@DisplayName("Module boundaries")
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(EcommerceApplication.class);

    @Test
    @DisplayName("No module reaches into another module's internal package, and there are no cycles")
    void verifiesModularStructure() {
        modules.verify();
    }

    @Test
    @DisplayName("Writes module diagrams (PlantUML) and module canvases to target/spring-modulith-docs")
    void writesDocumentation() {
        new Documenter(modules).writeDocumentation();
    }
}
