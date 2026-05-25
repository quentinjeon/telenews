package com.telenews.application.content

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.Sentiment
import com.telenews.domain.channel.SourceType
import com.telenews.domain.content.ContentJobSource
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.time.Instant

class ArticleSourceExcerptSupportTest :
    BehaviorSpec({

        fun sampleArticle(
            originalContent: String,
            summary: String = "요약문",
        ) = Article(
            id = 1L,
            channelId = 1L,
            sourceType = SourceType.NEWS_OUTLET,
            contentType = ContentType.NEWS,
            title = "테스트 제목",
            summary = summary,
            originalContent = originalContent,
            status = ArticleStatus.SUMMARIZED,
            category = ArticleCategory.ECONOMY,
            sentiment = Sentiment.NEUTRAL,
        )

        Given("originalContent 가 있을 때") {
            val excerpt =
                ArticleSourceExcerptSupport.resolveExcerpt(
                    sampleArticle("<p>본문 <b>내용</b> 입니다.</p>"),
                )
            Then("HTML 이 제거되고 발췌된다") {
                excerpt shouldContain "본문"
                excerpt shouldContain "내용"
                excerpt.contains("<") shouldBe false
            }
        }

        Given("originalContent 가 비어 summary 만 있을 때") {
            val excerpt =
                ArticleSourceExcerptSupport.resolveExcerpt(
                    sampleArticle("", summary = "요약만 존재"),
                )
            Then("summary 를 사용한다") {
                excerpt shouldBe "요약만 존재"
            }
        }

        Given("소스 스냅샷에 원문 발췌가 있을 때") {
            val sources =
                listOf(
                    ContentJobSource(
                        jobId = 1L,
                        articleId = 10L,
                        articleTitle = "기사A",
                        articleSummary = "요약A",
                        articleOriginalExcerpt = "원문 A 내용",
                        articleContentType = "NEWS",
                        articleCategory = "ECONOMY",
                        articleImportance = 0.8,
                        articleSentiment = "NEUTRAL",
                        articlePublishedAt = Instant.now(),
                        priorityRank = 1,
                    ),
                )
            val block = buildString { ArticleSourceExcerptSupport.appendExcerptsBlock(this, sources) }
            Then("참고 원문 블록이 생성된다") {
                block shouldContain "【참고 원문 발췌】"
                block shouldContain "원문 A 내용"
            }
        }
    })
