package com.atlas.fusion

import android.os.Bundle
import android.os.Build
import android.view.View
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalUriHandler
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
        hideDeviceSystemUi()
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

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideDeviceSystemUi()
    }

    private fun hideDeviceSystemUi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(android.view.WindowInsets.Type.systemBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }
}

@Composable
private fun FusionApp(viewModel: FusionViewModel) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val quickSwitchModels = ui.models.filter { it.id in ui.downloadedIds }
    var draft by rememberSaveable { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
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
                loadedModelId = ui.loadedModelId,
                quickModels = quickSwitchModels,
                modelBusy = ui.busy,
                hasMessages = ui.messages.isNotEmpty(),
                onLoadModel = viewModel::loadModel,
                onClear = { showClearDialog = true },
            )
            when (ui.tab) {
                FusionTab.CHAT -> ChatScreen(
                    ui = ui,
                    draft = draft,
                    onDraft = { draft = it },
                    onSend = {
                        viewModel.sendMessage(draft)
                        draft = ""
                    },
                    onAttachImage = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onRemoveImage = viewModel::removeImage,
                    onNewChat = { viewModel.newChat(); draft = "" },
                    onSelectChat = { id -> viewModel.selectChat(id); draft = "" },
                    onStop = viewModel::stopGeneration,
                    onToggleSearch = viewModel::toggleWebSearch,
                    onModels = { viewModel.selectTab(FusionTab.MODELS) },
                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                )
                FusionTab.MODELS -> ModelsScreen(
                    ui = ui,
                    onDownload = viewModel::downloadModel,
                    onCancelDownload = viewModel::cancelDownload,
                    onLoad = viewModel::loadModel,
                    onImport = { modelPicker.launch(arrayOf("*/*")) },
                    onSearchOnline = viewModel::searchOnlineModels,
                    onModelSearchQuery = viewModel::updateModelSearchQuery,
                    onInspectOnlineModel = viewModel::inspectOnlineModel,
                    onAddOnlineModel = viewModel::addOnlineModel,
                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                )
            }
        }
    }
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear this chat?") },
            text = { Text("This removes the current conversation from this device. Other chats and downloaded models will stay.") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearChat(); showClearDialog = false }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Keep it") } },
            containerColor = Panel,
        )
    }
}

@Composable
private fun Header(
    tab: FusionTab,
    loadedModelName: String?,
    loadedModelId: String?,
    quickModels: List<ModelSpec>,
    modelBusy: Boolean,
    hasMessages: Boolean,
    onLoadModel: (ModelSpec) -> Unit,
    onClear: () -> Unit,
) {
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
                FusionTab.MODELS -> "Choose, download, and manage local models"
            },
            color = TextMuted,
            fontSize = 13.sp,
        )
        if (!loadedModelName.isNullOrBlank()) {
            Text("Active model · $loadedModelName", color = Mint, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
        }
        if (tab != FusionTab.MODELS && quickModels.isNotEmpty()) {
            QuickModelPicker(loadedModelName, loadedModelId, quickModels, modelBusy, onLoadModel)
        }
    }
}

@Composable
private fun QuickModelPicker(
    loadedModelName: String?,
    loadedModelId: String?,
    models: List<ModelSpec>,
    busy: Boolean,
    onSelect: (ModelSpec) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = !busy, modifier = Modifier.padding(top = 1.dp)) {
            Text(
                if (loadedModelName.isNullOrBlank()) "Load a downloaded model" else "Choose another downloaded model",
                color = Mint,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            models.forEach { model ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(model.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (model.id == loadedModelId) "Currently loaded · ${model.kind.name.lowercase(Locale.US)}"
                                else "${model.kind.name.lowercase(Locale.US)} · ${formatBytes(model.totalBytes)}",
                                color = TextMuted,
                                fontSize = 10.sp,
                            )
                        }
                    },
                    enabled = !busy && model.id != loadedModelId,
                    onClick = { expanded = false; onSelect(model) },
                )
            }
        }
    }
}

