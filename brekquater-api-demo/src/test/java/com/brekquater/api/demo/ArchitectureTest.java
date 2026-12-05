// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

// Also what the good profile's BQ-ARC rules read after a build.
class ArchitectureTest {

    @Test
    void theGoodApiNeverDependsOnTheBadOne() {
        noClasses().that().resideInAPackage("..demo.good..")
                .should().dependOnClassesThat().resideInAPackage("..demo.bad..")
                .check(new ClassFileImporter().importPackages("com.brekquater.api.demo"));
    }
}
