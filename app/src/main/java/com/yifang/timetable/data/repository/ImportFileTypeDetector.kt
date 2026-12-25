package com.yifang.timetable.data.repository

import java.util.Locale

enum class ImportFileKind {
    IMAGE,
    CSV,
    EXCEL_XLSX,
    EXCEL_XLS,
    UNKNOWN,
}

/**
 * 文件类型仅依据文件名扩展名与文件头判断，不依赖系统返回的 MIME。
 */
object ImportFileTypeDetector {
    fun detect(displayName: String?, header: ByteArray): ImportFileKind {
        if (isPng(header) || isJpeg(header) || isGif(header) || isWebp(header) || isHeic(header) || isBmp(header)) {
            return ImportFileKind.IMAGE
        }
        if (isZip(header)) {
            return ImportFileKind.EXCEL_XLSX
        }
        if (isOle(header)) {
            return ImportFileKind.EXCEL_XLS
        }

        val extension = displayName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.trim()
            ?.lowercase(Locale.ROOT)
            .orEmpty()

        when (extension) {
            "png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "heif" -> return ImportFileKind.IMAGE
            "csv", "tsv" -> return ImportFileKind.CSV
            "xlsx" -> return ImportFileKind.EXCEL_XLSX
            "xls" -> return ImportFileKind.EXCEL_XLS
        }
        if (looksLikePlainTextTable(header)) {
            return ImportFileKind.CSV
        }
        return ImportFileKind.UNKNOWN
    }

    private fun isPng(header: ByteArray): Boolean =
        header.matchesPrefix(0x89, 0x50, 0x4E, 0x47)

    private fun isJpeg(header: ByteArray): Boolean =
        header.matchesPrefix(0xFF, 0xD8, 0xFF)

    private fun isGif(header: ByteArray): Boolean =
        header.matchesPrefix(0x47, 0x49, 0x46, 0x38)

    private fun isWebp(header: ByteArray): Boolean =
        header.size >= 12 &&
            header.matchesPrefix(0x52, 0x49, 0x46, 0x46) &&
            header[8].toInt() == 0x57 &&
            header[9].toInt() == 0x45 &&
            header[10].toInt() == 0x42 &&
            header[11].toInt() == 0x50

    private fun isHeic(header: ByteArray): Boolean =
        header.size >= 12 &&
            header[4].toInt() == 0x66 &&
            header[5].toInt() == 0x74 &&
            header[6].toInt() == 0x79 &&
            header[7].toInt() == 0x70

    private fun isBmp(header: ByteArray): Boolean =
        header.matchesPrefix(0x42, 0x4D)

    private fun isZip(header: ByteArray): Boolean =
        header.matchesPrefix(0x50, 0x4B, 0x03, 0x04) ||
            header.matchesPrefix(0x50, 0x4B, 0x05, 0x06) ||
            header.matchesPrefix(0x50, 0x4B, 0x07, 0x08)

    private fun isOle(header: ByteArray): Boolean =
        header.matchesPrefix(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)

    private fun looksLikePlainTextTable(header: ByteArray): Boolean {
        if (header.isEmpty() || header.any { it == 0.toByte() }) return false
        val unsigned = header.map { it.toInt() and 0xFF }
        val hasDelimiter = unsigned.any { it == ','.code || it == '\t'.code || it == ';'.code }
        if (!hasDelimiter) return false
        val printableCount = unsigned.count { value ->
            value == '\n'.code || value == '\r'.code || value == '\t'.code || value >= 0x20
        }
        return printableCount >= header.size * 3 / 4
    }

    private fun ByteArray.matchesPrefix(vararg expected: Int): Boolean {
        if (size < expected.size) return false
        return expected.indices.all { index -> (this[index].toInt() and 0xFF) == expected[index] }
    }
}