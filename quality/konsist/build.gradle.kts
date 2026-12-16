// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

plugins { alias(libs.plugins.pvot.jvm.library) }

dependencies { testImplementation(libs.konsist) }

tasks.test {
    inputs
        .files(
            rootProject.fileTree(rootProject.rootDir) {
                include("**/*.kt", "**/*.kts")
                exclude(
                    "**/build/**",
                    "**/dependencies/**",
                    ".gradle/**",
                    ".kotlin/**",
                    ".claude/**",
                    "PvotLib/**",
                )
            }
        )
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
