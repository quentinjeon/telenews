package com.telenews.domain

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.Sentiment
import com.telenews.domain.common.DomainException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

/**
 * Article 도메인 엔티티 단위 테스트
 */
class ArticleTest :
    DescribeSpec({

        describe("Article") {

            context("createDraft 팩토리 메서드") {
                it("초안 아티클을 생성한다") {
                    val draft =
                        Article.createDraft(
                            rawMessageId = 1,
                            channelId = 2,
                            originalContent = "텔레그램에서 수집한 원본 메시지 내용",
                        )

                    draft.rawMessageId shouldBe 1
                    draft.channelId shouldBe 2
                    draft.title shouldBe ""
                    draft.summary shouldBe ""
                    draft.status shouldBe ArticleStatus.DRAFT
                    draft.publishedAt shouldBe null
                }
            }

            context("applySummary") {
                it("AI 요약 결과를 적용하면 상태가 SUMMARIZED로 변경된다") {
                    val draft = Article.createDraft(1, 2, "원본 내용")

                    val summarized =
                        draft.applySummary(
                            title = "비트코인 사상 최고가 경신",
                            summary = "비트코인이 10만 달러를 돌파했습니다.",
                            keywords = listOf("비트코인", "암호화폐", "최고가"),
                            category = ArticleCategory.CRYPTO,
                            importanceScore = 0.85,
                            sentiment = Sentiment.POSITIVE,
                        )

                    summarized.title shouldBe "비트코인 사상 최고가 경신"
                    summarized.summary shouldBe "비트코인이 10만 달러를 돌파했습니다."
                    summarized.keywords shouldBe listOf("비트코인", "암호화폐", "최고가")
                    summarized.category shouldBe ArticleCategory.CRYPTO
                    summarized.importanceScore shouldBe 0.85
                    summarized.sentiment shouldBe Sentiment.POSITIVE
                    summarized.status shouldBe ArticleStatus.SUMMARIZED
                }

                it("importanceScore가 0~1 범위로 제한된다") {
                    val draft = Article.createDraft(1, 2, "원본")

                    val result =
                        draft.applySummary(
                            title = "제목",
                            summary = "요약",
                            keywords = emptyList(),
                            category = ArticleCategory.OTHERS,
                            importanceScore = 1.5, // 범위 초과
                            sentiment = Sentiment.NEUTRAL,
                        )

                    result.importanceScore shouldBe 1.0
                }
            }

            context("publish") {
                it("SUMMARIZED 상태에서 발행할 수 있다") {
                    val draft = Article.createDraft(1, 2, "원본")
                    val summarized =
                        draft.applySummary(
                            "제목",
                            "요약",
                            emptyList(),
                            ArticleCategory.ECONOMY,
                            0.5,
                            Sentiment.NEUTRAL,
                        )

                    val published = summarized.publish()

                    published.status shouldBe ArticleStatus.PUBLISHED
                    published.publishedAt shouldNotBe null
                }

                it("이미 PUBLISHED 상태면 예외를 던진다") {
                    val draft = Article.createDraft(1, 2, "원본")
                    val summarized =
                        draft.applySummary(
                            "제목",
                            "요약",
                            emptyList(),
                            ArticleCategory.ECONOMY,
                            0.5,
                            Sentiment.NEUTRAL,
                        )
                    val published = summarized.publish()

                    shouldThrow<DomainException.ArticleAlreadyPublished> {
                        published.publish()
                    }
                }

                it("DRAFT 상태에서 바로 발행할 수 있다") {
                    val draft = Article.createDraft(1, 2, "원본")
                    val published = draft.publish()

                    published.status shouldBe ArticleStatus.PUBLISHED
                    published.publishedAt shouldNotBe null
                }
            }

            context("isHighImportance") {
                it("importanceScore가 0.7 이상이면 높은 중요도") {
                    val article =
                        Article.createDraft(1, 2, "원본").applySummary(
                            "제목",
                            "요약",
                            emptyList(),
                            ArticleCategory.ECONOMY,
                            0.8,
                            Sentiment.POSITIVE,
                        )
                    article.isHighImportance() shouldBe true
                }

                it("importanceScore가 0.7 미만이면 낮은 중요도") {
                    val article =
                        Article.createDraft(1, 2, "원본").applySummary(
                            "제목",
                            "요약",
                            emptyList(),
                            ArticleCategory.ECONOMY,
                            0.3,
                            Sentiment.NEUTRAL,
                        )
                    article.isHighImportance() shouldBe false
                }
            }

            context("archive") {
                it("아티클을 보관 처리한다") {
                    val draft = Article.createDraft(1, 2, "원본")
                    val archived = draft.archive()
                    archived.status shouldBe ArticleStatus.ARCHIVED
                }
            }
        }
    })
