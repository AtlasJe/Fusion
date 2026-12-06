package com.atlas.fusion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

private val Ink = Color(0xFF0E1411)
private val Panel = Color(0xFF171F1B)
private val PanelRaised = Color(0xFF202B25)
private val Mint = Color(0xFF91E9B9)
private val TextMain = Color(0xFFE9F1EB)
private val TextMuted = Color(0xFFAAB7AE)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(14, 20, 17)
        window.navigationBarColor = android.graphics.Color.rgb(14, 20, 17)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Mint,
                onPrimary = Color(0xFF082216),
                secondary = Color(0xFFB9D3C2),
                background = Ink,
                surface = Panel,
                surfaceVariant = PanelRaised,
                onBackground = TextMain,
                onSurface = TextMain,
                onSurfaceVariant = TextMuted,
            )) {
                val fusionViewModel: FusionViewModel = viewModel()
                FusionApp(fusionViewModel)
            }
        }
    }
}

@Composable
private fun FusionApp(viewModel: FusionViewModel) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var draft by rememberSaveable { mutableStateOf("") }
    var imagePrompt by rememberSaveable { mutableStateOf("Describe this image and read any visible text.") }
    var showClearDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.attachImage(uri)
    }
    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importModel(uri)
    }

    Scaffold(
        containerColor = Ink,
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            NavigationBar(containerColor = Panel, windowInsets = WindowInsets.navigationBars) {
                val tabs = listOf(
                    Triple(FusionTab.CHAT, "Chat", Icons.Outlined.ChatBubbleOutline),
                    Triple(FusionTab.CODE, "Code", Icons.Outlined.Code),
                    Triple(FusionTab.VISION, "Vision", Icons.Outlined.Visibility),
                    Triple(FusionTab.MODELS, "Models", Icons.Outlined.Memory),
                )
                tabs.forEach { (tab, label, icon) ->
                    NavigationBarItem(
                        selected = ui.tab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .background(Ink),
        ) {
            Header(
                tab = ui.tab,
                loadedModelName = ui.loadedModelName,
                hasMessages = ui.messages.isNotEmpty(),
                onClear = { showClearDialog = true },
            )
            when (ui.tab) {
                FusionTab.CHAT, FusionTab.CODE -> ChatScreen(
                    ui = ui,
                    isCode = ui.tab == FusionTab.CODE,
                    draft = draft,
                    onDraft = { draft = it },
                    onSend = {
                        viewModel.sendMessage(draft)
                        draft = ""
                    },
                    onStop = viewModel::stopGeneration,
                    onToggleSearch = viewModel::toggleWebSearch,
                    onModels = { viewModel.selectTab(FusionTab.MODELS) },
                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                )
                FusionTab.VISION -> VisionScreen(
                    ui = ui,
                    prompt = imagePrompt,
                    onPrompt = { imagePrompt = it },
                    onChooseImage = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onRemoveImage = viewModel::removeImage,
                    onAnalyze = { viewModel.sendMessage(imagePrompt) },
                    onStop = viewModel::stopGeneration,
                    onModels = { viewModel.selectTab(FusionTab.MODELS) },
                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                )
                FusionTab.MODELS -> ModelsScreen(
                    ui = ui,
                    onDownload = viewModel::downloadModel,
                    onCancelDownload = viewModel::cancelDownload,
                    onLoad = viewModel::loadModel,
                    onImport = { modelPicker.launch(arrayOf("*/*")) },
                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                )
            }
        }
    }
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear chat history?") },
            text = { Text("This removes Fusion's saved conversation from this device. Downloaded models will stay.") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearChat(); showClearDialog = false }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Keep it") } },
            containerColor = Panel,
        )
    }
}

