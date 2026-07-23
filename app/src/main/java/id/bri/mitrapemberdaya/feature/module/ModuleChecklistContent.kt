package id.bri.mitrapemberdaya.feature.module

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import id.bri.mitrapemberdaya.core.ui.formatTanggal

/**
 * S3b Modul (docs/05): 4 modul expandable, tiap langkah checkbox + tanggal selesai otomatis,
 * progress bar per modul. Dipakai di tab Modul (Detail) dan layar ModuleChecklist standalone.
 */
@Composable
fun ModuleChecklistContent(
    modules: List<ModuleUi>,
    onToggle: (stepId: Long, completed: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Modul yang sedang di-expand (observable). Default: modul pertama terbuka.
    val expandedMap = remember { mutableStateMapOf<Long, Boolean>() }
    val firstModuleId = modules.firstOrNull()?.id
    LaunchedEffect(firstModuleId) {
        if (firstModuleId != null && !expandedMap.containsKey(firstModuleId)) {
            expandedMap[firstModuleId] = true
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(modules, key = { it.id }) { module ->
            ModuleCard(
                module = module,
                expanded = expandedMap[module.id] ?: false,
                onHeaderClick = { expandedMap[module.id] = !(expandedMap[module.id] ?: false) },
                onToggle = onToggle,
            )
        }
    }
}

@Composable
private fun ModuleCard(
    module: ModuleUi,
    expanded: Boolean,
    onHeaderClick: () -> Unit,
    onToggle: (stepId: Long, completed: Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHeaderClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${module.orderIndex}. ${module.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${module.completedCount}/${module.totalCount} langkah selesai",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Tutup" else "Buka",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            LinearProgressIndicator(
                progress = { module.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    module.steps.forEach { step ->
                        StepRow(step = step, onToggle = onToggle)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepRow(
    step: StepUi,
    onToggle: (stepId: Long, completed: Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(step.id, !step.done) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = step.done,
            onCheckedChange = { checked -> onToggle(step.id, checked) },
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = step.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (step.done) TextDecoration.LineThrough else null,
                color = if (step.done) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            step.completedAt?.let {
                Text(
                    text = "Selesai ${formatTanggal(it)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
