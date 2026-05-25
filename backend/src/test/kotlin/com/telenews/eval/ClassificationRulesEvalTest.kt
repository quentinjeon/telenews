package com.telenews.eval

import com.telenews.domain.classification.*
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

/**
 * Eval 테스트: 기사 카테고리 자동 분류 규칙 — 매칭 로직 검증
 * eval/article-classification-rules-cases.md 기반
 */
class ClassificationRulesEvalTest :
    DescribeSpec({

        // ===== Case 18-25: 키워드 매칭 로직 =====

        describe("Case 18: OR 모드 — 하나라도 포함") {
            it("DRAM 포함 시 매칭 성공") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "반도체 키워드",
                        themeId = 9,
                        keywords = listOf("반도체", "DRAM"),
                        matchMode = MatchMode.OR,
                    )
                rule.matches("삼성 DRAM 생산량 증가", "", null) shouldBe true
            }
        }

        describe("Case 19: AND 모드 — 부분 매칭 실패") {
            it("반도체 미포함 시 매칭 실패") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "반도체+DRAM",
                        themeId = 9,
                        keywords = listOf("반도체", "DRAM"),
                        matchMode = MatchMode.AND,
                    )
                rule.matches("삼성 DRAM 생산량 증가", "", null) shouldBe false
            }
        }

        describe("Case 20: AND 모드 — 모두 포함 성공") {
            it("반도체+DRAM 모두 포함 시 매칭 성공") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "반도체+DRAM",
                        themeId = 9,
                        keywords = listOf("반도체", "DRAM"),
                        matchMode = MatchMode.AND,
                    )
                rule.matches("삼성 반도체 DRAM 생산량 증가", "", null) shouldBe true
            }
        }

        describe("Case 21: 대소문자 무시 (caseSensitive: false)") {
            it("소문자 ai → AI 규칙 매칭 성공") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "AI 키워드",
                        themeId = 10,
                        keywords = listOf("AI"),
                        caseSensitive = false,
                    )
                rule.matches("국내 ai 스타트업 투자 증가", "", null) shouldBe true
            }
        }

        describe("Case 22: 대소문자 구분 (caseSensitive: true)") {
            it("소문자 ai ≠ AI 매칭 실패") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "AI 키워드 (대소문자 구분)",
                        themeId = 10,
                        keywords = listOf("AI"),
                        caseSensitive = true,
                    )
                rule.matches("국내 ai 스타트업 투자 증가", "", null) shouldBe false
            }
        }

        describe("Case 23: TITLE_ONLY 필드 매칭") {
            it("제목에 반도체 미포함 → 매칭 실패 (본문은 무시)") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "반도체 제목만",
                        themeId = 9,
                        keywords = listOf("반도체"),
                        matchField = MatchField.TITLE_ONLY,
                    )
                rule.matches("삼성전자 실적 발표", "반도체 사업부 호조...", null) shouldBe false
            }

            it("제목에 반도체 포함 → 매칭 성공") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "반도체 제목만",
                        themeId = 9,
                        keywords = listOf("반도체"),
                        matchField = MatchField.TITLE_ONLY,
                    )
                rule.matches("반도체 생산량 급증", "기타 내용", null) shouldBe true
            }
        }

        describe("Case 24: SOURCE_BASED 매칭 성공") {
            it("channelId가 sourceIds에 포함 → 매칭 성공") {
                val rule =
                    CategoryRule.createSourceBasedRule(
                        name = "소스 기반",
                        themeId = 5,
                        sourceIds = listOf(3, 7),
                    )
                rule.matches("아무 제목", "아무 본문", 7) shouldBe true
            }
        }

        describe("Case 25: SOURCE_BASED 매칭 실패") {
            it("channelId가 sourceIds에 미포함 → 매칭 실패") {
                val rule =
                    CategoryRule.createSourceBasedRule(
                        name = "소스 기반",
                        themeId = 5,
                        sourceIds = listOf(3, 7),
                    )
                rule.matches("아무 제목", "아무 본문", 10) shouldBe false
            }
        }

        // ===== Case 26: 우선순위 =====

        describe("Case 26: 우선순위에 따른 규칙 순서") {
            it("priority가 낮은 순서대로 정렬") {
                val rules =
                    listOf(
                        CategoryRule.createKeywordRule("C", themeId = 5, priority = 20, keywords = listOf("IT")),
                        CategoryRule.createKeywordRule("A", themeId = 9, priority = 5, keywords = listOf("반도체")),
                        CategoryRule.createKeywordRule("B", themeId = 1, priority = 10, keywords = listOf("경제")),
                    ).sortedBy { it.priority }

                rules[0].name shouldBe "A"
                rules[1].name shouldBe "B"
                rules[2].name shouldBe "C"
            }
        }

        // ===== Case 30-45: V6 시드 데이터 검증 =====

        describe("Case 33: SOURCE_BASED + KEYWORD 동시 매칭 시뮬레이션") {
            it("CNBC 기사 + 영문 키워드 → 경제 + 글로벌 2개 테마") {
                val sourceRule =
                    CategoryRule.createSourceBasedRule(
                        name = "경제 전문 매체",
                        themeId = 1, // 경제
                        priority = 3,
                        sourceIds = listOf(2, 3, 4, 10, 11, 13, 15, 17, 20),
                    )
                val keywordRule =
                    CategoryRule.createKeywordRule(
                        name = "글로벌 영문 키워드",
                        themeId = 8, // 글로벌
                        priority = 12,
                        keywords = listOf("Fed", "Wall Street", "IMF", "G7", "NATO"),
                        caseSensitive = true,
                    )

                val title = "Fed raises interest rates, Wall Street reacts"
                val channelId = 13L // CNBC

                sourceRule.matches(title, "", channelId) shouldBe true // 경제 매칭
                keywordRule.matches(title, "", channelId) shouldBe true // 글로벌 매칭
            }
        }

        describe("Case 34: TITLE_ONLY 규칙 — 제목에만 키워드 존재") {
            it("제목에 코스피 포함 → 매칭 성공") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "주식 제목 핵심",
                        themeId = 2,
                        keywords = listOf("코스피", "코스닥"),
                        matchField = MatchField.TITLE_ONLY,
                    )
                rule.matches("코스피 3000 돌파, 사상 최고가", "시장 참여자들의 기대감이 높아지고 있다...", null) shouldBe true
            }
        }

        describe("Case 35: TITLE_ONLY 규칙 — 본문에만 키워드 존재 (미매칭)") {
            it("제목에 코스피 미포함, 본문에만 존재 → 매칭 실패") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "주식 제목 핵심",
                        themeId = 2,
                        keywords = listOf("코스피"),
                        matchField = MatchField.TITLE_ONLY,
                    )
                rule.matches("한국 증시 급등세 지속", "코스피는 전일 대비 2.5% 상승했다...", null) shouldBe false
            }
        }

        describe("Case 36: CONTENT_ONLY 규칙 — 본문 전문 용어") {
            it("본문에 경기동행지수 포함 → 매칭 성공") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "경제 본문 확장",
                        themeId = 1,
                        priority = 30,
                        keywords = listOf("경기동행지수", "소비자물가지수"),
                        matchField = MatchField.CONTENT_ONLY,
                    )
                rule.matches("한국 경제 현황 보고서", "경기동행지수가 전월 대비 0.3포인트 상승하며...", null) shouldBe true
            }

            it("제목에만 키워드 존재, 본문에 없음 → 매칭 실패") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "경제 본문 확장",
                        themeId = 1,
                        keywords = listOf("경기동행지수"),
                        matchField = MatchField.CONTENT_ONLY,
                    )
                rule.matches("경기동행지수 발표", "올해 경제 성장이 기대된다", null) shouldBe false
            }
        }

        describe("Case 37: 영문 키워드 caseSensitive=true 매칭") {
            it("Bitcoin 정확히 일치 → 매칭 성공") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "암호화폐 영문",
                        themeId = 3,
                        keywords = listOf("Bitcoin", "Ethereum"),
                        caseSensitive = true,
                    )
                rule.matches("Bitcoin surges past 100K as institutional demand grows", "", null) shouldBe true
            }
        }

        describe("Case 38: 영문 키워드 caseSensitive=true 미매칭") {
            it("bitcoin ≠ Bitcoin → 매칭 실패") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "암호화폐 영문",
                        themeId = 3,
                        keywords = listOf("Bitcoin"),
                        caseSensitive = true,
                    )
                rule.matches("비트코인(bitcoin) 시세 급등", "", null) shouldBe false
            }
        }

        describe("Case 39: AND 모드 — 반도체 투자 복합 규칙") {
            it("반도체 + 투자 모두 포함 → 매칭 성공") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "반도체 투자 복합",
                        themeId = 9,
                        keywords = listOf("반도체", "투자"),
                        matchMode = MatchMode.AND,
                    )
                rule.matches("삼성전자, 반도체 사업에 300조 투자 결정", "", null) shouldBe true
            }
        }

        describe("Case 40: AND 모드 — 부분 매칭 실패") {
            it("반도체만 포함, 투자 미포함 → 매칭 실패") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "반도체 투자 복합",
                        themeId = 9,
                        keywords = listOf("반도체", "투자"),
                        matchMode = MatchMode.AND,
                    )
                rule.matches("반도체 공급 부족으로 가격 상승", "", null) shouldBe false
            }
        }

        describe("Case 41: 우선순위 계층 — SOURCE > TITLE_ONLY > KEYWORD > CONTENT_ONLY") {
            it("동일 테마에 대해 priority가 낮은 규칙이 먼저 매칭") {
                val sourceRule =
                    CategoryRule.createSourceBasedRule(
                        name = "경제 전문 매체 소스 분류",
                        themeId = 1,
                        priority = 3,
                        sourceIds = listOf(2, 3, 4),
                    )
                val titleRule =
                    CategoryRule.createKeywordRule(
                        name = "경제 제목 핵심 키워드",
                        themeId = 1,
                        priority = 8,
                        keywords = listOf("GDP"),
                        matchField = MatchField.TITLE_ONLY,
                    )
                val keywordRule =
                    CategoryRule.createKeywordRule(
                        name = "경제 키워드 분류",
                        themeId = 1,
                        priority = 10,
                        keywords = listOf("GDP", "경제성장"),
                    )
                val contentRule =
                    CategoryRule.createKeywordRule(
                        name = "경제 본문 확장 키워드",
                        themeId = 1,
                        priority = 30,
                        keywords = listOf("경기동행지수"),
                        matchField = MatchField.CONTENT_ONLY,
                    )

                val rules =
                    listOf(sourceRule, titleRule, keywordRule, contentRule)
                        .sortedBy { it.priority }

                // 한국경제(channelId=3)에서 수집된 기사
                val title = "GDP 성장률 3% 달성"
                val content = "경기동행지수 호조..."
                val channelId = 3L

                // 모든 규칙이 매칭되지만, 동일 themeId이므로 priority 3인 sourceRule이 대표
                rules[0].priority shouldBe 3
                rules[0].matches(title, content, channelId) shouldBe true
                rules[1].priority shouldBe 8
                rules[1].matches(title, content, channelId) shouldBe true
                rules[2].priority shouldBe 10
                rules[2].matches(title, content, channelId) shouldBe true
                rules[3].priority shouldBe 30
                rules[3].matches(title, content, channelId) shouldBe true
                // 실제 ClassifyArticleUseCase에서는 첫 매칭(priority 3)만 article_themes에 저장
            }
        }

        describe("Case 44: SOURCE_BASED 규칙 없는 소스의 기사") {
            it("조선일보(ID=5)는 SOURCE_BASED에 미포함 → SOURCE_BASED 미매칭, KEYWORD로 매칭") {
                val sourceRule =
                    CategoryRule.createSourceBasedRule(
                        name = "경제 전문 매체",
                        themeId = 1,
                        sourceIds = listOf(2, 3, 4, 10, 11, 13, 15, 17, 20),
                    )
                val keywordRule =
                    CategoryRule.createKeywordRule(
                        name = "암호화폐 제목 핵심",
                        themeId = 3,
                        keywords = listOf("비트코인", "이더리움"),
                        matchField = MatchField.TITLE_ONLY,
                    )

                val title = "비트코인 1억원 돌파"
                val channelId = 5L // 조선일보

                sourceRule.matches(title, "", channelId) shouldBe false // SOURCE 미매칭
                keywordRule.matches(title, "", channelId) shouldBe true // KEYWORD 매칭
            }
        }

        describe("Case 45: 다중 유형 규칙으로 다중 테마 매칭") {
            it("TechCrunch(IT) + OpenAI(AI) → IT + AI 2개 테마") {
                val sourceRule =
                    CategoryRule.createSourceBasedRule(
                        name = "IT/기술 전문 매체",
                        themeId = 5, // IT/기술
                        priority = 3,
                        sourceIds = listOf(9, 18, 19), // 전자신문, TechCrunch, The Verge
                    )
                val aiRule =
                    CategoryRule.createKeywordRule(
                        name = "AI 영문 키워드",
                        themeId = 10, // AI
                        priority = 12,
                        keywords = listOf("OpenAI", "ChatGPT", "GPT-4", "Claude"),
                        caseSensitive = true,
                    )

                val title = "OpenAI raises 6B in new funding round"
                val channelId = 18L // TechCrunch

                sourceRule.matches(title, "", channelId) shouldBe true // IT/기술 매칭
                aiRule.matches(title, "", channelId) shouldBe true // AI 매칭
            }
        }

        // ===== Edge Cases =====

        describe("Edge Case: 빈 키워드 목록") {
            it("빈 키워드 → OR 모드 매칭 실패") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "빈 키워드",
                        themeId = 1,
                        keywords = emptyList(),
                        matchMode = MatchMode.OR,
                    )
                rule.matches("아무 제목", "아무 본문", null) shouldBe false
            }

            it("빈 키워드 → AND 모드 매칭 성공 (all on empty = true)") {
                val rule =
                    CategoryRule.createKeywordRule(
                        name = "빈 키워드",
                        themeId = 1,
                        keywords = emptyList(),
                        matchMode = MatchMode.AND,
                    )
                // Kotlin List.all {} on empty list returns true
                rule.matches("아무 제목", "아무 본문", null) shouldBe true
            }
        }

        describe("Edge Case: 비활성 규칙") {
            it("isActive=false → matches() 항상 false") {
                val rule =
                    CategoryRule
                        .createKeywordRule(
                            name = "비활성",
                            themeId = 1,
                            keywords = listOf("경제"),
                        ).deactivate()

                rule.matches("경제 성장률 발표", "", null) shouldBe false
            }
        }

        describe("Edge Case: SOURCE_BASED에 null sourceId") {
            it("sourceId=null → 매칭 실패") {
                val rule =
                    CategoryRule.createSourceBasedRule(
                        name = "소스 기반",
                        themeId = 1,
                        sourceIds = listOf(1, 2, 3),
                    )
                rule.matches("제목", "본문", null) shouldBe false
            }
        }
    })
