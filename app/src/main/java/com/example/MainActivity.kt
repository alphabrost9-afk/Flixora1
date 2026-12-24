package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ContentCategories
import com.example.data.FlixoraRepository
import com.example.data.MediaContent
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.signOutFlixora
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.BlockedScreen
import com.example.ui.screens.CategoryScreen
import com.example.ui.screens.ContentDetailScreen
import com.example.ui.screens.CreateProfileScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.FlixoraBg
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraCyan
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraNavy
import com.example.ui.theme.FlixoraPurple
import com.example.ui.theme.FlixoraTextMuted
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTheme
import com.example.viewmodel.FlixoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            FlixoraTheme {
                FlixoraRoot()
            }
        }
    }
}

private enum class FlixoraTab(
    val route: String,
    val label: String,
    val iconFilled: ImageVector,
    val iconOutlined: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    MOVIES("movies", "Movies", Icons.Rounded.Movie, Icons.Outlined.Movie),
    ANIME("anime", "Anime", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    WEB_SERIES("web_series", "Series", Icons.Rounded.Tv, Icons.Outlined.Tv),
    SEARCH("search", "Search", Icons.Rounded.Search, Icons.Outlined.Search),
    PROFILE("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
private fun FlixoraRoot() {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    when {
        showSplash -> SplashScreen(onFinished = { showSplash = false })
        currentUser == null -> LoginScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        else -> {
            val user = currentUser!!
            key(user.uid) {
                AuthenticatedFlixoraShell(user = user)
            }
        }
    }
}

@Composable
private fun AuthenticatedFlixoraShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FlixoraViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                FlixoraViewModel(
                    repository = FlixoraRepository(db),
                    currentUserId = user.uid,
                    currentUserEmail = user.email,
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val performSignOut: () -> Unit = {
        signOutFlixora(credentialManager, scope)
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val contentState by viewModel.contentState.collectAsStateWithLifecycle()
    val seasonsState by viewModel.seasonsState.collectAsStateWithLifecycle()
    val episodesState by viewModel.episodesState.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val socialSettings by viewModel.socialSettingsState.collectAsStateWithLifecycle()
    val watchProgress by viewModel.watchProgressState.collectAsStateWithLifecycle()
    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(FlixoraTab.HOME) }
    var selectedCategoryOverlay by remember { mutableStateOf<String?>(null) }
    var selectedContentId by remember { mutableStateOf<String?>(null) }
    var viewedMemberProfile by remember { mutableStateOf<UserProfile?>(null) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var adminManageTarget by remember { mutableStateOf<MediaContent?>(null) }

    val allContent = (contentState as? UiState.Success)?.data ?: emptyList()
    val allSeasons = (seasonsState as? UiState.Success)?.data ?: emptyList()
    val allEpisodes = (episodesState as? UiState.Success)?.data ?: emptyList()
    val allMembers = (membersState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        containerColor = FlixoraBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        when (val pState = profileState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize().background(FlixoraBg), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FlixoraCyanLight)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().background(FlixoraBg).padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Unable to load profile", style = MaterialTheme.typography.headlineMedium, color = FlixoraTextPrimary)
                        Text(pState.message, style = MaterialTheme.typography.bodyMedium, color = FlixoraTextMuted)
                    }
                }
            }
            is UiState.Success -> {
                val myProfile = pState.data
                when {
                    // New user -> Create Profile screen
                    myProfile == null -> {
                        CreateProfileScreen(viewModel = viewModel, onSignOut = performSignOut)
                    }
                    // Blocked member -> Deny protected app features
                    myProfile.blocked -> {
                        BlockedScreen(onSignOut = performSignOut)
                    }
                    // Active Video Player Overlay
                    activePlayback != null -> {
                        VideoPlayerScreen(
                            playback = activePlayback!!,
                            viewModel = viewModel,
                            onClose = { viewModel.stopPlayback() }
                        )
                    }
                    // Admin Panel Overlay (verified hbpoint9@gmail.com only)
                    showAdminPanel -> {
                        BackHandler { showAdminPanel = false; adminManageTarget = null }
                        AdminPanelScreen(
                            viewModel = viewModel,
                            members = allMembers,
                            contentList = allContent,
                            seasons = allSeasons,
                            episodes = allEpisodes,
                            socialSettings = socialSettings,
                            initialManageContent = adminManageTarget,
                            onOpenMemberProfile = { member ->
                                showAdminPanel = false
                                viewedMemberProfile = member
                            },
                            onBackClick = { showAdminPanel = false; adminManageTarget = null }
                        )
                    }
                    // Viewing another member's profile
                    viewedMemberProfile != null -> {
                        BackHandler { viewedMemberProfile = null }
                        ProfileScreen(
                            profile = viewedMemberProfile!!,
                            isOwnProfile = viewedMemberProfile!!.uid == myProfile.uid,
                            socialSettings = socialSettings,
                            allMembers = allMembers,
                            viewModel = viewModel,
                            onOpenMemberProfile = { viewedMemberProfile = it },
                            onOpenAdminPanel = { viewedMemberProfile = null; showAdminPanel = true },
                            onSignOut = performSignOut,
                            showBackButton = true,
                            onBackClick = { viewedMemberProfile = null },
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        )
                    }
                    // Movie / Anime / Web Series Details Screen
                    selectedContentId != null -> {
                        BackHandler { selectedContentId = null }
                        val item = allContent.firstOrNull { it.contentId == selectedContentId }
                        ContentDetailScreen(
                            content = item,
                            seasons = allSeasons,
                            episodes = allEpisodes,
                            viewModel = viewModel,
                            onBackClick = { selectedContentId = null },
                            onPlayStream = { viewModel.startPlayback(it) },
                            onAdminManageClick = { target ->
                                selectedContentId = null
                                adminManageTarget = target
                                showAdminPanel = true
                            }
                        )
                    }
                    // Dedicated Category Listing Page pushed from Home
                    selectedCategoryOverlay != null -> {
                        BackHandler { selectedCategoryOverlay = null }
                        CategoryScreen(
                            initialCategory = selectedCategoryOverlay!!,
                            contentState = contentState,
                            onContentClick = { selectedContentId = it },
                            showBackButton = true,
                            onBackClick = { selectedCategoryOverlay = null },
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        )
                    }
                    // Main Tabbed App with 6-item Premium Bottom Navigation Bar
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(FlixoraBg)
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    FlixoraTab.HOME -> HomeScreen(
                                        contentState = contentState,
                                        watchProgress = watchProgress,
                                        userProfile = myProfile,
                                        isAdmin = viewModel.isAdmin,
                                        onSearchClick = { currentTab = FlixoraTab.SEARCH },
                                        onProfileClick = { currentTab = FlixoraTab.PROFILE },
                                        onAdminClick = { adminManageTarget = null; showAdminPanel = true },
                                        onContentClick = { selectedContentId = it },
                                        onCategoryClick = { selectedCategoryOverlay = it }
                                    )
                                    FlixoraTab.MOVIES -> CategoryScreen(
                                        initialCategory = ContentCategories.MOVIES,
                                        contentState = contentState,
                                        onContentClick = { selectedContentId = it }
                                    )
                                    FlixoraTab.ANIME -> CategoryScreen(
                                        initialCategory = ContentCategories.ANIME,
                                        contentState = contentState,
                                        onContentClick = { selectedContentId = it }
                                    )
                                    FlixoraTab.WEB_SERIES -> CategoryScreen(
                                        initialCategory = ContentCategories.WEB_SERIES,
                                        contentState = contentState,
                                        onContentClick = { selectedContentId = it }
                                    )
                                    FlixoraTab.SEARCH -> SearchScreen(
                                        contentState = contentState,
                                        onContentClick = { selectedContentId = it }
                                    )
                                    FlixoraTab.PROFILE -> ProfileScreen(
                                        profile = myProfile,
                                        isOwnProfile = true,
                                        socialSettings = socialSettings,
                                        allMembers = allMembers,
                                        viewModel = viewModel,
                                        onOpenMemberProfile = { viewedMemberProfile = it },
                                        onOpenAdminPanel = { adminManageTarget = null; showAdminPanel = true },
                                        onSignOut = performSignOut
                                    )
                                }
                            }
                            FlixoraBottomNavigationBar(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlixoraBottomNavigationBar(
    currentTab: FlixoraTab,
    onSelectTab: (FlixoraTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(FlixoraNavy)
            .border(width = 0.5.dp, color = FlixoraBorder)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlixoraTab.entries.forEach { tab ->
            val selected = tab == currentTab
            val tint by animateColorAsState(
                targetValue = if (selected) FlixoraCyanLight else FlixoraTextMuted,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "navTint"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("nav_${tab.route}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (selected) Brush.horizontalGradient(
                                listOf(FlixoraPurple.copy(alpha = 0.32f), FlixoraCyan.copy(alpha = 0.28f))
                            ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selected) tab.iconFilled else tab.iconOutlined,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
