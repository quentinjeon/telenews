package com.telenews.architecture

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition
import io.kotest.core.spec.style.DescribeSpec

/**
 * Clean Architecture 의존성 규칙 테스트 (ArchUnit)
 * - domain → 외부 의존 금지
 * - application → domain만 의존
 * - infrastructure → domain, application 의존
 * - presentation → domain, application 의존
 */
class ArchitectureTest : DescribeSpec({

    val importedClasses = ClassFileImporter()
        .importPackages("com.telenews")

    describe("Clean Architecture 의존성 규칙") {

        it("domain 레이어는 application, infrastructure, presentation에 의존하지 않는다") {
            ArchRuleDefinition.noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                    "..application..",
                    "..infrastructure..",
                    "..presentation..",
                )
                .check(importedClasses)
        }

        it("application 레이어는 infrastructure, presentation에 의존하지 않는다") {
            ArchRuleDefinition.noClasses()
                .that()
                .resideInAPackage("..application..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                    "..infrastructure..",
                    "..presentation..",
                )
                .check(importedClasses)
        }

        it("domain 엔티티는 JPA 어노테이션을 사용하지 않는다") {
            ArchRuleDefinition.noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("jakarta.persistence..")
                .check(importedClasses)
        }
    }
})