@Composable
private fun ChatScreen(
    ui: FusionState,
    draft: String,
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
    onAttachImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onNewChat: () -> Unit,
    onSelectChat: (String) -> Unit,
    onStop: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onModels: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    var chatMenuOpen by remember { mutableStateOf(false) }
    val activeChatTitle = ui.conversations.firstOrNull { it.id == ui.activeConversationId }?.title ?: "New chat"
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                TextButton(onClick = { chatMenuOpen = true }, enabled = !ui.busy) {
                    Text("Chats · $activeChatTitle", color = TextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(expanded = chatMenuOpen, onDismissRequest = { chatMenuOpen = false }) {
                    ui.conversations.forEach { conversation ->
                        DropdownMenuItem(
                            text = { Text(conversation.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            enabled = !ui.busy && conversation.id != ui.activeConversationId,
                            onClick = { chatMenuOpen = false; onSelectChat(conversation.id) },
                        )
                    }
                }
            }
            IconButton(onClick = onNewChat, enabled = !ui.busy) {
                Icon(Icons.Outlined.Add, contentDescription = "New chat", tint = Mint)
            }
        }
        ModelStatusCard(ui = ui, requiredKind = ModelKind.TEXT, onModels = onModels)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Search the web", color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("The query goes to DuckDuckGo; Fusion reads result pages before showing them. Your chat history stays on-device.", color = TextMuted, fontSize = 10.sp, lineHeight = 13.sp)
                }
                IconButton(onClick = { onToggleSearch(!ui.webSearchEnabled) }) {
                    Icon(
                        Icons.Outlined.Language,
                        contentDescription = if (ui.webSearchEnabled) "Web search on; tap to turn off" else "Web search off; tap to turn on",
                        tint = if (ui.webSearchEnabled) Mint else TextMuted,
                        modifier = Modifier.size(27.dp),
                    )
                }
            }
        }
        if (ui.imageBitmap != null) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(top = 7.dp)) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(bitmap = ui.imageBitmap.asImageBitmap(), contentDescription = "Attached image preview", modifier = Modifier.size(46.dp).clip(RoundedCornerShape(9.dp)))
                    Text(ui.imageName ?: "Image attached", color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    TextButton(onClick = onRemoveImage, enabled = !ui.busy) { Text("Remove") }
                }
            }
        }
        MessageList(ui = ui, onOpenUrl = onOpenUrl, modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp))
        Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onAttachImage, enabled = !ui.busy, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Image, contentDescription = "Attach an image", tint = if (ui.imageBitmap == null) TextMuted else Mint)
            }
            OutlinedTextField(
                value = draft,
                onValueChange = onDraft,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message Fusion…", color = TextMuted) },
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (!ui.busy) onSend() }),
            )
            if (ui.busy) {
                OutlinedButton(onClick = onStop, modifier = Modifier.height(52.dp)) { Text("Stop") }
            } else {
                Button(onClick = onSend, enabled = ui.imageBytes != null || (draft.isNotBlank() && ui.loadedKind == ModelKind.TEXT), modifier = Modifier.height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Send") }
            }
        }
    }
}

@Composable
private fun ModelStatusCard(ui: FusionState, requiredKind: ModelKind, onModels: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = PanelRaised), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (ui.loadedKind == requiredKind) "LOCAL MODEL READY" else "LOCAL MODEL NEEDED", color = if (ui.loadedKind == requiredKind) Mint else TextMuted, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp)
                Text(ui.status, color = TextMain, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            if (ui.loadedKind != requiredKind) {
                FilledTonalButton(onClick = onModels, modifier = Modifier.padding(start = 8.dp)) { Text("Models") }
            }
        }
    }
}

