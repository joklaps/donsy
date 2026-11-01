// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.testing

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import org.robolectric.RuntimeEnvironment

fun string(@StringRes id: Int): String = RuntimeEnvironment.getApplication().getString(id)

fun quantityString(@PluralsRes id: Int, count: Int): String =
    RuntimeEnvironment.getApplication().resources.getQuantityString(id, count, count)

/** A bottom-navigation item; its label also appears as the screen title, so match the selectable node. */
fun navItem(@StringRes label: Int): SemanticsMatcher = hasText(string(label)) and isSelectable()

/**
 * How long UI tests wait for content. Compose's default (1 s) is too short for the first test in a
 * fresh Robolectric sandbox during a busy `./gradlew check`: Room, Hilt and the first composition
 * all start cold, and `waitUntil…` then timed out now and then. A passing wait returns at once.
 */
const val UI_TIMEOUT_MILLIS = 5_000L
