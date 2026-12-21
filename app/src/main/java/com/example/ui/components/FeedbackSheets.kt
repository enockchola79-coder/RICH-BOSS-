package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ImprovementArea
import com.example.data.ImprovementBounds
import com.example.data.ImprovementComment
import com.example.data.ImprovementStatus
import com.example.data.ModernTag

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImprovementCommentSheet(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title: String, body: String, area: ImprovementArea, modernTag: ModernTag) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedArea by remember { mutableStateOf(ImprovementArea.TASKS) }
    var selectedTag by remember { mutableStateOf(ModernTag.ACCESSIBILITY) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconicSectionLabel(
                    icon = Icons.Rounded.Forum,
                    text = "SUGGEST AN IMPROVEMENT",
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close sheet")
                }
            }

            Text(
                text = "Tell the community where Ghost Line should improve to better serve everyone today.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= ImprovementBounds.TITLE_MAX) title = it
                    errorText = null
                },
                label = { Text("Short headline") },
                placeholder = { Text("e.g., Clearer royalty payout timeline") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feedback_title_input"),
            )

            OutlinedTextField(
                value = body,
                onValueChange = {
                    if (it.length <= ImprovementBounds.BODY_MAX) body = it
                    errorText = null
                },
                label = { Text("Where & how should we improve?") },
                placeholder = { Text("Share what slows you down or what modern feature everyone needs...") },
                minLines = 3,
                maxLines = 6,
                supportingText = { Text("${body.length}/${ImprovementBounds.BODY_MAX}") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feedback_body_input"),
            )

            IconicSectionLabel(
                icon = Icons.Rounded.Category,
                text = "APP AREA",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ImprovementArea.entries.forEach { area ->
                    CompactSelectChip(
                        label = area.label,
                        selected = selectedArea == area,
                        icon = area.icon(),
                        onClick = { selectedArea = area },
                    )
                }
            }

            IconicSectionLabel(
                icon = Icons.Rounded.AutoAwesome,
                text = "MODERN SOCIETY VALUE",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ModernTag.entries.forEach { tag ->
                    CompactSelectChip(
                        label = tag.label,
                        selected = selectedTag == tag,
                        icon = tag.icon(),
                        onClick = { selectedTag = tag },
                    )
                }
            }

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanBody = body.trim()
                    when {
                        cleanTitle.length < ImprovementBounds.TITLE_MIN ->
                            errorText = "Please enter a headline of at least 3 characters."
                        cleanBody.length < ImprovementBounds.BODY_MIN ->
                            errorText = "Please share at least a short explanation (5+ characters)."
                        else -> onSubmit(cleanTitle, cleanBody, selectedArea, selectedTag)
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("feedback_submit_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Post Comment", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CommentStatusDialog(
    comment: ImprovementComment,
    onDismiss: () -> Unit,
    onSave: (ImprovementStatus, String) -> Unit,
) {
    var status by remember(comment) { mutableStateOf(comment.parsedStatus) }
    var note by remember(comment) { mutableStateOf(comment.improvementNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Status") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ImprovementStatus.entries.forEach { s ->
                        CompactSelectChip(
                            label = s.label,
                            selected = status == s,
                            icon = s.icon(),
                            onClick = { status = s },
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= ImprovementBounds.NOTE_MAX) note = it },
                    label = { Text("Progress or outcome note (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(status, note) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
