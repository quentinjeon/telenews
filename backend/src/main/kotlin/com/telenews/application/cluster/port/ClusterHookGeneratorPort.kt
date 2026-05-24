package com.telenews.application.cluster.port

/**
 * 클러스터 헤드라인 훅 생성 포트 (Layer 1.5)
 *
 * - 입력: 클러스터 멤버 기사 N건의 (제목 + 요약 + 중요도)
 * - 출력: 한국어 12~30자 임팩트 헤드라인 (실패 시 null)
 */
interface ClusterHookGeneratorPort {

    /**
     * 헤드라인 훅 생성
     *
     * @param members 중요도 내림차순으로 정렬된 멤버 입력
     * @return GenerationResult — hook이 null이면 생성 실패 (백오프 후 재시도)
     */
    suspend fun generate(members: List<HookInput>): GenerationResult

    data class HookInput(
        val title: String,
        val summary: String,
        val importance: Double,
    )

    data class GenerationResult(
        val hook: String?,
        val model: String?,
    )
}
