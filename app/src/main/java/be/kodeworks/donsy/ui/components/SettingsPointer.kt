// SPDX-License-Identifier: GPL-3.0-or-later

package be.kodeworks.donsy.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import be.kodeworks.donsy.R

/**
 * Says calmly that something won't work while a permission is off, and leads to Settings →
 * Permissions. Permissions are only ever asked for there (docs/spec.md, "Permissions").
 */
@Composable
fun SettingsPointer(message: String, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    DonsyCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onOpenSettings) { Text(stringResource(R.string.action_go_to_settings)) }
        }
    }
}
