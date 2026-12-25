package com.example.ui.screens

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConciergeMessage
import com.example.data.DataUiState
import com.example.data.MessageSender
import com.example.ui.components.Hala3DAnimatedStage
import com.example.ui.components.HalaStageState
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CrystalSky
import com.example.ui.theme.GlacialMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.StatusCoral
import java.util.Locale

private val QUICK_PROMPTS = listOf(
    "Quote for 6 × 19L jars",
    "Explain Aqua Meezan TDS & pH",
    "Recommend a weekly office plan",
    "How do empty jar returns work?"
)

@Composable
fun HalaConciergeScreen(
    messagesState: DataUiState<List<ConciergeMessage>>,
    streamingText: String?,
    stageState: HalaStageState,
    errorMessage: String?,
    latestSpokenReply: Pair<Long, String>?,
    onSendPrompt: (String) -> Unit,
    onSpeakingChanged: (Boolean) -> Unit,
    onClearConversation: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var voiceEnabled by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    // On-device Android TextToSpeech so Hala speaks Gemini replies aloud naturally
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
                engine?.setPitch(1.08f)
                engine?.setSpeechRate(0.98f)
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        onSpeakingChanged(true)
                    }
                    override fun onDone(utteranceId: String?) {
                        onSpeakingChanged(false)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        onSpeakingChanged(false)
                    }
                })
            }
        }
        ttsEngine = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            onSpeakingChanged(false)
        }
    }

    LaunchedEffect(latestSpokenReply, voiceEnabled) {
        val reply = latestSpokenReply ?: return@LaunchedEffect
        if (voiceEnabled && ttsEngine != null) {
            ttsEngine?.speak(reply.second, TextToSpeech.QUEUE_FLUSH, null, "hala_${reply.first}")
        }
    }

    val messages = (messagesState as? DataUiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + if (streamingText != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total)
        }
    }

    val statusText = when (stageState) {
        HalaStageState.IDLE -> stringResource(R.string.hala_status_ready)
        HalaStageState.THINKING -> stringResource(R.string.hala_status_thinking)
        HalaStageState.SPEAKING -> stringResource(R.string.hala_status_speaking)
    }

    val statusColor = when (stageState) {
        HalaStageState.IDLE -> GlacialMint
        HalaStageState.THINKING -> CrystalSky
        HalaStageState.SPEAKING -> AquaCyan
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        // Top Header with Voice & Clear Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.hala_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(statusColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        voiceEnabled = !voiceEnabled
                        if (!voiceEnabled) {
                            ttsEngine?.stop()
                            onSpeakingChanged(false)
                        }
                    },
                    modifier = Modifier.testTag("hala_voice_toggle")
                ) {
                    Icon(
                        imageVector = if (voiceEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.hala_voice_mute_cd),
                        tint = if (voiceEnabled) AquaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = {
                        ttsEngine?.stop()
                        onSpeakingChanged(false)
                        onClearConversation()
                    },
                    modifier = Modifier.testTag("hala_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.hala_clear_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Interactive 3D Character Stage (Drag to Tilt in 3D!)
        Box(modifier = Modifier.fillMaxWidth()) {
            Hala3DAnimatedStage(
                state = stageState,
                height = 220.dp,
                interactiveTilt = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
            )
            Surface(
                shape = CircleShape,
                color = AbyssNavy.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Drag to tilt 3D",
                    style = MaterialTheme.typography.labelSmall,
                    color = AquaCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Error Banner (surfaces genuine AI/App Check errors transparently)
        AnimatedVisibility(visible = errorMessage != null) {
            Surface(
                onClick = onDismissError,
                shape = RoundedCornerShape(14.dp),
                color = StatusCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = StatusCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusCoral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Chat Transcript
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && streamingText == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GlassSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = GlacialMint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Hala is ready",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GlacialMint
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.hala_welcome_prompt),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    sender = msg.parsedSender,
                    text = msg.content
                )
            }

            if (streamingText != null) {
                item {
                    ChatBubble(
                        sender = MessageSender.HALA,
                        text = streamingText,
                        isStreaming = true
                    )
                }
            } else if (stageState == HalaStageState.THINKING) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AquaCyan,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Hala is thinking…",
                            style = MaterialTheme.typography.bodySmall,
                            color = AquaCyan
                        )
                    }
                }
            }
        }

        // Quick Suggestion Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            items(QUICK_PROMPTS) { prompt ->
                SuggestionChip(
                    onClick = { onSendPrompt(prompt) },
                    label = {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = GlassSurface.copy(alpha = 0.8f)
                    ),
                    border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("hala_chip_${prompt.take(12).lowercase().replace(" ", "_")}")
                )
            }
        }

        // Input Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp, top = 4.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.hala_input_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GlassSurface.copy(alpha = 0.9f),
                    unfocusedContainerColor = GlassSurface.copy(alpha = 0.7f),
                    focusedBorderColor = AquaCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (draft.isNotBlank() && stageState != HalaStageState.THINKING) {
                            onSendPrompt(draft)
                            draft = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hala_message_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = {
                    if (draft.isNotBlank() && stageState != HalaStageState.THINKING) {
                        onSendPrompt(draft)
                        draft = ""
                    }
                },
                shape = CircleShape,
                color = if (draft.isNotBlank() && stageState != HalaStageState.THINKING) AquaCyan else GlassSurfaceElevated,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("hala_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.hala_send_cd),
                        tint = if (draft.isNotBlank() && stageState != HalaStageState.THINKING) AbyssNavy else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    sender: MessageSender,
    text: String,
    isStreaming: Boolean = false
) {
    val isUser = sender == MessageSender.USER
    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) Color.Transparent else GlassSurface.copy(alpha = 0.9f),
            border = if (isUser) null else BorderStroke(
                1.dp,
                if (isStreaming) AquaCyan.copy(alpha = 0.8f) else GlassBorder.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .then(
                    if (isUser) {
                        Modifier.background(
                            Brush.horizontalGradient(listOf(Color(0xFF0284C7), AquaCyan)),
                            RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = 18.dp,
                                bottomEnd = 4.dp
                            )
                        )
                    } else Modifier
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = if (isUser) "You" else "Hala · AI Host",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUser) AbyssNavy.copy(alpha = 0.78f) else GlacialMint
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) AbyssNavy else MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
