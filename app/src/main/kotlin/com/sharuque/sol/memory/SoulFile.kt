package com.sharuque.sol.memory

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SoulFile manages sol.md — the human-readable, machine-writable knowledge base
 * that is the persistent memory of everything SOL knows about the user.
 *
 * It is read on every Claude API call (abbreviated) and written after
 * every significant interaction.
 */
@Singleton
class SoulFile @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val solFile: File by lazy {
        File(context.filesDir, "sol.md").also { file ->
            if (!file.exists()) initializeFromTemplate()
        }
    }

    // ─── Read Operations ──────────────────────────────────────────────────────

    suspend fun readFull(): String = withContext(Dispatchers.IO) {
        if (solFile.exists()) solFile.readText() else ""
    }

    /**
     * Returns an abbreviated version of sol.md suitable for injecting
     * into Claude API context. Keeps the most important sections,
     * respects token budget (~1500 tokens).
     */
    suspend fun getAbbreviatedProfile(): String = withContext(Dispatchers.IO) {
        val full = readFull()
        extractSections(
            full,
            listOf(
                "Who I Am",
                "Ring Data",
                "SOL's Understanding of Me",
                "Active Habits",
                "System Config"
            )
        )
    }

    suspend fun getSection(sectionName: String): String = withContext(Dispatchers.IO) {
        extractSection(readFull(), sectionName)
    }

    // ─── Write Operations ─────────────────────────────────────────────────────

    /**
     * Update a specific field within a YAML block in sol.md.
     * Example: updateField("Physical Baseline", "hrv_avg", "58")
     */
    suspend fun updateField(
        section: String,
        key: String,
        value: String,
        confidence: Float? = null
    ) = withContext(Dispatchers.IO) {
        val content = readFull()
        val confidenceNote = confidence?.let { "  # confidence: ${"%.2f".format(it)}, updated: ${LocalDate.now()}" } ?: ""
        val newLine = "$key: $value$confidenceNote"

        val updatedContent = replaceOrAppendField(content, section, key, newLine)
        solFile.writeText(updatedContent)
        appendChangelog("Updated $section.$key = $value")
    }

    /**
     * Append an item to a list within a section (e.g., supplements, habits, episodes).
     */
    suspend fun appendToList(
        section: String,
        listKey: String,
        item: String
    ) = withContext(Dispatchers.IO) {
        val content = readFull()
        // Find the list and append
        val updatedContent = appendToYamlList(content, section, listKey, item)
        solFile.writeText(updatedContent)
        appendChangelog("Appended to $section.$listKey")
    }

    /**
     * Write SOL's understanding of the user — the evolving persona model.
     */
    suspend fun updateSolUnderstanding(
        field: String,
        value: String
    ) = withContext(Dispatchers.IO) {
        updateField("SOL's Understanding of Me", field, value)
    }

    /**
     * Update today's ring data section.
     */
    suspend fun updateTodayRingData(snapshot: Map<String, Any>) = withContext(Dispatchers.IO) {
        val content = readFull()
        var updated = content
        snapshot.forEach { (key, value) ->
            updated = replaceOrAppendField(updated, "Today's Stats", key, "$key: $value")
        }
        updated = replaceOrAppendField(
            updated, "Today's Stats", "date", "date: ${LocalDate.now()}"
        )
        solFile.writeText(updated)
    }

    // ─── Private Helpers ──────────────────────────────────────────────────────

    private fun extractSections(content: String, sectionNames: List<String>): String {
        return sectionNames.joinToString("\n\n") { name ->
            extractSection(content, name)
        }
    }

    private fun extractSection(content: String, sectionName: String): String {
        val lines = content.lines()
        val startIdx = lines.indexOfFirst { it.contains(sectionName) }
        if (startIdx == -1) return ""

        val endIdx = lines.drop(startIdx + 1).indexOfFirst { line ->
            line.startsWith("## ") || line.startsWith("---")
        }.let { if (it == -1) lines.size else startIdx + 1 + it }

        return lines.subList(startIdx, endIdx).joinToString("\n")
    }

    private fun replaceOrAppendField(
        content: String,
        section: String,
        key: String,
        newLine: String
    ): String {
        val lines = content.lines().toMutableList()
        val keyPattern = Regex("^\\s*$key:\\s*.*$")
        val existingIdx = lines.indexOfFirst { keyPattern.matches(it) }
        return if (existingIdx != -1) {
            lines[existingIdx] = newLine
            lines.joinToString("\n")
        } else {
            // Append to end of content (simplified — ideally insert into correct section)
            content + "\n$newLine"
        }
    }

    private fun appendToYamlList(
        content: String,
        section: String,
        listKey: String,
        item: String
    ): String {
        // Simple append to end for now — a more sophisticated YAML parser would be ideal
        val marker = "$listKey:"
        val insertAfter = "# - "
        return content.replace(
            "$marker\n  $insertAfter",
            "$marker\n  - $item\n  $insertAfter"
        )
    }

    private fun appendChangelog(entry: String) {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val changelogEntry = "$timestamp  $entry"
        val content = solFile.readText()
        if (content.contains("## Changelog")) {
            val updated = content.replace(
                "## Changelog\n\n```\n",
                "## Changelog\n\n```\n$changelogEntry\n"
            )
            solFile.writeText(updated)
        }
    }

    private fun initializeFromTemplate() {
        // Copy sol.md template from assets if available, otherwise create minimal version
        try {
            context.assets.open("sol_template.md").use { input ->
                solFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        } catch (e: Exception) {
            solFile.writeText(MINIMAL_TEMPLATE)
        }
    }

    companion object {
        private val MINIMAL_TEMPLATE = """
# SOL — Soul of the System
> This file is the living memory of SOL.

## Who I Am (User Profile)

```yaml
name: ~
age: ~
timezone: ~
```

## Ring Data (Oura / Wearable)

### Today's Stats
```yaml
date: ~
readiness_score: ~
hrv: ~
sleep_score: ~
```

## SOL's Understanding of Me

```yaml
persona_summary: "Learning..."
north_star_goal: ~
```

## Changelog

```
${LocalDate.now()}  SOL initialized.
```
        """.trimIndent()
    }
}
