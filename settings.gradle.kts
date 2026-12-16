/*
 * SPDX-FileCopyrightText: 2013 Dominik Schürmann
 * SPDX-FileCopyrightText: 2017-2025 Jochen Sprickerhof
 * SPDX-FileCopyrightText: 2020 Gitsaibot
 * SPDX-FileCopyrightText: 2022 Aayush Gupta
 * SPDX-FileCopyrightText: 2024 doomsdayrs
 * SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import org.gradle.api.initialization.resolve.RepositoriesMode

pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        maven("https://pvot-oss.github.io/PvotLib/maven") {
            content { includeGroup("com.prauga.pvot") }
        }
    }
}

rootProject.name = "Pvot Calendar"

include(":app")

include(":quality:konsist")

if (file("PvotLib/settings.gradle.kts").exists()) includeBuild("PvotLib")
