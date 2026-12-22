package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.MaviDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.PlaceholderAiRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatWorkspaceScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.theme.MaviAiTheme
import com.example.ui.viewmodel.AuthSessionState
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.MainViewModel

private enum class AppRoute {
    CHAT,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaviAppRoot()
        }
    }
}

@Composable
private fun MaviAppRoot() {
    val mainViewModel: MainViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = MaviDatabase.getInstance(app)
                val prefs = PreferencesRepository(app)
                val authRepo = AuthRepository(db.maviDao(), prefs)
                MainViewModel(authRepo, prefs)
            }
        }
    )

    val sessionState by mainViewModel.sessionState.collectAsStateWithLifecycle()
    val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
    val preferredLanguage by mainViewModel.preferredLanguage.collectAsStateWithLifecycle()
    val authLoading by mainViewModel.authLoading.collectAsStateWithLifecycle()
    val authError by mainViewModel.authError.collectAsStateWithLifecycle()
    val profileFeedback by mainViewModel.profileFeedback.collectAsStateWithLifecycle()

    MaviAiTheme(themeMode = themeMode) {
        when (val session = sessionState) {
            AuthSessionState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            AuthSessionState.Unauthenticated -> {
                AuthScreen(
                    isLoading = authLoading,
                    errorMessage = authError,
                    onClearError = mainViewModel::clearAuthError,
                    onLogin = mainViewModel::login,
                    onSignUp = mainViewModel::signUp
                )
            }

            is AuthSessionState.Authenticated -> {
                val user = session.user
                key(user.id) {
                    var currentRoute by rememberSaveable { mutableStateOf(AppRoute.CHAT) }
                    val chatViewModel: ChatViewModel = viewModel(
                        key = user.id,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = MaviDatabase.getInstance(app)
                                val chatRepo = ChatRepository(db.maviDao())
                                val aiRepo = PlaceholderAiRepository()
                                ChatViewModel(
                                    userId = user.id,
                                    chatRepository = chatRepo,
                                    aiRepository = aiRepo
                                )
                            }
                        }
                    )

                    val conversations by chatViewModel.filteredConversations.collectAsStateWithLifecycle()
                    val activeConversationId by chatViewModel.activeConversationId.collectAsStateWithLifecycle()
                    val messages by chatViewModel.messages.collectAsStateWithLifecycle()
                    val streamingText by chatViewModel.streamingText.collectAsStateWithLifecycle()
                    val isGenerating by chatViewModel.isGenerating.collectAsStateWithLifecycle()
                    val searchQuery by chatViewModel.searchQuery.collectAsStateWithLifecycle()
                    val selectedCapability by chatViewModel.selectedCapability.collectAsStateWithLifecycle()
                    val pendingAttachments by chatViewModel.pendingAttachments.collectAsStateWithLifecycle()
                    val chatError by chatViewModel.errorMessage.collectAsStateWithLifecycle()

                    when (currentRoute) {
                        AppRoute.CHAT -> {
                            ChatWorkspaceScreen(
                                user = user,
                                conversations = conversations,
                                activeConversationId = activeConversationId,
                                messages = messages,
                                streamingText = streamingText,
                                isGenerating = isGenerating,
                                searchQuery = searchQuery,
                                selectedCapability = selectedCapability,
                                pendingAttachments = pendingAttachments,
                                themeMode = themeMode,
                                preferredLanguage = preferredLanguage,
                                errorMessage = chatError,
                                onClearError = chatViewModel::clearError,
                                onSearchQueryChange = chatViewModel::updateSearchQuery,
                                onNewChat = chatViewModel::startNewChat,
                                onSelectConversation = chatViewModel::selectConversation,
                                onRenameConversation = chatViewModel::renameConversation,
                                onDeleteConversation = chatViewModel::deleteConversation,
                                onClearAllHistory = chatViewModel::clearAllHistory,
                                onSendMessage = chatViewModel::sendMessage,
                                onStopGenerating = chatViewModel::stopGenerating,
                                onRegenerateMessage = chatViewModel::regenerateMessage,
                                onDeleteMessage = chatViewModel::deleteMessage,
                                onSelectCapability = chatViewModel::selectCapability,
                                onAddAttachment = chatViewModel::addAttachment,
                                onRemoveAttachment = chatViewModel::removeAttachment,
                                onToggleTheme = mainViewModel::toggleQuickTheme,
                                onChangeLanguage = mainViewModel::setPreferredLanguage,
                                onOpenSettings = {
                                    mainViewModel.clearProfileFeedback()
                                    currentRoute = AppRoute.SETTINGS
                                }
                            )
                        }

                        AppRoute.SETTINGS -> {
                            ProfileAndSettingsScreen(
                                user = user,
                                themeMode = themeMode,
                                preferredLanguage = preferredLanguage,
                                feedbackMessage = profileFeedback,
                                onClearFeedback = mainViewModel::clearProfileFeedback,
                                onUpdateProfile = { newName, newEmail, newAvatar ->
                                    mainViewModel.updateProfile(user.id, newName, newEmail, newAvatar)
                                },
                                onChangeTheme = mainViewModel::setThemeMode,
                                onChangeLanguage = mainViewModel::setPreferredLanguage,
                                onClearAllHistory = chatViewModel::clearAllHistory,
                                onLogout = mainViewModel::logout,
                                onNavigateBack = { currentRoute = AppRoute.CHAT }
                            )
                        }
                    }
                }
            }
        }
    }
}
