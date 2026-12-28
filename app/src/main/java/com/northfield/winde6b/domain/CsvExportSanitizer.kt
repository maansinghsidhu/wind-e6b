package com.northfield.winde6b.domain

object CsvExportSanitizer {

    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_IMPORT_LEGS = 250

    private val DANGEROUS_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun escapeCsvCell(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw[0] in DANGEROUS_PREFIXES) {
            "'$raw"
        } else {
            raw
        }
        val needsQuotes = neutralized.contains(',') ||
            neutralized.contains('"') ||
            neutralized.contains('\n') ||
            neutralized.contains('\r')
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    fun formatCsvRow(cells: List<String>): String = cells.joinToString(",") { escapeCsvCell(it) }

    fun validateImportBytes(bytes: ByteArray): Result<String> {
        if (bytes.size > MAX_IMPORT_BYTES) {
            return Result.failure(IllegalArgumentException("Import file exceeds 2 MB safety limit"))
        }
        return Result.success(bytes.toString(Charsets.UTF_8))
    }
}
