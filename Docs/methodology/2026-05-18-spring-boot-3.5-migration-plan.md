# Spring Boot 3.4 → 3.5 LTS 마이그레이션 계획

**작성일**: 2026-05-18
**상태**: 계획(Plan only)
**관련**: Context7 MCP 진단 결과(P1-2) — `Spring Boot 3.5.9` 가 현재 LTS이고 본 프로젝트는 `3.4.3` 으로 1 minor 뒤져 있음.

---

## 1. 왜 지금인가
- 3.4 는 **non-LTS** 라 보안 패치 윈도우가 짧다.
- 3.5 는 LTS(Long-Term Support) — Observability 표준화, `RestClient` 안정화, GraalVM 네이티브 이미지 개선 등 운영 가치가 크다.
- 4.0(이미 출시)은 Jakarta EE 11 기반이라 호환 매트릭스가 비교적 큰 변화 — 3.5 LTS 가 안전한 디딤돌.

## 2. 호환성 매트릭스 (3.4 → 3.5)
| 컴포넌트 | 3.4.3 | 3.5.9 | breaking |
|---|---|---|---|
| Kotlin | 2.1.20 | 2.1.x / 2.2.x | 호환 |
| Java | 21 LTS | 21 LTS / 25 (옵션) | 호환 |
| Hibernate ORM | 6.6.x | 6.6.x | 호환 |
| Spring Security | 6.4.x | 6.5.x | `WebSecurity#ignoring` 등 일부 deprecation |
| Spring Data JPA | 3.4.x | 3.5.x | 호환 |
| Spring Kafka | 3.3.x | 3.3.x | 호환 |
| Spring WebFlux | 6.2.x | 6.2.x | 호환 |
| SpringDoc OpenAPI | 2.8.4 | 2.9.x | 호환 (마이너 업글) |
| Micrometer | 1.14.x | 1.15.x | 호환 |
| Flyway | 10.x | 10.x | 호환 |

## 3. 변경 작업 (예상 PR 1건)
1. `build.gradle.kts`
   - `id("org.springframework.boot") version "3.5.9"`
   - `id("io.spring.dependency-management") version "1.1.7"` (그대로)
2. 의존성 명시 버전 동기화
   - `springdoc-openapi-starter-webmvc-ui:2.9.x` 로 상향
   - `kotlin-coroutines-core` 호환 확인 (현재 1.9.0 → 변경 불필요)
3. 코드 변경 후보 (자동 적용 가능)
   - `SecurityFilterChain` 람다 시그니처가 좁아진 부분 (3.5 에서 deprecated 정리)
   - `RestTemplate` 사용처 → `RestClient` 전환 (옵션, 본 마이그레이션 범위 밖)
4. 테스트
   - `./gradlew test` 전체 통과
   - Architecture / JPA 통합 테스트 통과
   - 부팅 시 Hibernate `ddl-auto=validate` 무결성 검증

## 4. 위험 / 롤백 계획
- 위험도: **낮음** (LTS 점프, 동일 메이저 라인 내)
- 롤백: build.gradle 한 줄 되돌리기 → DB 마이그레이션 영향 없음
- 운영 영향: 무중단 배포 가능

## 5. 일정 (제안)
| 단계 | 기간 | 책임 |
|---|---|---|
| PoC 브랜치 + 빌드/테스트 통과 | 0.5d | 백엔드 담당 |
| Staging 1주 모니터링 (Actuator + Prometheus 지표) | 5d | 운영 |
| Prod 적용 + 1주 모니터링 | 5d | 운영 |

## 6. 후속(별도 PR)
- `RestTemplate` → `RestClient` 전환 (OllamaChatAdapter, OllamaEmbeddingAdapter 등)
- Spring Security 6.5 lambda DSL 마이그레이션
- GraalVM 네이티브 이미지 빌드 PoC