@Composable
private fun MessageList(ui: FusionState, onOpenUrl: (String) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(ui.messages.size, ui.messages.lastOrNull()?.text?.length) {
        if (ui.messages.isNotEmpty()) listState.animateScrollToItem(ui.messages.lastIndex)
    }
    LazyColumn(modifier = modifier, state = listState, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        if (ui.messages.isEmpty()) {
            item {
                EmptyState(
                    title = "Your local AI starts here",
                    body = "Your chats are saved separately on this device. Download a text model to chat, or attach an image to use a vision model. Web search is optional and off until you turn it on.",
                )
            }
        }
        items(ui.messages, key = { it.id }) { message ->
            MessageBubble(message = message, onOpenUrl = onOpenUrl)
        }
        if (ui.busy) {
            item {
                Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Mint)
                    Text(if (ui.imageBytes != null) " Analyzing the attached image locally…" else " Thinking on-device…", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, onOpenUrl: (String) -> Unit) {
    val isUser = message.role == "user"
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Surface(
            color = if (isUser) Color(0xFF25392D) else Panel,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (isUser) 18.dp else 5.dp, bottomEnd = if (isUser) 5.dp else 18.dp),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 0.96f),
        ) {
            Text(
                text = formatChatMessage(message),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                color = TextMain,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        }
        val consultedPages = message.sources.filter { it.consulted }
        if (!isUser && consultedPages.isNotEmpty()) {
            Column(Modifier.fillMaxWidth(0.96f).padding(top = 5.dp, start = 4.dp)) {
                Text("CONSULTED PAGES", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Mint)
                consultedPages.forEachIndexed { index, source ->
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
private fun ModelsScreen(
    ui: FusionState,
    onDownload: (ModelSpec) -> Unit,
    onCancelDownload: () -> Unit,
    onLoad: (ModelSpec) -> Unit,
    onImport: () -> Unit,
    onSearchOnline: () -> Unit,
    onModelSearchQuery: (String) -> Unit,
    onInspectOnlineModel: (HubModel) -> Unit,
    onAddOnlineModel: (HubModel, HubModelFile) -> Unit,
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
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(13.dp)) {
                    Text("Search Hugging Face models", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Find public GGUF text models beyond the starter list. Only your search words go to Hugging Face; chat history is not sent.", color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 4.dp))
                    OutlinedTextField(
                        value = ui.modelSearchQuery,
                        onValueChange = onModelSearchQuery,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        placeholder = { Text("Try: Llama, Qwen, Mistral…") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchOnline() }),
                    )
                    Button(onClick = onSearchOnline, enabled = ui.modelSearchQuery.isNotBlank() && !ui.modelSearchBusy, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(if (ui.modelSearchBusy) "Searching…" else "Search public models")
                    }
                    Text("Review each model card and license before downloading. Large GGUF files may not fit in tablet memory.", color = Color(0xFFFFCF86), fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
        if (ui.modelSearchResults.isNotEmpty()) {
            item { Text("ONLINE RESULTS · ${ui.modelSearchResults.size}", color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 4.dp, top = 3.dp)) }
        }
        items(ui.modelSearchResults, key = { "hub:${it.id}" }) { model ->
            HubModelResultCard(
                model = model,
                expanded = ui.inspectingModelId == model.id,
                files = if (ui.inspectingModelId == model.id) ui.modelFiles else emptyList(),
                loadingFiles = ui.modelFilesBusy && ui.inspectingModelId == model.id,
                onInspect = { onInspectOnlineModel(model) },
                onAdd = { file -> onAddOnlineModel(model, file) },
                onOpenUrl = onOpenUrl,
            )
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
private fun HubModelResultCard(
    model: HubModel,
    expanded: Boolean,
    files: List<HubModelFile>,
    loadingFiles: Boolean,
    onInspect: () -> Unit,
    onAdd: (HubModelFile) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(13.dp)) {
            Text(model.id, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("${model.downloads} downloads · ${model.likes} likes · ${model.license}", color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 5.dp)) {
                Button(onClick = onInspect, enabled = !loadingFiles) { Text(if (expanded) "Refresh files" else "Choose GGUF file") }
                TextButton(onClick = { onOpenUrl("https://huggingface.co/${model.id}") }) { Text("Model card") }
            }
            if (expanded && loadingFiles) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), color = Mint)
                Text("Loading file sizes…", color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
            } else if (expanded && files.isEmpty()) {
                Text("No compatible text GGUF files found.", color = TextMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
            } else if (expanded) {
                files.take(32).forEach { file ->
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 6.dp)) {
                            Text(file.path.substringAfterLast('/'), color = TextMain, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (file.sizeBytes > 0) formatBytes(file.sizeBytes) else "Size unknown", color = TextMuted, fontSize = 9.sp)
                        }
                        OutlinedButton(onClick = { onAdd(file) }) { Text("Add") }
                    }
                }
                if (files.size > 32) Text("Showing the first 32 GGUF files; refine the model search to see other repositories.", color = TextMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 5.dp))
            }
        }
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
