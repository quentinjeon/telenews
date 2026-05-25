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
class ArchitectureTest :
    DescribeSpec({

        val importedClasses =
            ClassFileImporter()
                .importPackages("com.telenews")

        describe("Clean Architecture 의존성 규칙") {

            it("domain 레이어는 application, infrastructure, presentation에 의존하지 않는다") {
                ArchRuleDefinition
                    .noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                        "..application..",
                        "..infrastructure..",
                        "..presentation..",
                    ).check(importedClasses)
            }

            it("application 레이어는 infrastructure, presentation에 의존하지 않는다") {
                ArchRuleDefinition
                    .noClasses()
                    .that()
                    .resideInAPackage("..application..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                        "..infrastructure..",
                        "..presentation..",
                    ).check(importedClasses)
            }

            it("domain 엔티티는 JPA 어노테이션을 사용하지 않는다") {
                ArchRuleDefinition
                    .noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("jakarta.persistence..")
                    .check(importedClasses)
            }

            // ⚠️ DB_CLEAN_ARCH_AUDIT.md §2.1 — 현재 ArticleRepository/ArticleClusterRepository 가
            //     org.springframework.data.domain.{Page, Pageable} 을 import 중이어서 위반 2건 존재.
            //     PageQuery/PageResult 도입(DEV-BE-DOM-AUDIT-001) 완료 후 xit → it 로 전환할 것.
            xit("domain 레이어는 Spring 프레임워크에 의존하지 않는다") {
                ArchRuleDefinition
                    .noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                        "org.springframework..",
                        "org.hibernate..",
                    ).check(importedClasses)
            }

            it("domain 레이어는 Servlet/Jackson 등 인프라 라이브러리에 의존하지 않는다") {
                ArchRuleDefinition
                    .noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                        "jakarta.servlet..",
                        "com.fasterxml.jackson..",
                    ).check(importedClasses)
            }

            it("application 레이어는 JPA/Hibernate에 의존하지 않는다") {
                ArchRuleDefinition
                    .noClasses()
                    .that()
                    .resideInAPackage("..application..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                        "jakarta.persistence..",
                        "org.hibernate..",
                    ).check(importedClasses)
            }

            it("@Entity는 infrastructure.persistence 패키지에만 존재한다") {
                ArchRuleDefinition
                    .classes()
                    .that()
                    .areAnnotatedWith(jakarta.persistence.Entity::class.java)
                    .should()
                    .resideInAPackage("..infrastructure.persistence..")
                    .check(importedClasses)
            }

            it("domain의 Repository는 인터페이스이다") {
                ArchRuleDefinition
                    .classes()
                    .that()
                    .resideInAPackage("..domain..")
                    .and()
                    .haveSimpleNameEndingWith("Repository")
                    .should()
                    .beInterfaces()
                    .check(importedClasses)
            }
        }
    })
