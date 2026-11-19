package com.elias.swish.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.schedule.Weekdays
import com.elias.swish.ui.theme.SwishTheme
import java.time.DayOfWeek

/**
 * Os 7 dias da semana em bolinhas (S T Q Q S S D). Os escolhidos ficam laranja.
 * Tocar num dia liga ou desliga só ele.
 */
@Composable
fun WeekdayPicker(
    selected: Set<DayOfWeek>,
    onToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Weekdays.ORDER.forEach { day ->
            val on = day in selected
            Box(
                Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .toggleable(value = on, role = Role.Checkbox, onValueChange = { onToggle(day) })
                    // O leitor de tela fala "Seg", não "S".
                    .semantics { contentDescription = Weekdays.label(day) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    Weekdays.initial(day),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(widthDp = 390, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun WeekdayPickerPreview() {
    SwishTheme { WeekdayPicker(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), onToggle = {}) }
}
