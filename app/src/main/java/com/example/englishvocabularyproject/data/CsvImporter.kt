package com.example.englishvocabularyproject.data.csv

import java.io.File

object CsvImporter {

    fun import(file: File): List<Pair<String, String>> {

        val text = file.readText(Charsets.UTF_8)
        val records = parseCsv(text)

        return records.mapIndexed { index, columns ->

            require(columns.size == 3) {
                "${index + 1}件目のCSVデータの列数が不正です"
            }

            columns[1] to columns[2]
        }
    }

    private fun parseCsv(text: String): List<List<String>> {

        val records = mutableListOf<List<String>>()
        val currentRecord = mutableListOf<String>()
        val currentField = StringBuilder()

        var inQuotes = false
        var afterClosingQuote = false
        var fieldStarted = false
        var index = 0

        fun finishField() {
            currentRecord.add(currentField.toString())
            currentField.clear()
            fieldStarted = false
            afterClosingQuote = false
        }

        fun finishRecord() {
            finishField()
            records.add(currentRecord.toList())
            currentRecord.clear()
        }

        while (index < text.length) {

            val char = text[index]

            if (inQuotes) {

                when {
                    char == '"' &&
                            index + 1 < text.length &&
                            text[index + 1] == '"' -> {

                        currentField.append('"')
                        index++
                    }

                    char == '"' -> {
                        inQuotes = false
                        afterClosingQuote = true
                    }

                    else -> {
                        currentField.append(char)
                    }
                }

            } else if (afterClosingQuote) {

                when (char) {
                    ',' -> finishField()

                    '\r', '\n' -> {
                        finishRecord()

                        if (
                            char == '\r' &&
                            index + 1 < text.length &&
                            text[index + 1] == '\n'
                        ) {
                            index++
                        }
                    }

                    else -> {
                        throw IllegalArgumentException(
                            "引用符の閉じ忘れ、または不正な文字があります"
                        )
                    }
                }

            } else {

                when (char) {

                    '"' -> {
                        if (fieldStarted) {
                            throw IllegalArgumentException(
                                "CSVの引用符の位置が不正です"
                            )
                        }

                        inQuotes = true
                        fieldStarted = true
                    }

                    ',' -> finishField()

                    '\r', '\n' -> {
                        finishRecord()

                        if (
                            char == '\r' &&
                            index + 1 < text.length &&
                            text[index + 1] == '\n'
                        ) {
                            index++
                        }
                    }

                    else -> {
                        currentField.append(char)
                        fieldStarted = true
                    }
                }
            }

            index++
        }

        require(!inQuotes) {
            "CSVの引用符が閉じられていません"
        }

        if (
            fieldStarted ||
            afterClosingQuote ||
            currentField.isNotEmpty() ||
            currentRecord.isNotEmpty()
        ) {
            finishRecord()
        }

        return records
    }
}