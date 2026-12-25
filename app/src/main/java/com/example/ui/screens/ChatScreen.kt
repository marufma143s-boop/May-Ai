package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.MayaState
import com.example.data.ChatMessageEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaScreenTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    messages: List<ChatMessageEntity>,
    mayaState: MayaState,
    lastPlanSteps: List<String>,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onMicClick: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onSaveToMemory: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
    ) {
        MayaScreenTopBar(
            title = "Maya Chat",
            subtitle = if (mayaState == MayaState.THINKING) "Thinking..." else "English & বাংলা • Gemini Live",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("chat_new_session_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New conversation", tint = NeonCyan)
                }
            }
        )

        if (lastPlanSteps.isNotEmpty()) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                accentColor = NeonViolet,
                contentPadding = 12.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Agent Execution Plan", style = MaterialTheme.typography.labelMedium, color = NeonViolet)
                }
                Spacer(Modifier.height(4.dp))
                lastPlanSteps.forEachIndexed { i, step ->
                    Text(
                        "${i + 1}. $step",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = NeonCyan.copy(alpha = 0.6f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Talk naturally with Maya",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Try asking in English or বাংলা — or say \"Open Wi-Fi settings\", \"Set an alarm for 07:30\", or \"Save a note\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(18.dp))
                    QuickPromptChip("Maya, how are you?") { onSendMessage("Maya, how are you?") }
                    Spacer(Modifier.height(8.dp))
                    QuickPromptChip("আজকে আমার কী কী কাজ আছে?") { onSendMessage("আজকে আমার কী কী কাজ আছে?") }
                    Spacer(Modifier.height(8.dp))
                    QuickPromptChip("Open Wi-Fi settings") { onSendMessage("Open Wi-Fi settings") }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeak = { onSpeakMessage(msg.content) },
                        onSaveMemory = { onSaveToMemory(msg.content) }
                    )
                }
            }
        }

        // Bottom input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMicClick,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(GlassSurface.copy(alpha = 0.85f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.4f), CircleShape)
                    .testTag("chat_mic_button")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = stringResource(R.string.cd_microphone), tint = NeonCyan)
            }
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Ask Maya in English or বাংলা...", color = TextMuted) },
                singleLine = false,
                maxLines = 4,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedContainerColor = GlassSurface.copy(alpha = 0.8f),
                    unfocusedContainerColor = GlassSurface.copy(alpha = 0.6f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(ElectricBlue, NeonCyan)))
                    .clickable(enabled = draft.isNotBlank()) {
                        val txt = draft.trim()
                        draft = ""
                        onSendMessage(txt)
                    }
                    .testTag("chat_send_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.cd_send_message),
                    tint = Color(0xFF040712)
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    onSpeak: () -> Unit,
    onSaveMemory: () -> Unit
) {
    val isUser = message.role == "user"
    val isTool = message.role == "tool"

    if (isTool) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            accentColor = StatusOnline,
            contentPadding = 10.dp
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.labelMedium,
                color = StatusOnline
            )
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        val bubbleShape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isUser) 20.dp else 6.dp,
            bottomEnd = if (isUser) 6.dp else 20.dp
        )
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(bubbleShape)
                .background(
                    if (isUser) {
                        Brush.linearGradient(listOf(ElectricBlue.copy(alpha = 0.85f), NeonViolet.copy(alpha = 0.72f)))
                    } else {
                        Brush.linearGradient(listOf(GlassSurface.copy(alpha = 0.90f), Color(0xFF0E1630).copy(alpha = 0.90f)))
                    }
                )
                .border(
                    1.dp,
                    if (isUser) Color.White.copy(alpha = 0.22f) else NeonCyan.copy(alpha = 0.30f),
                    bubbleShape
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (!isUser) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "MAYA",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = message.emotion.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonViolet
                    )
                    if (message.modelUsed.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = message.modelUsed.removePrefix("gemini-"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )

            if (!isUser && message.content != "...") {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onSpeak) {
                        Icon(
                            Icons.Rounded.VolumeUp,
                            contentDescription = "Speak reply",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onSaveMemory) {
                        Icon(
                            Icons.Rounded.BookmarkBorder,
                            contentDescription = "Save reply to memory",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPromptChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(GlassSurface.copy(alpha = 0.72f))
            .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
    }
}

@Composable
fun ConversationHistoryScreen(
    sessionIds: List<String>,
    allMessages: List<ChatMessageEntity>,
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNewChat: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
    ) {
        MayaScreenTopBar(
            title = "Conversations",
            subtitle = "${sessionIds.size} saved threads in Room",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onNewChat) {
                    Icon(Icons.Rounded.Add, contentDescription = "New chat", tint = NeonCyan)
                }
            }
        )

        if (sessionIds.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No saved conversations yet.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sessionIds, key = { it }) { sid ->
                    val thread = allMessages.filter { it.sessionId == sid }
                    val latest = thread.maxByOrNull { it.timestamp }
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenSession(sid) },
                        accentColor = NeonCyan
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = latest?.content?.take(64) ?: "Empty conversation",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${thread.size} messages • ${latest?.let { formatter.format(Date(it.timestamp)) } ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            IconButton(onClick = { onDeleteSession(sid) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete conversation", tint = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