@Composable
private fun Header(tab: FusionTab, loadedModelName: String?, hasMessages: Boolean, onClear: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("FUSION", fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp, color = TextMain)
            Spacer(Modifier.weight(1f))
            Surface(color = Color(0xFF23382C), shape = CircleShape) {
                Text("LOCAL FIRST", modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            if (hasMessages && tab != FusionTab.MODELS) {
                TextButton(onClick = onClear, modifier = Modifier.padding(start = 4.dp)) { Text("Clear", color = TextMuted) }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = when (tab) {
                FusionTab.CHAT -> "Private, on-device chat"
                FusionTab.CODE -> "A coding partner running on your device"
                FusionTab.VISION -> "Understand images without uploading them"
                FusionTab.MODELS -> "Choose, download, and manage local models"
            },
            color = TextMuted,
            fontSize = 13.sp,
        )
        if (!loadedModelName.isNullOrBlank()) {
            Text("Active model · $loadedModelName", color = Mint, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

@Composable
private fun ChatScreen(
    ui: FusionState,
    isCode: Boolean,
    draft: String,
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onModels: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        ModelStatusCard(ui = ui, onModels = onModels)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Search the web", color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Only the search query goes to DuckDuckGo; your local chat stays on-device.", color = TextMuted, fontSize = 10.sp, lineHeight = 13.sp)
                }
                Switch(checked = ui.webSearchEnabled, onCheckedChange = onToggleSearch)
            }
        }
        if (isCode) {
            Text("Code agent uses your selected local model with a coding-focused prompt.", color = TextMuted, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp, top = 7.dp))
        }
        MessageList(ui = ui, onOpenUrl = onOpenUrl, modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp), codeStyle = isCode)
        Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraft,
                modifier = Modifier.weight(1f),
                placeholder = { Text(if (isCode) "Ask for code or debugging help…" else "Message Fusion…", color = TextMuted) },
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (!ui.busy) onSend() }),
            )
            if (ui.busy) {
                OutlinedButton(onClick = onStop, modifier = Modifier.height(52.dp)) { Text("Stop") }
            } else {
                Button(onClick = onSend, enabled = draft.isNotBlank() && ui.loadedKind == ModelKind.TEXT, modifier = Modifier.height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Send") }
            }
        }
    }
}

@Composable
private fun ModelStatusCard(ui: FusionState, onModels: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = PanelRaised), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (ui.loadedKind == ModelKind.TEXT) "LOCAL MODEL READY" else "LOCAL MODEL NEEDED", color = if (ui.loadedKind == ModelKind.TEXT) Mint else TextMuted, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp)
                Text(ui.status, color = TextMain, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            if (ui.loadedKind != ModelKind.TEXT) {
                FilledTonalButton(onClick = onModels, modifier = Modifier.padding(start = 8.dp)) { Text("Models") }
            }
        }
    }
}

