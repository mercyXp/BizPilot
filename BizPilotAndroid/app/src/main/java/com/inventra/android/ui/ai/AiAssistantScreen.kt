package com.inventra.android.ui.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.inventra.android.ui.theme.*

@Composable
fun AiAssistantScreen(
    onOpenDrawer: () -> Unit,
    viewModel: AiAssistantViewModel = hiltViewModel()
) {
    val messages by viewModel.messages.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val extras = LocalInventraColors.current

    var draft by remember { mutableStateOf("") }
    val prompts = remember {
        listOf(
            "What should I restock today?",
            "Analyze profit & top margins",
            "Who owes me money?",
            "Check cash drawer shifts",
            "Give me a store snapshot"
        )
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extras.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Ask Inventra AI about your store…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    FilledIconButton(
                        onClick = {
                            viewModel.ask(draft)
                            draft = ""
                        },
                        enabled = draft.isNotBlank() && !isThinking,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = extras.aiText,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
        ) {
            FloatingModuleTopBar(
                title = "Inventra AI",
                subtitle = "Real-time insights over your ZMW store data",
                onOpenDrawer = onOpenDrawer,
                actions = {
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearHistory) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear")
                        }
                    }
                }
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(prompts) { prompt ->
                    AssistChip(
                        onClick = { viewModel.ask(prompt) },
                        label = { Text(prompt, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = extras.aiText, modifier = Modifier.size(14.dp))
                        }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        InventraCard(
                            borderColor = extras.aiText.copy(alpha = 0.3f),
                            containerColor = extras.aiBg.copy(alpha = 0.35f)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = extras.aiText)
                                    Text("AI Business Analyst", fontWeight = FontWeight.Bold, color = extras.aiText)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Purple is reserved for AI insights. Tap any prompt above or ask a question about restocking, profit margins, customer debts, or cash shifts — works both online and offline.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Text(
                                        text = msg.content,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        } else {
                            InventraCard(
                                borderColor = extras.aiText.copy(alpha = 0.35f),
                                containerColor = extras.aiBg.copy(alpha = 0.25f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = extras.aiText, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = msg.insightTitle ?: "Inventra AI Insight",
                                            fontWeight = FontWeight.Bold,
                                            color = extras.aiText,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(msg.content, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                if (isThinking) {
                    item {
                        InventraCard(borderColor = extras.aiText.copy(alpha = 0.3f)) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = extras.aiText)
                                Text("Analyzing store data…", style = MaterialTheme.typography.bodySmall, color = extras.aiText)
                            }
                        }
                    }
                }
            }
        }
    }
}
