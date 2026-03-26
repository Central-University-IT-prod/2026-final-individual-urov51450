package com.example.lean.data.export

import com.example.lean.data.serializer.ApplicationSerializer
import com.example.lean.domain.model.Currency
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.model.LoanApplication
import com.example.lean.domain.model.LoanType
import com.example.lean.domain.model.MoneyValue
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream

class ImportExportService(private val serializer: ApplicationSerializer = ApplicationSerializer()) {
    fun importJson(stream: InputStream): List<LoanApplication> {
        val text = stream.bufferedReader().use { it.readText() }
        return runCatching { serializer.listFromJson(JSONArray(text)) }.getOrDefault(emptyList())
    }

    fun exportJson(applications: List<LoanApplication>, stream: OutputStream) {
        val json = serializer.listToJson(applications).toString()
        stream.write(json.toByteArray())
        stream.flush()
    }

    fun importCsv(stream: InputStream): List<LoanApplication> {
        val reader = BufferedReader(InputStreamReader(stream))
        val result = mutableListOf<LoanApplication>()
        val header = reader.readLine() ?: return emptyList()
        if (!header.startsWith("id,")) return emptyList()
        reader.lineSequence().forEach { line ->
            if (line.isBlank()) return@forEach
            val columns = parseCsvLine(line)
            if (columns.size < 6) return@forEach
            val id = columns[0]
            val type = LoanType.fromCode(columns[1])
            val createdAt = columns[2].toLongOrNull() ?: System.currentTimeMillis()
            val updatedAt = columns[3].toLongOrNull() ?: createdAt
            val fields = parseFields(columns[4])
            val money = parseMoney(columns[5])
            result.add(
                LoanApplication(
                    id = id,
                    type = type,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                    fieldValues = fields,
                    moneyValues = money
                )
            )
        }
        return result
    }

    fun exportCsv(applications: List<LoanApplication>, stream: OutputStream) {
        val sb = StringBuilder()
        sb.append("id,type,createdAt,updatedAt,fields,money\n")
        applications.forEach { app ->
            val fields = app.fieldValues.entries.joinToString("|") { "${it.key.name}=${escape(it.value)}" }
            val money = app.moneyValues.entries.joinToString("|") { "${it.key.name}=${it.value.amount}:${it.value.currency.code}" }
            val row = listOf(
                app.id,
                app.type.name,
                app.createdAt.toString(),
                app.updatedAt.toString(),
                fields,
                money
            ).joinToString(",") { escapeCsv(it) }
            sb.append(row).append("\n")
        }
        stream.write(sb.toString().toByteArray())
        stream.flush()
    }

    private fun parseFields(value: String): Map<FieldId, String> {
        if (value.isBlank()) return emptyMap()
        return value.split("|").mapNotNull { pair ->
            val parts = pair.split("=", limit = 2)
            if (parts.size != 2) return@mapNotNull null
            val fieldId = runCatching { FieldId.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            fieldId to unescape(parts[1])
        }.toMap()
    }

    private fun parseMoney(value: String): Map<FieldId, MoneyValue> {
        if (value.isBlank()) return emptyMap()
        return value.split("|").mapNotNull { pair ->
            val parts = pair.split("=", limit = 2)
            if (parts.size != 2) return@mapNotNull null
            val fieldId = runCatching { FieldId.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val moneyParts = parts[1].split(":")
            if (moneyParts.size != 2) return@mapNotNull null
            val amount = moneyParts[0].toDoubleOrNull() ?: return@mapNotNull null
            val currency = Currency.fromCode(moneyParts[1])
            fieldId to MoneyValue(amount, currency)
        }.toMap()
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun escape(value: String): String = value.replace("|", "\\|").replace("=", "\\=")

    private fun unescape(value: String): String = value.replace("\\|", "|").replace("\\=", "=")

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\n") || value.contains('"')
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }
}