@Composable
private fun MessageList(ui: FusionState, onOpenUrl: (String) -> Unit, modifier: Modifier = Modifier, codeStyle: Boolean = false) {
    val listState = rememberLazyListState()
    LaunchedEffect(ui.messages.size, ui.messages.lastOrNull()?.text?.length) {
        if (ui.messages.isNotEmpty()) listState.animateScrollToItem(ui.messages.lastIndex)
    }
    LazyColumn(modifier = modifier, state = listState, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        if (ui.messages.isEmpty()) {
            item {
                EmptyState(
                    title = when (ui.tab) {
                        FusionTab.CODE -> "Build something with your local coding agent"
                        FusionTab.VISION -> "Pick an image and ask about it"
                        else -> "Your local AI starts here"
                    },
                    body = "Download a model once. Chat and code run on your tablet; web search is optional and off until you turn it on.",
                )
            }
        }
        items(ui.messages, key = { it.id }) { message ->
            MessageBubble(message = message, onOpenUrl = onOpenUrl, codeStyle = codeStyle)
        }
        if (ui.busy) {
            item {
                Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Mint)
                    Text(if (ui.tab == FusionTab.VISION) " Analyzing locally…" else " Thinking on-device…", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, onOpenUrl: (String) -> Unit, codeStyle: Boolean) {
    val isUser = message.role == "user"
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Surface(
            color = if (isUser) Color(0xFF25392D) else Panel,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (isUser) 18.dp else 5.dp, bottomEnd = if (isUser) 5.dp else 18.dp),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 0.96f),
        ) {
            Text(
                text = message.text.ifBlank { "…" },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                color = TextMain,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontFamily = if (codeStyle && !isUser) FontFamily.Monospace else FontFamily.Default,
            )
        }
        if (!isUser && message.sources.isNotEmpty()) {
            Column(Modifier.fillMaxWidth(0.96f).padding(top = 5.dp, start = 4.dp)) {
                Text("SOURCES", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Mint)
                message.sources.forEachIndexed { index, source ->
                    TextButton(onClick = { onOpenUrl(source.url) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) {
                            Text("[${index + 1}] ${source.title}", color = Mint, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (source.snippet.isNotBlank()) Text(source.snippet, color = TextMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisionScreen(
    ui: FusionState,
    prompt: String,
    onPrompt: (String) -> Unit,
    onChooseImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onAnalyze: () -> Unit,
    onStop: () -> Unit,
    onModels: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        ModelStatusCard(ui = ui, onModels = onModels)
        if (ui.imageBitmap != null) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Image(bitmap = ui.imageBitmap.asImageBitmap(), contentDescription = "Selected image", modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)))
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ui.imageName ?: "Image attached", color = TextMuted, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = onRemoveImage) { Text("Remove") }
                    }
                }
            }
        } else {
            EmptyState("Your image stays on this device", "Choose a photo or screenshot. Fusion compresses it for local analysis and does not upload it.", Modifier.padding(top = 8.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onChooseImage, modifier = Modifier.weight(1f)) { Text(if (ui.imageBitmap == null) "Choose image" else "Change image") }
            if (ui.busy) OutlinedButton(onClick = onStop) { Text("Stop") }
        }
        OutlinedTextField(
            value = prompt,
            onValueChange = onPrompt,
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            label = { Text("What should the vision agent do?") },
            maxLines = 3,
            shape = RoundedCornerShape(16.dp),
        )
        Button(onClick = onAnalyze, enabled = ui.imageBytes != null && !ui.busy, modifier = Modifier.fillMaxWidth().padding(top = 7.dp)) { Text("Analyze on-device") }
        MessageList(ui = ui, onOpenUrl = onOpenUrl, modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 7.dp))
    }
}

@Composable
private fun ModelsScreen(
    ui: FusionState,
    onDownload: (ModelSpec) -> Unit,
    onCancelDownload: () -> Unit,
    onLoad: (ModelSpec) -> Unit,
    onImport: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = PanelRaised), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Models run locally", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Model files are downloaded only when you choose them. They can be several gigabytes and are stored in Fusion's private app storage.", color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 5.dp))
                    Text("Recommended for an 8 GB tablet: start with Qwen3 1.7B or 4B. The 8B model is heavy and may run out of memory.", color = Mint, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 7.dp))
                }
            }
        }
        items(ui.models, key = { it.id }) { model ->
            val ready = model.id in ui.downloadedIds
            val downloading = ui.downloadId == model.id
            ModelCard(
                model = model,
                ready = ready,
                loaded = ui.loadedModelId == model.id,
                downloading = downloading,
                progress = ui.downloadProgress,
                progressText = ui.downloadText,
                busy = ui.busy || (ui.downloadId != null && !downloading),
                onDownload = { onDownload(model) },
                onCancel = onCancelDownload,
                onLoad = { onLoad(model) },
                onOpenUrl = onOpenUrl,
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Gemma and other GGUF models", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Import a .gguf file after accepting its model terms. Gemma weights use Google's Gemma Terms and Hugging Face may require sign-in; Fusion does not fetch gated Gemma files for you.", color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        OutlinedButton(onClick = onImport, enabled = !ui.importBusy) { Text(if (ui.importBusy) "Importing…" else "Import GGUF") }
                        TextButton(onClick = { onOpenUrl("https://ai.google.dev/gemma/terms") }) { Text("Gemma terms") }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Privacy", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Chat and image inference stay on-device. Web search is optional; when enabled, the question is sent to DuckDuckGo and the returned links are shown as sources.", color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ModelCard(
    model: ModelSpec,
    ready: Boolean,
    loaded: Boolean,
    downloading: Boolean,
    progress: Float,
    progressText: String,
    busy: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onLoad: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(model.tier, color = Mint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
                if (model.totalBytes > 0L) Text(formatBytes(model.totalBytes), color = TextMuted, fontSize = 10.sp)
            }
            Text(model.name, color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            Text(model.description, color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 4.dp))
            if (model.memoryWarning != null) {
                Text(model.memoryWarning, color = Color(0xFFFFCF86), fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 6.dp))
            }
            if (model.sourceUrl.isNotBlank()) {
                TextButton(onClick = { onOpenUrl(model.sourceUrl) }, modifier = Modifier.padding(top = 1.dp)) { Text("Model card · ${model.license}", color = Mint, fontSize = 10.sp) }
            } else {
                Text("${model.license} · Imported file", color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 7.dp))
            }
            if (downloading) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 5.dp), color = Mint)
                Text(progressText, color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                OutlinedButton(onClick = onCancel, modifier = Modifier.padding(top = 5.dp)) { Text("Pause") }
            } else if (ready) {
                Button(onClick = onLoad, enabled = !busy && !loaded, modifier = Modifier.padding(top = 5.dp)) {
                    Text(if (loaded) "Loaded" else "Load model")
                }
            } else if (!model.localOnly) {
                Button(onClick = onDownload, enabled = !busy && model.modelUrl != null, modifier = Modifier.padding(top = 5.dp)) { Text("Download model files") }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(title, color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
