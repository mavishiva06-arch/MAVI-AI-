package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AiCapabilityMode
import com.example.data.model.AppLanguage
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MessageRole
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.ui.components.ChatComposer
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.ChatSidebarContent
import com.example.ui.components.MaviLogoBadge
import com.example.ui.components.PreviewModeBanner
import com.example.ui.theme.MaviTheme
import kotlinx.coroutines.launch

@Composable
fun ChatWorkspaceScreen(
    user: UserProfile,
    conversations: List<Conversation>,
    activeConversationId: String?,
    messages: List<ChatMessage>,
    streamingText: String?,
    isGenerating: Boolean,
    searchQuery: String,
    selectedCapability: AiCapabilityMode,
    pendingAttachments: List<ChatAttachment>,
    themeMode: ThemeMode,
    preferredLanguage: AppLanguage,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onClearAllHistory: () -> Unit,
    onSendMessage: (String, AppLanguage) -> Unit,
    onStopGenerating: () -> Unit,
    onRegenerateMessage: (ChatMessage, AppLanguage) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSelectCapability: (AiCapabilityMode) -> Unit,
    onAddAttachment: (ChatAttachment) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var renameTarget by remember { mutableStateOf<Conversation?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 840.dp

        val sidebarContent: @Composable () -> Unit = {
            ChatSidebarContent(
                user = user,
                conversations = conversations,
                activeConversationId = activeConversationId,
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                onNewChat = {
                    onNewChat()
                    if (!isWideLayout) scope.launch { drawerState.close() }
                },
                onSelectConversation = { id ->
                    onSelectConversation(id)
                    if (!isWideLayout) scope.launch { drawerState.close() }
                },
                onRenameConversation = { conv -> renameTarget = conv },
                onDeleteConversation = { conv -> onDeleteConversation(conv.id) },
                onClearAllHistory = { showClearConfirm = true },
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenSettings = {
                    if (!isWideLayout) scope.launch { drawerState.close() }
                    onOpenSettings()
                }
            )
        }

        if (isWideLayout) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        modifier = Modifier.width(304.dp),
                        drawerContainerColor = MaviTheme.extended.sidebarBackground
                    ) {
                        sidebarContent()
                    }
                }
            ) {
                ChatMainPane(
                    showMenuButton = false,
                    onOpenDrawer = {},
                    messages = messages,
                    streamingText = streamingText,
                    isGenerating = isGenerating,
                    selectedCapability = selectedCapability,
                    pendingAttachments = pendingAttachments,
                    themeMode = themeMode,
                    preferredLanguage = preferredLanguage,
                    errorMessage = errorMessage,
                    onClearError = onClearError,
                    onNewChat = onNewChat,
                    onSendMessage = onSendMessage,
                    onStopGenerating = onStopGenerating,
                    onRegenerateMessage = onRegenerateMessage,
                    onDeleteMessage = onDeleteMessage,
                    onSelectCapability = onSelectCapability,
                    onAddAttachment = onAddAttachment,
                    onRemoveAttachment = onRemoveAttachment,
                    onToggleTheme = onToggleTheme,
                    onChangeLanguage = onChangeLanguage
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.widthIn(max = 310.dp),
                        drawerContainerColor = MaviTheme.extended.sidebarBackground
                    ) {
                        sidebarContent()
                    }
                }
            ) {
                ChatMainPane(
                    showMenuButton = true,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    messages = messages,
                    streamingText = streamingText,
                    isGenerating = isGenerating,
                    selectedCapability = selectedCapability,
                    pendingAttachments = pendingAttachments,
                    themeMode = themeMode,
                    preferredLanguage = preferredLanguage,
                    errorMessage = errorMessage,
                    onClearError = onClearError,
                    onNewChat = onNewChat,
                    onSendMessage = onSendMessage,
                    onStopGenerating = onStopGenerating,
                    onRegenerateMessage = onRegenerateMessage,
                    onDeleteMessage = onDeleteMessage,
                    onSelectCapability = onSelectCapability,
                    onAddAttachment = onAddAttachment,
                    onRemoveAttachment = onRemoveAttachment,
                    onToggleTheme = onToggleTheme,
                    onChangeLanguage = onChangeLanguage
                )
            }
        }
    }

    renameTarget?.let { target ->
        var updatedTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = updatedTitle,
                    onValueChange = { updatedTitle = it },
                    singleLine = true,
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameConversation(target.id, updatedTitle)
                        renameTarget = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Chat History?") },
            text = { Text("All saved conversations on this device will be permanently removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAllHistory()
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatMainPane(
    showMenuButton: Boolean,
    onOpenDrawer: () -> Unit,
    messages: List<ChatMessage>,
    streamingText: String?,
    isGenerating: Boolean,
    selectedCapability: AiCapabilityMode,
    pendingAttachments: List<ChatAttachment>,
    themeMode: ThemeMode,
    preferredLanguage: AppLanguage,
    errorMessage: String?,
    onClearError: () -> Unit,
    onNewChat: () -> Unit,
    onSendMessage: (String, AppLanguage) -> Unit,
    onStopGenerating: () -> Unit,
    onRegenerateMessage: (ChatMessage, AppLanguage) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSelectCapability: (AiCapabilityMode) -> Unit,
    onAddAttachment: (ChatAttachment) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var inputText by rememberSaveable { mutableStateOf("") }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }

    // SpeechRecognizer setup
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                scope.launch {
                    snackbarHostState.showSnackbar("Voice input did not detect speech. Try again.")
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    fun startSpeechDictation() {
        if (speechRecognizer == null) {
            scope.launch {
                snackbarHostState.showSnackbar("Speech recognition service is unavailable on this device.")
            }
            return
        }
        val locale = if (preferredLanguage == AppLanguage.HINDI) "hi-IN" else "en-IN"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        isListening = true
        speechRecognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechDictation()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission is required for voice input.")
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAddAttachment(
                ChatAttachment(
                    uriString = uri.toString(),
                    displayName = resolveDisplayName(context, uri, "Image attachment"),
                    isImage = true
                )
            )
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onAddAttachment(
                ChatAttachment(
                    uriString = uri.toString(),
                    displayName = resolveDisplayName(context, uri, "Document attachment"),
                    isImage = false
                )
            )
        }
    }

    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(errorMessage)
            onClearError()
        }
    }

    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + if (streamingText != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MaviLogoBadge(size = 28.dp)
                        Text(
                            text = "MAVI AI",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Box {
                            FilterChip(
                                selected = true,
                                onClick = { languageMenuExpanded = true },
                                label = {
                                    Text(
                                        text = preferredLanguage.badge,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("language_selector_chip")
                            )
                            DropdownMenu(
                                expanded = languageMenuExpanded,
                                onDismissRequest = { languageMenuExpanded = false }
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = { Text(lang.displayName) },
                                        onClick = {
                                            onChangeLanguage(lang)
                                            languageMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (showMenuButton) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = "Open chat history"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("topbar_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.LIGHT) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                            contentDescription = "Switch theme"
                        )
                    }
                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier.testTag("topbar_new_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddComment,
                            contentDescription = "New Chat"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 820.dp)
                    .fillMaxWidth()
            ) {
                PreviewModeBanner(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )

                if (messages.isEmpty() && streamingText == null) {
                    WelcomeDashboard(
                        language = preferredLanguage,
                        selectedCapability = selectedCapability,
                        onTryCapability = { mode ->
                            onSelectCapability(mode)
                            val starter = if (preferredLanguage == AppLanguage.HINDI) {
                                mode.samplePromptHi
                            } else {
                                mode.samplePromptEn
                            }
                            onSendMessage(starter, preferredLanguage)
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            ChatMessageBubble(
                                message = msg,
                                isStreaming = false,
                                onCopy = { text ->
                                    clipboard.setText(AnnotatedString(text))
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied to clipboard")
                                    }
                                },
                                onShare = { text ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "MAVI AI Response")
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share MAVI AI response")
                                    )
                                },
                                onRegenerate = {
                                    onRegenerateMessage(msg, preferredLanguage)
                                },
                                onDelete = {
                                    onDeleteMessage(msg.id)
                                }
                            )
                        }

                        if (streamingText != null) {
                            item(key = "streaming_assistant_bubble") {
                                ChatMessageBubble(
                                    message = ChatMessage(
                                        id = "streaming",
                                        conversationId = "",
                                        role = MessageRole.ASSISTANT,
                                        content = streamingText,
                                        isSamplePreview = true,
                                        createdAt = System.currentTimeMillis()
                                    ),
                                    isStreaming = true,
                                    onCopy = {},
                                    onShare = {},
                                    onRegenerate = {},
                                    onDelete = {}
                                )
                            }
                        }
                    }
                }
            }

            // Capability Mode Selector Strip + Floating Composer
            Column(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiCapabilityMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedCapability == mode,
                            onClick = { onSelectCapability(mode) },
                            label = {
                                Text(
                                    text = if (preferredLanguage == AppLanguage.HINDI) mode.hindiTitle else mode.title,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = capabilityIcon(mode),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                ChatComposer(
                    inputText = inputText,
                    onInputChange = { inputText = it },
                    attachments = pendingAttachments,
                    onRemoveAttachment = onRemoveAttachment,
                    onAttachClick = { showAttachmentSheet = true },
                    onMicClick = {
                        if (isListening) {
                            speechRecognizer?.stopListening()
                            isListening = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startSpeechDictation()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    isListening = isListening,
                    isGenerating = isGenerating,
                    onSend = {
                        val toSend = inputText
                        inputText = ""
                        onSendMessage(toSend, preferredLanguage)
                    },
                    onStopGenerating = onStopGenerating,
                    language = preferredLanguage
                )
            }
        }
    }

    if (showAttachmentSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add Attachment",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    onClick = {
                        showAttachmentSheet = false
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaviTheme.extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = MaviTheme.extended.brandAccent
                        )
                        Column {
                            Text("Choose Photo", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Pick an image using Android Photo Picker",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    onClick = {
                        showAttachmentSheet = false
                        documentPickerLauncher.launch(arrayOf("*/*"))
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaviTheme.extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaviTheme.extended.secondaryGlow
                        )
                        Column {
                            Text("Attach Document", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Select PDF, text, or code files",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun WelcomeDashboard(
    language: AppLanguage,
    selectedCapability: AiCapabilityMode,
    onTryCapability: (AiCapabilityMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = MaviTheme.extended
    val capabilities = AiCapabilityMode.entries

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            extended.brandAccent.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.background
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(vertical = 20.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaviLogoBadge(size = 64.dp)
                Text(
                    text = "MAVI AI",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (language == AppLanguage.HINDI) {
                        "आपका व्यक्तिगत AI सहायक • हिन्दी और English"
                    } else {
                        "Your Personal AI Assistant • English & हिन्दी"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = extended.brandAccent,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "CEO: GURJAR SHIVA MAVI • AUGARPUR",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Tap any capability below to start a conversation immediately",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Responsive 2-column grid of all 8 AI capabilities
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            capabilities.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { mode ->
                        val isSelected = mode == selectedCapability
                        Surface(
                            onClick = { onTryCapability(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("capability_card_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) extended.brandAccent else extended.subtleBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = capabilityIcon(mode),
                                    contentDescription = null,
                                    tint = extended.brandAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = if (language == AppLanguage.HINDI) mode.hindiTitle else mode.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun capabilityIcon(mode: AiCapabilityMode): ImageVector = when (mode) {
    AiCapabilityMode.GENERAL -> Icons.Outlined.AutoAwesome
    AiCapabilityMode.WRITING -> Icons.Outlined.EditNote
    AiCapabilityMode.CODE -> Icons.Outlined.Code
    AiCapabilityMode.TRANSLATE -> Icons.Outlined.Translate
    AiCapabilityMode.MATH -> Icons.Outlined.Calculate
    AiCapabilityMode.EDUCATION -> Icons.Outlined.School
    AiCapabilityMode.IDEAS -> Icons.Outlined.Lightbulb
    AiCapabilityMode.SUMMARIZE -> Icons.Outlined.Summarize
}

private fun resolveDisplayName(context: Context, uri: Uri, fallback: String): String {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIdx != -1) {
                cursor.getString(nameIdx)
            } else {
                fallback
            }
        } ?: fallback
    } catch (_: Exception) {
        fallback
    }
}
