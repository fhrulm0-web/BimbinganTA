package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.android.ui.theme.tabularNumbers
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.shared.model.JournalReferenceDto

@Composable
fun ReferencePickerDialog(
    references: List<JournalReferenceDto>,
    linkedReferenceIds: Set<String>,
    onLink: (String) -> Unit,
    onUnlink: (String) -> Unit,
    onOpenJournalsLibrary: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(references, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            references
        } else {
            references.filter { ref ->
                ref.title.lowercase().contains(q) ||
                    (ref.doi?.lowercase()?.contains(q) == true) ||
                    (ref.containerTitle?.lowercase()?.contains(q) == true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tautkan Referensi") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (references.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = "Pustaka masih kosong",
                        description = "",
                        actionLabel = "Cari di Crossref",
                        onActionClick = onOpenJournalsLibrary,
                    )
                } else {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Cari pustaka...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Bersihkan pencarian")
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (filtered.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Search,
                            title = "Tidak ada referensi cocok",
                            description = "",
                            actionLabel = "Reset Pencarian",
                            onActionClick = { query = "" },
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                        ) {
                            items(filtered, key = { it.id }) { ref ->
                                val isLinked = ref.id in linkedReferenceIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isLinked) onUnlink(ref.id) else onLink(ref.id)
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isLinked) {
                                            Icons.Outlined.CheckCircle
                                        } else {
                                            Icons.Outlined.RadioButtonUnchecked
                                        },
                                        contentDescription = null,
                                        tint = if (isLinked) {
                                            BimbinganThemeTokens.colors.success
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(20.dp),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = ref.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val metaParts = buildList {
                                            add(FormatUtils.formatAuthorsShort(ref.authors))
                                            ref.publishedYear?.let { add(it.toString()) }
                                            if (!ref.doi.isNullOrBlank()) add(ref.doi!!)
                                        }
                                        Text(
                                            text = metaParts.joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                    TextButton(
                        onClick = onOpenJournalsLibrary,
                        modifier = Modifier
                            .align(Alignment.Start)
                            .defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("+ Cari di Crossref")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Selesai")
            }
        },
    )
}
