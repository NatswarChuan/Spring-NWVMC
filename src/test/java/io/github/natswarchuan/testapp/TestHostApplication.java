package io.github.natswarchuan.testapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot host application simulating an external project embedding {@code controller-to-api-framework.jar}.
 *
 * <p>Leverages Spring Boot 3 {@code AutoConfiguration.imports} for automatic component discovery.
 *
 * @author NatswarChuan
 */
@SpringBootApplication
public class TestHostApplication {

  /**
   * Main entry point to launch the test host application.
   *
   * @param args command-line arguments
   */
  public static void main(final String[] args) {
    SpringApplication.run(TestHostApplication.class, args);
  }
}


