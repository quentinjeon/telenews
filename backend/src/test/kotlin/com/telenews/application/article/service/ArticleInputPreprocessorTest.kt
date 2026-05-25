package com.telenews.application.article.service

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain

class ArticleInputPreprocessorTest :
    DescribeSpec({

        describe("stripHtml") {
            it("HTML 태그를 모두 제거한다") {
                val input = "<p>안녕<strong>하세요</strong></p><br><a href='x'>링크</a>"
                ArticleInputPreprocessor.stripHtml(input) shouldBe "안녕하세요 링크"
            }

            it("HTML이 없으면 그대로 반환한다") {
                ArticleInputPreprocessor.stripHtml("일반 텍스트입니다") shouldBe "일반 텍스트입니다"
            }

            it("빈 문자열은 빈 문자열을 반환한다") {
                ArticleInputPreprocessor.stripHtml("") shouldBe ""
            }
        }

        describe("removeBoilerplate") {
            it("'홍길동 기자 = ' 패턴을 제거한다") {
                val input = "서울 = 김철수 기자 = 삼성전자가 신제품을 발표했다."
                val output = ArticleInputPreprocessor.removeBoilerplate(input)
                output shouldNotContain "기자 ="
                output shouldContain "삼성전자가 신제품을 발표했다"
            }

            it("Copyright/무단전재/재배포 금지 푸터를 제거한다") {
                val input = "본문 내용. Copyright ⓒ 한국일보. 무단 전재 및 재배포 금지."
                val output = ArticleInputPreprocessor.removeBoilerplate(input)
                output shouldNotContain "Copyright"
                output shouldNotContain "무단"
                output shouldContain "본문 내용"
            }

            it("공유하기/구독하기 같은 CTA 문구를 제거한다") {
                val input = "기사 본문입니다. 공유하기 구독하기"
                val output = ArticleInputPreprocessor.removeBoilerplate(input)
                output shouldNotContain "공유하기"
                output shouldNotContain "구독하기"
            }

            it("'▶...기사 더보기' 링크 텍스트를 제거한다") {
                val input = "본문. ▶ 관련 기사 더보기"
                val output = ArticleInputPreprocessor.removeBoilerplate(input)
                output shouldNotContain "더보기"
            }
        }

        describe("normalizeWhitespace") {
            it("연속 줄바꿈을 두 줄로 축약한다") {
                val input = "줄1\n\n\n\n\n줄2"
                ArticleInputPreprocessor.normalizeWhitespace(input) shouldBe "줄1\n\n줄2"
            }

            it("연속 공백을 하나로 축약한다") {
                val input = "단어1     단어2\t\t단어3"
                ArticleInputPreprocessor.normalizeWhitespace(input) shouldBe "단어1 단어2 단어3"
            }

            it("zero-width 문자를 제거한다") {
                val input = "삼성​전자‌ 발표"
                ArticleInputPreprocessor.normalizeWhitespace(input) shouldBe "삼성전자 발표"
            }
        }

        describe("smartTruncate") {
            it("max 이하면 그대로 반환한다") {
                val input = "짧은 본문입니다."
                ArticleInputPreprocessor.smartTruncate(input, 100) shouldBe input
            }

            it("초과시 앞부분 + 중략 + 마지막 단락을 결합한다") {
                val head = "첫 문단입니다. ".repeat(50) // ~700자
                val mid = "중간 문단입니다. ".repeat(100) // ~1500자
                val tail = "마지막 단락의 종합 결론입니다."
                val input = head + mid + tail
                val output = ArticleInputPreprocessor.smartTruncate(input, 1_000)
                output.length shouldBeLessThanOrEqualTo 1_000
                output shouldContain "첫 문단"
                output shouldContain "중략"
            }

            it("max가 매우 작으면 단순 자른다") {
                val input = "긴 문장. ".repeat(100)
                val output = ArticleInputPreprocessor.smartTruncate(input, 50)
                output.length shouldBeLessThanOrEqualTo 50
            }
        }

        describe("preprocess (통합)") {
            it("실제 RSS HTML + 기자 = + Copyright이 섞인 입력을 정제한다") {
                val title = "삼성전자 HBM 양산"
                val content =
                    """
                    <p>서울 = 김철수 기자 = <strong>삼성전자</strong>가 30일 HBM3E 양산을 시작했다고 발표했다.</p>
                    <p>이번 양산은 엔비디아 공급용으로, 메모리 시장 회복 신호로 해석된다.</p>
                    <br><br>
                    공유하기 구독하기
                    Copyright ⓒ 연합뉴스. 무단 전재 및 재배포 금지.
                    """.trimIndent()

                val output = ArticleInputPreprocessor.preprocess(title, content, 4_000)

                output shouldContain "삼성전자 HBM 양산"
                output shouldContain "HBM3E 양산을 시작"
                output shouldContain "엔비디아"
                output shouldNotContain "<p>"
                output shouldNotContain "기자 ="
                output shouldNotContain "Copyright"
                output shouldNotContain "공유하기"
            }

            it("제목이 비어있으면 본문만 반환한다") {
                val output = ArticleInputPreprocessor.preprocess("", "본문만 있는 케이스", 100)
                output shouldBe "본문만 있는 케이스"
            }

            it("max 한도 안에 맞춘다") {
                val title = "제목"
                val content = "본문 ".repeat(2_000)
                val output = ArticleInputPreprocessor.preprocess(title, content, 1_000)
                output.length shouldBeLessThanOrEqualTo 1_000
                output shouldContain "제목"
            }
        }
    })
