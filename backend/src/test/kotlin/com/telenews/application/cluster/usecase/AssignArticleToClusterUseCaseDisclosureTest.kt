package com.telenews.application.cluster.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.ChannelStatus
import com.telenews.domain.channel.SourceType
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMember
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.cluster.ClusterStatus
import com.telenews.domain.embedding.ArticleEmbedding
import com.telenews.domain.embedding.ArticleEmbeddingRepository
import com.telenews.infrastructure.persistence.article.ArticleJpaRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.time.LocalDate

/**
 * AssignArticleToClusterUseCase — DISCLOSURE 클러스터링 회귀 방지 테스트.
 *
 * 배경: 2026-05-24 까지는 3단계 임베딩 폴백에 종목 가드가 없어,
 * 다른 회사의 같은 양식 공시(예: 5%+ 대량보유, 자사주, 정기보고서)가
 * 임베딩 유사도만으로 한 클러스터에 흡수되는 오염 버그가 있었음.
 *
 * 픽스: assignDisclosure 의 3단계 폴백 후보 풀을 filterClustersBySameStock 으로 한정.
 * 본 테스트는 그 회귀 방지 + 정상 흡수 경로 보존을 검증함.
 *
 * 참고: eval/2026-05-24-disclosure-clustering-improvement.md
 */
