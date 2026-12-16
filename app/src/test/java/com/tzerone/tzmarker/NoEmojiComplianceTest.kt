package com.tzerone.tzmarker

import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class NoEmojiComplianceTest {

    @Test
    fun `resources and kotlin source files contain zero emoji characters`() {
        val projectRoot = locateAppDir()
        val filesToCheck = mutableListOf<File>()
        File(projectRoot, "src/main/res").walkTopDown()
            .filter { it.isFile && (it.extension == "xml") }
            .forEach { filesToCheck.add(it) }
        File(projectRoot, "src/main/java").walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
            .forEach { filesToCheck.add(it) }

        val violations = mutableListOf<String>()
        for (file in filesToCheck) {
            val text = file.readText()
            var i = 0
            while (i < text.length) {
                val cp = text.codePointAt(i)
                if (isEmojiCodePoint(cp)) {
                    violations.add("${file.name}: U+${cp.toString(16).uppercase()}")
                    break
                }
                i += Character.charCount(cp)
            }
        }
        if (violations.isNotEmpty()) {
            fail("Emoji characters are forbidden in TZ Marker: ${violations.joinToString()}")
        }
    }

    private fun locateAppDir(): File {
        val direct = File("src/main")
        if (direct.exists()) return File(".")
        val appSub = File("app/src/main")
        if (appSub.exists()) return File("app")
        return File(".")
    }

    private fun isEmojiCodePoint(cp: Int): Boolean {
        return cp in 0x1F300..0x1FAFF ||
            cp in 0x2600..0x27BF ||
            cp in 0xFE00..0xFE0F ||
            cp == 0x200D
    }
}
