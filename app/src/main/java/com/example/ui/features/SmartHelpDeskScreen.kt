/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.features

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.RoleProfile
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoMidnight
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.SaffronGold
import com.example.utils.SmartHelpDeskEngine

@Composable
fun SmartHelpDeskScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val messages by viewModel.helpDeskMessages.collectAsStateWithLifecycle()
    val topics = remember(profile.role) { SmartHelpDeskEngine.getQuickTopics(profile.role) }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(Brush.horizontalGradient(listOf(IndigoMidnight, IndigoDeep)))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Default.SupportAgent, contentDescription = null, tint = SaffronGold)
            Column {
                Text("SARASWATI Smart Help Desk", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    "Instant bilingual school queries from live campus records (${profile.shortLabel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            topics.forEach { t ->
                SuggestionChip(onClick = { viewModel.sendHelpDeskMessage(t) }, label = { Text(t) })
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.sender == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 310.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(msg.text, color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface)
                            Text(
                                msg.timestamp,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) Color.White.copy(alpha = 0.7f) else LocalSaraswatiColors.current.mutedText,
                            )
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask anything about school data...") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("help_desk_screen_input"),
            )
            FilledIconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        viewModel.sendHelpDeskMessage(input)
                        input = ""
                    }
                },
                modifier = Modifier.size(50.dp).testTag("help_desk_screen_send"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}
