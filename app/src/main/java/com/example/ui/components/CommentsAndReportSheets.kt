package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import com.example.data.AuraValidators
import com.example.data.CommentItem
import com.example.data.Post
import com.example.data.REPORT_REASONS
import com.example.data.UiState
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraObsidian
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    commentsState: UiState<List<CommentItem>>,
    currentUserId: String,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftText by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }
    val commentValidation = AuraValidators.validateComment(draftText)
    val showCommentError = touched && draftText.isNotEmpty() && !commentValidation.isValid

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AuraObsidian,
        contentColor = AuraWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
        ) {
            Text(
                text = "Comments (${formatCompactCount(post.commentsCount)})",
                style = MaterialTheme.typography.headlineSmall,
                color = AuraWhite,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 360.dp),
            ) {
                when (commentsState) {
                    UiState.Loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                        CircularProgressIndicator(color = AuraGreen, modifier = Modifier.size(28.dp))
                    }
                    is UiState.Error -> Text(
                        text = commentsState.message,
                        color = AuraError,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp),
                    )
                    is UiState.Success -> {
                        val comments = commentsState.data
                        if (comments.isEmpty()) {
                            Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                                Text(
                                    text = "No comments yet. Start the conversation!",
                                    color = AuraTextSecondary,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(comments, key = { it.id }) { comment ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        AuraAvatar(
                                            avatarData = comment.authorAvatarData,
                                            displayName = comment.authorUsername,
                                            size = 34.dp,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "@${comment.authorUsername}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = AuraWhite,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = formatRelativeTime(comment.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AuraTextTertiary,
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = AuraTextSecondary,
                                            )
                                        }
                                        if (comment.authorId == currentUserId || isAdmin) {
                                            IconButton(onClick = { onDeleteComment(comment.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete comment",
                                                    tint = AuraTextTertiary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = {
                        draftText = it.take(AuraValidators.MAX_COMMENT_LENGTH + 1)
                        touched = true
                    },
                    placeholder = { Text("Add a comment...", color = AuraTextTertiary) },
                    isError = showCommentError,
                    supportingText = if (showCommentError || draftText.length >= AuraValidators.MAX_COMMENT_LENGTH - 30) {
                        {
                            Text(
                                text = if (showCommentError) {
                                    commentValidation.errorMessage.orEmpty()
                                } else {
                                    "${draftText.length}/${AuraValidators.MAX_COMMENT_LENGTH}"
                                },
                                color = if (showCommentError) AuraError else AuraTextTertiary,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AuraGreen,
                        unfocusedBorderColor = AuraOutline,
                        errorBorderColor = AuraError,
                        focusedContainerColor = AuraSurface,
                        unfocusedContainerColor = AuraSurface,
                        errorContainerColor = AuraSurface,
                        focusedTextColor = AuraWhite,
                        unfocusedTextColor = AuraWhite,
                        errorTextColor = AuraWhite,
                        cursorColor = AuraGreen,
                        errorCursorColor = AuraError,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input"),
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        touched = true
                        if (commentValidation.isValid) {
                            onSendComment(draftText.trim())
                            draftText = ""
                            touched = false
                        }
                    },
                    enabled = commentValidation.isValid,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .background(
                            if (commentValidation.isValid) AuraGreen else AuraSurface,
                            RoundedCornerShape(50),
                        )
                        .testTag("send_comment_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send comment",
                        tint = if (commentValidation.isValid) AuraBlack else AuraTextTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ReportContentDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var selectedReason by remember { mutableStateOf(REPORT_REASONS.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AuraObsidian,
        icon = {
            Icon(Icons.Rounded.Flag, contentDescription = null, tint = AuraError)
        },
        title = {
            Text("Report content", color = AuraWhite, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column {
                Text(
                    text = "Help keep AuraFlow safe. Select a reason for reporting \"$targetLabel\":",
                    style = MaterialTheme.typography.bodySmall,
                    color = AuraTextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                REPORT_REASONS.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AuraGreen,
                                unselectedColor = AuraTextTertiary,
                            ),
                        )
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selectedReason == reason) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = AuraWhite,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = AuraError, contentColor = AuraBlack),
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AuraTextSecondary)
            }
        },
    )
}
