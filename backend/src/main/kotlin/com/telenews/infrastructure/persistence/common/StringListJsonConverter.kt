package com.telenews.infrastructure.persistence.common

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter

/**
 * `List<String>` ↔ JSON 문자열 변환기.
 *
 * DB_CLEAN_ARCH_AUDIT.md §3.4 — 수동 쉼표 split 방식은 쉼표/따옴표 포함 키워드를 손상시키므로
 * Jackson 기반 안전 직렬화로 교체.
 *
 * 사용 예:
 * ```
 * @Convert(converter = StringListJsonConverter::class)
 * @Column(name = "keywords", columnDefinition = "JSON")
 * var keywords: List<String> = emptyList()
 * ```
 */
@Converter
class StringListJsonConverter : AttributeConverter<List<String>, String> {

    override fun convertToDatabaseColumn(attribute: List<String>?): String =
        try {
            MAPPER.writeValueAsString(attribute ?: emptyList<String>())
        } catch (_: Exception) {
            "[]"
        }

    override fun convertToEntityAttribute(dbData: String?): List<String> {
        if (dbData.isNullOrBlank()) return emptyList()
        return try {
            MAPPER.readValue(dbData, LIST_TYPE)
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private val MAPPER = jacksonObjectMapper()
        private val LIST_TYPE = object : TypeReference<List<String>>() {}
    }
}
