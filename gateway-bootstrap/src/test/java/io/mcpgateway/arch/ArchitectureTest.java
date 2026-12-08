package io.mcpgateway.arch;

import static com.tngtech.archunit.core.domain.JavaModifier.ABSTRACT;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.ThrowsDeclaration;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/**
 * The dependency rule, enforced. Every rule here has been observed to fail on a deliberate
 * violation; see docs/PHASE-EVIDENCE.md.
 */
@AnalyzeClasses(
    packages = "io.mcpgateway",
    importOptions = {ImportOption.DoNotIncludeTests.class, ArchitectureTest.ExcludeTestJars.class})
class ArchitectureTest {

  /** The shared fakes travel in the gateway-application test-jar; they are not production code. */
  static final class ExcludeTestJars implements ImportOption {

    @Override
    public boolean includes(Location location) {
      return !location.contains("tests.jar") && !location.contains("test-classes");
    }
  }

  @ArchTest
  static final ArchRule domainDependsOnlyOnTheJdk =
      classes()
          .that()
          .resideInAPackage("io.mcpgateway.domain..")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage("java..", "io.mcpgateway.domain..");

  @ArchTest
  static final ArchRule applicationDependsOnlyOnDomainAndItself =
      classes()
          .that()
          .resideInAPackage("io.mcpgateway.application..")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage("java..", "io.mcpgateway.domain..", "io.mcpgateway.application..");

  @ArchTest
  static final ArchRule coreHasNoFrameworkAnnotations =
      noClasses()
          .that()
          .resideInAnyPackage("io.mcpgateway.domain..", "io.mcpgateway.application..")
          .should()
          .beAnnotatedWith("org.springframework.stereotype.Component")
          .orShould()
          .beAnnotatedWith("org.springframework.stereotype.Service")
          .orShould()
          .beAnnotatedWith("org.springframework.stereotype.Repository")
          .orShould()
          .beAnnotatedWith("org.springframework.context.annotation.Configuration")
          .orShould()
          .beAnnotatedWith("org.springframework.web.bind.annotation.RestController");

  @ArchTest
  static final ArchRule adaptersDoNotDependOnEachOther =
      slices().matching("io.mcpgateway.adapter.(*).(*)..").should().notDependOnEachOther();

  @ArchTest
  static final ArchRule useCasePortsHaveOneMethod =
      classes()
          .that()
          .resideInAPackage("io.mcpgateway.application.port.in..")
          .and()
          .areInterfaces()
          .should(singleAbstractMethod());

  @ArchTest
  static final ArchRule coreThrowsOnlyJdkExceptions =
      methods()
          .that()
          .areDeclaredInClassesThat()
          .resideInAnyPackage("io.mcpgateway.domain..", "io.mcpgateway.application..")
          .should(onlyJdkExceptionsInThrowsClause());

  @ArchTest
  static final ArchRule adaptersImplementApplicationPorts =
      classes()
          .that()
          .haveSimpleNameEndingWith("Adapter")
          .and()
          .resideInAPackage("io.mcpgateway.adapter..")
          .should(implementAnApplicationPort());

  @ArchTest
  static final ArchRule sdkTypesStayInTheMcpAdapter =
      noClasses()
          .that()
          .resideOutsideOfPackage("io.mcpgateway.adapter.in.mcp..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("io.modelcontextprotocol..", "org.springframework.ai.mcp..");

  private static ArchCondition<JavaClass> singleAbstractMethod() {
    return new ArchCondition<>("have exactly one abstract method") {
      @Override
      public void check(JavaClass item, ConditionEvents events) {
        long count =
            item.getMethods().stream()
                .filter(method -> method.getModifiers().contains(ABSTRACT))
                .filter(method -> !method.getName().equals("<init>"))
                .count();
        if (count != 1) {
          events.add(
              SimpleConditionEvent.violated(
                  item, item.getName() + " has " + count + " abstract methods"));
        }
      }
    };
  }

  private static ArchCondition<JavaMethod> onlyJdkExceptionsInThrowsClause() {
    return new ArchCondition<>("declare only JDK exceptions") {
      @Override
      public void check(JavaMethod item, ConditionEvents events) {
        for (ThrowsDeclaration<JavaMethod> declaration : item.getThrowsClause()) {
          JavaClass thrown = declaration.getRawType();
          if (!thrown.getPackageName().startsWith("java.")) {
            events.add(
                SimpleConditionEvent.violated(
                    item, item.getFullName() + " declares " + thrown.getName()));
          }
        }
      }
    };
  }

  private static ArchCondition<JavaClass> implementAnApplicationPort() {
    return new ArchCondition<>("implement an interface from the application layer") {
      @Override
      public void check(JavaClass item, ConditionEvents events) {
        boolean implementsPort =
            item.getAllRawInterfaces().stream()
                .anyMatch(
                    iface -> iface.getPackageName().startsWith("io.mcpgateway.application.port"));
        if (!implementsPort) {
          events.add(
              SimpleConditionEvent.violated(
                  item, item.getName() + " does not implement an application port"));
        }
      }
    };
  }
}
