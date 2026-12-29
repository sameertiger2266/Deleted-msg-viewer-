package com.sameer.deletedmessageviewer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.sameer.deletedmessageviewer.data.local.CapturedMessageEntity
import com.sameer.deletedmessageviewer.ui.HistoryFilterState
import com.sameer.deletedmessageviewer.ui.PackageFilter
import com.sameer.deletedmessageviewer.ui.components.ConfirmActionDialog
import com.sameer.deletedmessageviewer.ui.components.MessageHistoryCard

@Composable
fun MessageHistoryScreen(
    messages: List<CapturedMessageEntity>,
    totalCount: Int,
    filterState: HistoryFilterState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (PackageFilter) -> Unit,
    onOpenMessageDetail: (Long) -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("history_screen")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$totalCount saved locally • Newest first",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showClearAllDialog = true },
                    enabled = totalCount > 0,
                    modifier = Modifier.testTag("history_clear_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_clear_all),
                        tint = if (totalCount > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                }
            }

            // Search bar
            OutlinedTextField(
                value = filterState.query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.history_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (filterState.query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("history_clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("history_search_input")
            )

            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterState.packageFilter == PackageFilter.ALL,
                    onClick = { onFilterChange(PackageFilter.ALL) },
                    label = { Text(stringResource(R.string.history_filter_all)) },
                    modifier = Modifier.testTag("filter_chip_all")
                )
                FilterChip(
                    selected = filterState.packageFilter == PackageFilter.WHATSAPP,
                    onClick = { onFilterChange(PackageFilter.WHATSAPP) },
                    label = { Text(stringResource(R.string.history_filter_whatsapp)) },
                    modifier = Modifier.testTag("filter_chip_whatsapp")
                )
                FilterChip(
                    selected = filterState.packageFilter == PackageFilter.WHATSAPP_BUSINESS,
                    onClick = { onFilterChange(PackageFilter.WHATSAPP_BUSINESS) },
                    label = { Text(stringResource(R.string.history_filter_business)) },
                    modifier = Modifier.testTag("filter_chip_business")
                )
            }

            if (messages.isEmpty()) {
                EmptyHistoryView(
                    isFiltered = filterState.query.isNotBlank() || filterState.packageFilter != PackageFilter.ALL,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("history_message_list")
                ) {
                    items(
                        items = messages,
                        key = { it.id }
                    ) { message ->
                        MessageHistoryCard(
                            message = message,
                            onClick = { onOpenMessageDetail(message.id) },
                            onDeleteClick = { pendingDeleteId = message.id }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }

    pendingDeleteId?.let { targetId ->
        ConfirmActionDialog(
            title = stringResource(R.string.history_delete_dialog_title),
            body = stringResource(R.string.history_delete_dialog_body),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDeleteMessage(targetId)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }

    if (showClearAllDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.history_clear_dialog_title),
            body = stringResource(R.string.history_clear_dialog_body),
            confirmLabel = stringResource(R.string.action_clear_all),
            onConfirm = {
                onClearAllHistory()
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false }
        )
    }
}

@Composable
private fun EmptyHistoryView(
    isFiltered: Boolean,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_vault)
    } else {
        null
    }

    Column(
        modifier = modifier
            .padding(horizontal = 32.dp)
            .testTag("history_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AsyncImage(
            model = R.drawable.img_empty_vault,
            contentDescription = stringResource(R.string.cd_empty_vault),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(164.dp)
                .clip(RoundedCornerShape(28.dp))
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(
                if (isFiltered) R.string.history_search_empty_title
                else R.string.history_empty_title
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(
                if (isFiltered) R.string.history_search_empty_body
                else R.string.history_empty_body
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
