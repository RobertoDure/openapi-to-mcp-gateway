package io.mcpgateway.arch;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Each outbound port has at least one adapter implementation in the production tree. */
class PortImplementationTest {

  private final JavaClasses classes =
      new ClassFileImporter()
          .withImportOption(new ImportOption.DoNotIncludeTests())
          .importPackages("io.mcpgateway");

  @Test
  void everyOutboundPortHasAnAdapterImplementation() {
    List<JavaClass> ports =
        classes.stream()
            .filter(JavaClass::isInterface)
            .filter(
                clazz -> clazz.getPackageName().startsWith("io.mcpgateway.application.port.out"))
            .toList();
    assertThat(ports).isNotEmpty();

    Set<String> implemented =
        classes.stream()
            .filter(clazz -> clazz.getPackageName().startsWith("io.mcpgateway.adapter."))
            .flatMap(clazz -> clazz.getAllRawInterfaces().stream())
            .map(JavaClass::getName)
            .collect(Collectors.toSet());

    List<String> missing =
        ports.stream().map(JavaClass::getName).filter(name -> !implemented.contains(name)).toList();

    assertThat(missing).isEmpty();
  }
}
