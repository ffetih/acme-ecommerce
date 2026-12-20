package io.tech.siose.acme.ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Acme's B2B ordering: dealers of Acme's customers order from their customer's catalogue.
 *
 * <p>A Spring Modulith: every direct sub-package is an application module (catalog, dealer, ordering,
 * invoicing). Modules use each other only through their top-level package; their {@code internal}
 * packages are private, and {@code ModularityTests} fails the build if that rule is broken.
 * {@code @EnableAsync} lets event listeners run after the publishing transaction, on their own.
 */
@SpringBootApplication
@EnableAsync
public class EcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
    }
}
