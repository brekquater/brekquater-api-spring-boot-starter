// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.FailedTest;
import com.brekquater.api.rules.TestResults;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ArchitectureTestReportTest {

    // Cut down from what Surefire wrote for ArchUnit 1.5.1: an @ArchTest field names only the simple class name.
    private static final String ARCH_UNIT = """
            <testsuite name="com.example.ArchitectureTest">
              <testcase name="billingStaysOut" classname="ArchitectureTest">
                <failure message="Architecture Violation [Priority: MEDIUM] - Rule &apos;no classes that reside in a package &apos;..billing..&apos; should depend on classes that reside in a package &apos;..orders..&apos;, because modules stay apart&apos; was violated (1 times):&#10;Field &lt;com.example.billing.Billing.s&gt; has type &lt;com.example.orders.Secret&gt; in (Billing.java:0)" type="java.lang.AssertionError">trace</failure>
              </testcase>
              <testcase name="ordersStayOut" classname="ArchitectureTest"/>
              <testcase name="ignored" classname="ArchitectureTest"><skipped/></testcase>
            </testsuite>
            """;

    // Cut down from what Surefire wrote for ApplicationModules.verify() of Spring Modulith 2.2.0.
    private static final String MODULITH = """
            <testsuite name="com.example.ModulesTest">
              <testcase name="modulesAreSound" classname="com.example.ModulesTest">
                <error message="- Cycle detected: Slice billing -&gt; &#10;  Slice billing" type="org.springframework.modulith.core.Violations">trace</error>
              </testcase>
              <testcase name="documentsTheModules" classname="com.example.ModulesTest"/>
            </testsuite>
            """;

    @Test
    void marksABrokenArchUnitRuleAndKeepsItsDescription() {
        TestResults results = read(ARCH_UNIT);

        assertThat(results.failed()).containsExactly(new FailedTest("ArchitectureTest", "billingStaysOut", true,
                Optional.of("no classes that reside in a package '..billing..' should depend on classes that reside "
                        + "in a package '..orders..', because modules stay apart")));
    }

    @Test
    void countsTheArchitectureTestsThatPassedOrBrokeARule() {
        assertThat(read(ARCH_UNIT).architectureTests()).isEqualTo(2);
    }

    @Test
    void marksASpringModulithViolationInASuiteOfAnyName() {
        TestResults results = read(MODULITH);

        assertThat(results.failed()).containsExactly(
                new FailedTest("com.example.ModulesTest", "modulesAreSound", true, Optional.empty()));
        assertThat(results.architectureTests()).isEqualTo(1);
    }

    // Gradle 9.4 starts the message with the exception class; ArchUnit writes a layered rule over several lines.
    @Test
    void marksAViolationInAGradleReportAndPutsItsRuleOnOneLine() {
        TestResults results = read("""
                <testsuite name="com.example.LayeringTest">
                  <testcase name="layers" classname="com.example.LayeringTest">
                    <failure message="java.lang.AssertionError: Architecture Violation [Priority: MEDIUM] - Rule &apos;Layered architecture considering all dependencies, consisting of&#13;&#10;layer &apos;Web&apos; (&apos;..web..&apos;)&#13;&#10;where layer &apos;Web&apos; may not be accessed by any layer&apos; was violated (1 times):" type="java.lang.AssertionError">trace</failure>
                  </testcase>
                </testsuite>
                """);

        assertThat(results.failed().get(0).brokenRule())
                .contains("Layered architecture considering all dependencies, consisting of layer 'Web' ('..web..') "
                        + "where layer 'Web' may not be accessed by any layer");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ArchitectureTest$Layers", "OrdersTest$ArchitectureTests", "ArchitectureTest", "LayerArchitectureTests", "ArchTest", "ArchTests", "ArchUnitTest",
            "ArchUnitTests", "ModularityTest", "ModularityTests", "ArchitectureIT", "ModularityIT"})
    void recognisesAnArchitectureSuiteByItsName(String simpleName) {
        assertThat(read(passingSuite("com.example." + simpleName)).architectureTests()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SearchTest", "ArchiveTest", "ArchitectureRecordControllerTest", "OrdersTest"})
    void doesNotTakeOtherSuitesForArchitectureSuites(String simpleName) {
        assertThat(read(passingSuite("com.example." + simpleName)).architectureTests()).isZero();
    }

    @Test
    void leavesAnOtherFailureInAnArchitectureSuiteUnmarkedAndUncounted() {
        TestResults results = read("""
                <testsuite name="com.example.ArchitectureTest">
                  <testcase name="importsClasses" classname="com.example.ArchitectureTest">
                    <error message="boom" type="java.lang.IllegalStateException">trace</error>
                  </testcase>
                </testsuite>
                """);

        assertThat(results.failed()).containsExactly(new FailedTest("com.example.ArchitectureTest", "importsClasses"));
        assertThat(results.architectureTests()).isZero();
    }

    @Test
    void cutsAVeryLongRuleDescription() {
        TestResults results = read("""
                <testsuite name="a"><testcase name="one" classname="A">
                  <failure message="Architecture Violation [Priority: HIGH] - Rule &apos;%s&apos; was violated (2 times):"/>
                </testcase></testsuite>
                """.formatted("x".repeat(900)));

        assertThat(results.failed().get(0).brokenRule()).contains("x".repeat(500) + "...");
    }

    private static String passingSuite(String name) {
        return "<testsuite name=\"" + name + "\"><testcase name=\"one\" classname=\"" + name + "\"/></testsuite>";
    }

    private static TestResults read(String xml) {
        return JunitXmlReport.read(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }
}
