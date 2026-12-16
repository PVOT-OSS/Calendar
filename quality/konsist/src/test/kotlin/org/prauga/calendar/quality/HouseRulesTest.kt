// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: GPL-3.0-or-later

package org.prauga.calendar.quality

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class HouseRulesTest {
    private val scope =
        Konsist.scopeFromProject().slice {
            !it.projectPath.removePrefix("/").startsWith("PvotLib/")
        }

    @Test
    fun codeNeverSpellsOutAFullyQualifiedName() {
        scope.files.assertFalse { file ->
            file.text
                .lineSequence()
                .filterNot { it.startsWith("package ") || it.startsWith("import ") }
                .map(::code)
                .any(QUALIFIED::containsMatchIn)
        }
    }

    @Test
    fun viewModelsAreNamedSo() {
        scope
            .classes()
            .filter { cls -> cls.parents().any { it.name in VIEW_MODELS } }
            .assertTrue { it.name.endsWith("ViewModel") }
    }

    private companion object {
        val VIEW_MODELS = setOf("ViewModel", "AndroidViewModel")

        val QUALIFIED =
            Regex(
                """\b(?:org|com|android|androidx|java|javax|kotlinx|dagger)""" +
                    """(?:\.[a-z][a-z0-9_]*)+\.[A-Z]"""
            )

        fun code(line: String): String =
            line.replace(Regex(""""(?:[^"\\]|\\.)*""""), "\"\"").substringBefore("//").let {
                val start = it.trimStart()
                if (start.startsWith("*") || start.startsWith("/*")) "" else it
            }
    }
}
