package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AuraValidators
import com.example.data.Conversation
import com.example.data.DirectMessage
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.AuraAvatar
import com.example.ui.components.AuraEmptyState
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraGreenContainer
import com.example.ui.theme.AuraObsidian
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraOutlineSubtle
import com.example.ui.theme.AuraPink
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraSurfaceElevated
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite
import java.util.Locale

@Composable
fun MessagesScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    profilesState: UiState<List<PublicProfile>>,
    activeChatPeer: PublicProfile?,
    messagesState: UiState<List<DirectMessage>>,
    onOpenChat: (PublicProfile) -> Unit,
    onCloseChat: () -> Unit,
    onSendMessage: (peerUserId: String, text: String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    if (activeChatPeer != null) {
        ChatThreadView(
            currentUserId = currentUserId,
            peer = activeChatPeer,
            messagesState = messagesState,
            onBack = onCloseChat,
            onSend = { text -> onSendMessage(activeChatPeer.userId, text) },
            onOpenProfile = { onOpenProfile(activeChatPeer.userId) },
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    val allProfiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val profileById = remember(allProfiles) { allProfiles.associateBy { it.userId } }
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()

    val people by remember(allProfiles, searchQuery, currentUserId) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase(Locale.ROOT).removePrefix("@")
            allProfiles
                .filter { it.userId != currentUserId }
                .filter {
                    q.isBlank() ||
                        it.username.lowercase(Locale.ROOT).contains(q) ||
                        it.displayName.lowercase(Locale.ROOT).contains(q)
                }
        }
    }

    val filteredConversations by remember(conversations, profileById, searchQuery, currentUserId) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase(Locale.ROOT).removePrefix("@")
            conversations.filter { conv ->
                val peerId = conv.participantIds.firstOrNull { it != currentUserId }
                val peer = profileById[peerId]
                q.isBlank() ||
                    (peer?.displayName?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                    (peer?.username?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                    conv.lastMessageText.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                Text(
                    text = "Messages",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "${conversations.size} chats",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(AuraValidators.MAX_SEARCH_LENGTH) },
                placeholder = { Text("Search people or conversations", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("messages_search_input"),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (people.isNotEmpty()) {
                item(key = "start_chat_people") {
                    Column {
                        Text(
                            text = "Start a conversation",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(people, key = { it.userId }) { person ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(68.dp)
                                        .clickable { onOpenChat(person) }
                                        .testTag("dm_user_${person.userId}"),
                                ) {
                                    AuraAvatar(
                                        avatarData = person.avatarData,
                                        displayName = person.displayName,
                                        size = 54.dp,
                                        showGlowRing = true,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = person.username,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "inbox_label") {
                Text(
                    text = "Recent Chats",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            when (conversationsState) {
                UiState.Loading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) {
                        CircularProgressIndicator(color = AuraGreen)
                    }
                }
                is UiState.Error -> item(key = "error") {
                    Text(
                        text = conversationsState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                is UiState.Success -> {
                    if (filteredConversations.isEmpty()) {
                        item(key = "empty") {
                            AuraEmptyState(
                                title = "No messages yet",
                                message = if (people.isNotEmpty()) {
                                    "Tap any creator above to start a private real-time chat."
                                } else {
                                    "When other creators join AuraFlow, you can message them privately here."
                                },
                            )
                        }
                    } else {
                        items(filteredConversations, key = { it.id }) { conv ->
                            val peerId = conv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
                            val peer = profileById[peerId] ?: PublicProfile(
                                userId = peerId,
                                username = "creator",
                                displayName = "AuraFlow Creator",
                            )
                            val fromMe = conv.lastSenderId == currentUserId
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .clickable { onOpenChat(peer) }
                                    .testTag("conversation_row_${conv.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AuraAvatar(
                                        avatarData = peer.avatarData,
                                        displayName = peer.displayName,
                                        size = 48.dp,
                                        showGlowRing = !fromMe,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = peer.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = formatRelativeTime(conv.lastMessageAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = if (fromMe) "You: ${conv.lastMessageText}" else conv.lastMessageText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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
}

@Composable
private fun ChatThreadView(
    currentUserId: String,
    peer: PublicProfile,
    messagesState: UiState<List<DirectMessage>>,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onOpenProfile: () -> Unit,
) {
    BackHandler { onBack() }

    var draft by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }
    val messageValidation = AuraValidators.validateMessage(draft)
    val showMessageError = touched && draft.isNotEmpty() && !messageValidation.isValid
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        // Chat top bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to messages", tint = MaterialTheme.colorScheme.onSurface)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenProfile() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AuraAvatar(
                        avatarData = peer.avatarData,
                        displayName = peer.displayName,
                        size = 40.dp,
                        showGlowRing = true,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = peer.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "@${peer.username}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Messages list
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = AuraGreen)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                    Text(messagesState.message, color = AuraTextSecondary)
                }
                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        AuraEmptyState(
                            title = "Say hello to ${peer.displayName}",
                            message = "Your messages are private between the two of you.",
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (isMine) 18.dp else 4.dp,
                                            bottomEnd = if (isMine) 4.dp else 18.dp,
                                        ),
                                        color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier.widthIn(max = 290.dp),
                                    ) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = formatRelativeTime(msg.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it.take(AuraValidators.MAX_MESSAGE_LENGTH + 1)
                        touched = true
                    },
                    placeholder = { Text("Message @${peer.username}...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    isError = showMessageError,
                    supportingText = if (showMessageError || draft.length >= AuraValidators.MAX_MESSAGE_LENGTH - 50) {
                        {
                            Text(
                                text = if (showMessageError) {
                                    messageValidation.errorMessage.orEmpty()
                                } else {
                                    "${draft.length}/${AuraValidators.MAX_MESSAGE_LENGTH}"
                                },
                                color = if (showMessageError) AuraError else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        errorBorderColor = AuraError,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        errorContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        errorTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        errorCursorColor = AuraError,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dm_message_input"),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(48.dp)
                        .background(
                            color = if (messageValidation.isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            shape = CircleShape,
                        )
                        .border(
                            width = if (messageValidation.isValid) 1.5.dp else 1.dp,
                            color = if (messageValidation.isValid) MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape,
                        )
                        .clickable(enabled = messageValidation.isValid) {
                            touched = true
                            if (messageValidation.isValid) {
                                val toSend = draft.trim()
                                draft = ""
                                touched = false
                                onSend(toSend)
                            }
                        }
                        .testTag("dm_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = if (messageValidation.isValid) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