class AssignArticleToClusterUseCaseDisclosureTest :
    DescribeSpec({

        // --- 공통 fixture --------------------------------------------------------

        val DIM = 8 // 실제 1024 대신 짧게 — 코사인 유사도만 계산되므로 OK

        fun embedding(vararg values: Float): FloatArray = values

        /** 거의 동일한 임베딩 (코사인 ≈ 1.0) — 다른 회사 같은 양식 공시 시뮬레이션 */
        fun nearlyIdenticalEmbedding(seed: Float): FloatArray = FloatArray(DIM) { i -> 1.0f + seed * 0.001f * (i + 1) }

        fun trustedChannel(id: Long = 100L): Channel =
            Channel(
                id = id,
                name = "DART",
                username = null,
                description = null,
                status = ChannelStatus.ACTIVE,
                sourceType = SourceType.DART,
                websiteUrl = "https://opendart.fss.or.kr",
            )

        fun disclosureArticle(
            id: Long,
            channelId: Long = 100L,
            title: String = "[테스트] 주식등의대량보유상황보고서",
            category: ArticleCategory = ArticleCategory.DISCLOSURE,
            importance: Double = 0.7,
        ): Article =
            Article(
                id = id,
                channelId = channelId,
                sourceType = SourceType.DART,
                contentType = ContentType.DISCLOSURE,
                title = title,
                summary = "공시 요약",
                originalContent = "공시 원문",
                category = category,
                importanceScore = importance,
            )

        fun detail(
            articleId: Long,
            stockCode: String?,
            disclosureType: String?,
            filingDate: LocalDate? = LocalDate.of(2026, 5, 24),
        ): DisclosureDetail =
            DisclosureDetail.create(
                articleId = articleId,
                dartRceptNo = "RCEPT_$articleId",
                stockCode = stockCode,
                disclosureType = disclosureType,
                filingDate = filingDate,
            )

        fun existingCluster(
            id: Long,
            representativeArticleId: Long,
            centroid: FloatArray,
            category: ArticleCategory = ArticleCategory.DISCLOSURE,
        ): ArticleCluster =
            ArticleCluster(
                id = id,
                representativeArticleId = representativeArticleId,
                contentType = ContentType.DISCLOSURE,
                category = category,
                label = "기존 클러스터 #$id",
                centroid = centroid,
                dimensions = centroid.size,
                memberCount = 1,
                sourceCount = 1,
                avgImportance = 0.7,
                hasTrustedSource = true,
                status = ClusterStatus.PENDING_REVIEW,
                trendingScore = 0.5,
                firstSeenAt = Instant.now().minusSeconds(3600),
                lastUpdatedAt = Instant.now().minusSeconds(600),
            )

        // --- 매번 새 mocks ------------------------------------------------------

        fun newUseCase(): Triple<AssignArticleToClusterUseCase, Mocks, Long> {
            val mocks =
                Mocks(
                    articleRepository = mockk(relaxed = true),
                    articleJpaRepository = mockk(relaxed = true),
                    embeddingRepository = mockk(relaxed = true),
                    clusterRepository = mockk(relaxed = true),
                    memberRepository = mockk(relaxed = true),
                    channelRepository = mockk(relaxed = true),
                    disclosureDetailRepository = mockk(relaxed = true),
                )
            // 기본: 신뢰 채널 반환 + 기존 멤버 없음 (= 미할당 기사)
            every { mocks.channelRepository.findById(any()) } returns trustedChannel()
            every { mocks.memberRepository.findByArticleId(any()) } returns null
            every { mocks.clusterRepository.save(any()) } answers { firstArg<ArticleCluster>().copy(id = 9999L) }
            every { mocks.memberRepository.save(any()) } answers { firstArg() }

            val useCase =
                AssignArticleToClusterUseCase(
                    articleRepository = mocks.articleRepository,
                    articleJpaRepository = mocks.articleJpaRepository,
                    embeddingRepository = mocks.embeddingRepository,
                    clusterRepository = mocks.clusterRepository,
                    memberRepository = mocks.memberRepository,
                    channelRepository = mocks.channelRepository,
                    disclosureDetailRepository = mocks.disclosureDetailRepository,
                    similarityThreshold = 0.62,
                    disclosureSimilarityThreshold = 0.78,
                    windowHours = 12L,
                    candidateWindowHours = 168L,
                    disclosureCorrectionWindowDays = 7L,
                    trustedSourcesRaw = listOf("DART"),
                )
            return Triple(useCase, mocks, 1L)
        }

        // ============================================================
        // 핵심 회귀 방지 — 다른 종목 오염 차단
        // ============================================================
        describe("3단계 임베딩 폴백 — same-stock 가드 (P0-1 회귀 방지)") {

            it("다른 종목 같은 양식 공시는 임베딩이 거의 동일해도 별도 클러스터로 생성된다") {
                val (useCase, mocks, _) = newUseCase()

                // 기존 클러스터: 삼성전자 (005930) 대량보유 보고서
                val existingArticleId = 100L
                val existingCentroid = nearlyIdenticalEmbedding(seed = 1.0f)
                val existing = existingCluster(id = 1L, representativeArticleId = existingArticleId, centroid = existingCentroid)

                // 신규 공시: SK하이닉스 (000660) — 종목코드만 다르고 양식은 동일
                val newArticleId = 200L
                val newArticle = disclosureArticle(id = newArticleId, title = "[SK하이닉스] 주식등의대량보유상황보고서")
                val newEmbedding = nearlyIdenticalEmbedding(seed = 1.0001f) // 코사인 ≈ 1.0

                every { mocks.articleRepository.findById(newArticleId) } returns newArticle
                every { mocks.embeddingRepository.findByArticleId(newArticleId) } returns
                    ArticleEmbedding(newArticleId, newEmbedding, "bge-m3")
                every { mocks.disclosureDetailRepository.findByArticleId(newArticleId) } returns
                    detail(
                        articleId = newArticleId,
                        stockCode = "000660", // ← 신규 공시 종목
                        disclosureType = "지분공시",
                    )
                every { mocks.clusterRepository.findActiveClusters(ContentType.DISCLOSURE, any()) } returns listOf(existing)
                // 기존 클러스터 대표 공시는 다른 종목 (005930)
                every { mocks.disclosureDetailRepository.findByArticleIds(any()) } returns
                    listOf(
                        detail(articleId = existingArticleId, stockCode = "005930", disclosureType = "지분공시"),
                    )

                val outcome = useCase.assignArticle(newArticleId)

                // 핵심 검증: same-stock 가드가 작동해 기존 클러스터로 흡수되지 않아야 함
                outcome.shouldBeInstanceOf<AssignArticleToClusterUseCase.AssignmentOutcome.CreatedNew>()
                verify(exactly = 1) { mocks.clusterRepository.save(match { it.id == null }) } // 새 클러스터 저장
            }
        }

        // ============================================================
        // 2단계 룰 — 같은 종목 + 같은 유형 흡수 (정상 경로 보존)
        // ============================================================
        describe("2단계 same-stock + same-type 룰") {

            it("같은 종목·같은 유형 공시는 임베딩 유사도와 무관하게 흡수된다") {
                val (useCase, mocks, _) = newUseCase()

                val existingArticleId = 300L
                val existing =
                    existingCluster(
                        id = 2L,
                        representativeArticleId = existingArticleId,
                        centroid = embedding(0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f),
                    )

                val newArticleId = 301L
                val newArticle = disclosureArticle(id = newArticleId, title = "[삼성전자] 자기주식 처분")
                val newEmbedding = embedding(0.9f, 0.9f, 0.9f, 0.9f, 0.9f, 0.9f, 0.9f, 0.9f) // 매우 다른 벡터지만 룰이 우선

                every { mocks.articleRepository.findById(newArticleId) } returns newArticle
                every { mocks.embeddingRepository.findByArticleId(newArticleId) } returns
                    ArticleEmbedding(newArticleId, newEmbedding, "bge-m3")
                every { mocks.disclosureDetailRepository.findByArticleId(newArticleId) } returns
                    detail(
                        articleId = newArticleId,
                        stockCode = "005930",
                        disclosureType = "자기주식 처분",
                    )
                every { mocks.clusterRepository.findActiveClusters(ContentType.DISCLOSURE, any()) } returns listOf(existing)
                every { mocks.disclosureDetailRepository.findByArticleIds(any()) } returns
                    listOf(
                        detail(articleId = existingArticleId, stockCode = "005930", disclosureType = "자기주식 처분"),
                    )

                val outcome = useCase.assignArticle(newArticleId)

                outcome.shouldBeInstanceOf<AssignArticleToClusterUseCase.AssignmentOutcome.Absorbed>().also {
                    it.clusterId shouldBe 2L
                }
            }
        }

        // ============================================================
        // 1단계 — 정정공시 강제 흡수
        // ============================================================
        describe("1단계 정정공시 흡수") {

            it("정정공시는 같은 종목 7일 내 비정정 원본 클러스터에 강제 흡수된다") {
                val (useCase, mocks, _) = newUseCase()

                val originalArticleId = 400L
                val originalCluster =
                    existingCluster(
                        id = 3L,
                        representativeArticleId = originalArticleId,
                        centroid = embedding(0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f),
                    )

                val correctionArticleId = 401L
                val correctionArticle = disclosureArticle(id = correctionArticleId, title = "[삼성전자] [정정] 자기주식 처분")
                val correctionEmbedding = embedding(0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f)

                every { mocks.articleRepository.findById(correctionArticleId) } returns correctionArticle
                every { mocks.embeddingRepository.findByArticleId(correctionArticleId) } returns
                    ArticleEmbedding(correctionArticleId, correctionEmbedding, "bge-m3")
                every { mocks.disclosureDetailRepository.findByArticleId(correctionArticleId) } returns
                    detail(
                        articleId = correctionArticleId,
                        stockCode = "005930",
                        disclosureType = "정정공시",
                        filingDate = LocalDate.of(2026, 5, 24),
                    )
                // 같은 종목 7일 윈도우 내 원본 공시 1건
                every {
                    mocks.disclosureDetailRepository.findByStockCodeAndFilingDateBetween("005930", any(), any())
                } returns
                    listOf(
                        detail(
                            articleId = originalArticleId,
                            stockCode = "005930",
                            disclosureType = "자기주식 처분",
                            filingDate = LocalDate.of(2026, 5, 22),
                        ),
                    )
                every { mocks.memberRepository.findByArticleId(originalArticleId) } returns
                    ClusterMember(
                        id = 1L,
                        clusterId = 3L,
                        articleId = originalArticleId,
                        similarity = 1.0,
                        isRepresentative = true,
                    )
                every { mocks.clusterRepository.findById(3L) } returns originalCluster

                val outcome = useCase.assignArticle(correctionArticleId)

                outcome.shouldBeInstanceOf<AssignArticleToClusterUseCase.AssignmentOutcome.Absorbed>().also {
                    it.clusterId shouldBe 3L
                    it.similarity shouldBe 1.0 // 정정공시는 강제 1.0
                }
            }
        }

        // ============================================================
        // stockCode null — 안전한 신규 생성
        // ============================================================
        describe("stockCode null 처리") {

            it("종목코드 없는 공시는 다른 클러스터로 흡수되지 않고 안전하게 신규 생성된다") {
                val (useCase, mocks, _) = newUseCase()

                val existingArticleId = 500L
                val existing =
                    existingCluster(
                        id = 4L,
                        representativeArticleId = existingArticleId,
                        centroid = nearlyIdenticalEmbedding(seed = 2.0f),
                    )

                val newArticleId = 501L
                val newArticle = disclosureArticle(id = newArticleId, title = "[비상장사] 주요사항보고")
                val newEmbedding = nearlyIdenticalEmbedding(seed = 2.0001f) // 코사인 ≈ 1.0

                every { mocks.articleRepository.findById(newArticleId) } returns newArticle
                every { mocks.embeddingRepository.findByArticleId(newArticleId) } returns
                    ArticleEmbedding(newArticleId, newEmbedding, "bge-m3")
                every { mocks.disclosureDetailRepository.findByArticleId(newArticleId) } returns
                    detail(
                        articleId = newArticleId,
                        stockCode = "", // 종목코드 없음 (비상장사)
                        disclosureType = "주요사항",
                    )
                every { mocks.clusterRepository.findActiveClusters(ContentType.DISCLOSURE, any()) } returns listOf(existing)
                every { mocks.disclosureDetailRepository.findByArticleIds(any()) } returns
                    listOf(
                        detail(articleId = existingArticleId, stockCode = "005930", disclosureType = "주요사항"),
                    )

                val outcome = useCase.assignArticle(newArticleId)

                outcome.shouldBeInstanceOf<AssignArticleToClusterUseCase.AssignmentOutcome.CreatedNew>()
            }
        }

        // ============================================================
        // 3단계 — 같은 종목, 다른 유형, 임베딩 유사도 ≥ 0.78 → 정상 흡수
        // ============================================================
        describe("3단계 임베딩 폴백 — same-stock 한정 후에도 정상 동작") {

            it("같은 종목 + 다른 유형이라도 임베딩 유사도가 0.78 이상이면 흡수된다") {
                val (useCase, mocks, _) = newUseCase()

                val existingArticleId = 600L
                val centroidVec = embedding(1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f)
                val existing =
                    existingCluster(
                        id = 5L,
                        representativeArticleId = existingArticleId,
                        centroid = centroidVec,
                    )

                val newArticleId = 601L
                val newArticle = disclosureArticle(id = newArticleId, title = "[삼성전자] 관련 주요사항")
                // 거의 동일 방향 → 코사인 ≈ 1.0 (threshold 0.78 통과)
                val newEmbedding = embedding(1.0f, 0.99f, 1.0f, 0.99f, 1.0f, 0.99f, 1.0f, 0.99f)

                every { mocks.articleRepository.findById(newArticleId) } returns newArticle
                every { mocks.embeddingRepository.findByArticleId(newArticleId) } returns
                    ArticleEmbedding(newArticleId, newEmbedding, "bge-m3")
                every { mocks.disclosureDetailRepository.findByArticleId(newArticleId) } returns
                    detail(
                        articleId = newArticleId,
                        stockCode = "005930",
                        disclosureType = "기타사항", // ← 2단계 룰은 매칭 안 됨
                    )
                every { mocks.clusterRepository.findActiveClusters(ContentType.DISCLOSURE, any()) } returns listOf(existing)
                // 기존 클러스터 대표는 같은 종목 + 다른 유형 → 2단계 룰 미매칭, 3단계 폴백으로
                every { mocks.disclosureDetailRepository.findByArticleIds(any()) } returns
                    listOf(
                        detail(articleId = existingArticleId, stockCode = "005930", disclosureType = "주요사항"),
                    )

                val outcome = useCase.assignArticle(newArticleId)

                outcome.shouldBeInstanceOf<AssignArticleToClusterUseCase.AssignmentOutcome.Absorbed>().also {
                    it.clusterId shouldBe 5L
                }
            }
        }
    })

/** 테스트 내 mock 핸들 묶음 (top-level private — 람다에서 안전하게 참조) */
private data class Mocks(
    val articleRepository: ArticleRepository,
    val articleJpaRepository: ArticleJpaRepository,
    val embeddingRepository: ArticleEmbeddingRepository,
    val clusterRepository: ArticleClusterRepository,
    val memberRepository: ClusterMemberRepository,
    val channelRepository: ChannelRepository,
    val disclosureDetailRepository: DisclosureDetailRepository,
)
