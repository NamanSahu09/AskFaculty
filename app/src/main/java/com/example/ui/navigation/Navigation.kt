package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.data.repository.AskFacultyRepository
import com.example.ui.chatbot.AiTutorScreen
import com.example.ui.classes.ClassesScreen
import com.example.ui.components.AskFacultyTopAppBar
import com.example.ui.doubts.DoubtsScreen
import com.example.ui.home.HomeScreen
import com.example.ui.mentors.MentorsScreen
import com.example.ui.progress.ProgressScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalExtraColors
import com.example.ui.theme.LocalResponsiveMetrics
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class ScreenDestination(
    val title: String,
    val compactTitle: String,
    val icon: ImageVector,
    val tag: String
) {
    HOME("Home", "Home", Icons.Default.Home, "nav_home"),
    DOUBTS("Doubts", "Doubts", Icons.Default.QuestionAnswer, "nav_doubts"),
    CLASSES("Classes", "Meet", Icons.Default.VideoCall, "nav_classes"),
    MENTORS("Mentors", "Mentors", Icons.Default.School, "nav_mentors"),
    CHATBOT("AI Tutor", "AI", Icons.Default.AutoAwesome, "nav_chatbot"),
    PROGRESS("Progress", "Stats", Icons.AutoMirrored.Filled.TrendingUp, "nav_progress")
}

@Composable
fun MainAppNavigation(
    currentUserId: String,
    repository: AskFacultyRepository,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onToggleThemeMode: () -> Unit = {}
) {
    val metrics = LocalResponsiveMetrics.current
    val extraColors = LocalExtraColors.current

    var currentScreen by remember { mutableStateOf(ScreenDestination.HOME) }
    var userProfile by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(currentUserId) {
        val prof = repository.getUserProfile(currentUserId)
        userProfile = prof ?: UserProfile(
            id = currentUserId,
            displayName = Firebase.auth.currentUser?.displayName ?: "Learner",
            email = Firebase.auth.currentUser?.email.orEmpty()
        )
    }

    // Android back button: return to home screen if on secondary destination
    BackHandler(enabled = currentScreen != ScreenDestination.HOME) {
        currentScreen = ScreenDestination.HOME
    }

    if (metrics.isWideScreen) {
        // Tablet / Foldable / Landscape: Side Navigation Rail + Content
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = NavigationRailDefaults.windowInsets,
                modifier = Modifier
                    .fillMaxHeight()
                    .testTag("app_navigation_rail")
            ) {
                ScreenDestination.entries.forEach { destination ->
                    NavigationRailItem(
                        selected = currentScreen == destination,
                        onClick = { currentScreen = destination },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.title
                            )
                        },
                        label = {
                            Text(
                                text = destination.title,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag(destination.tag)
                    )
                }
            }

            VerticalDivider(color = extraColors.cardBorder, thickness = 1.dp)

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    AskFacultyTopAppBar(
                        title = currentScreen.title,
                        userName = userProfile?.displayName ?: "",
                        userRole = userProfile?.role ?: "Student",
                        userTrack = if (userProfile?.background == "non-tech") "Non-Tech" else "Tech",
                        themeMode = themeMode,
                        onToggleThemeMode = onToggleThemeMode,
                        onSignOutClick = { Firebase.auth.signOut() }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedScreenContent(
                        screen = currentScreen,
                        repository = repository,
                        userProfile = userProfile,
                        onNavigateTo = { currentScreen = it }
                    )
                }
            }
        }
    } else {
        // Handheld smartphones: 4-inch ultra-compact (320dp) through modern flagships
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AskFacultyTopAppBar(
                    title = currentScreen.title,
                    userName = userProfile?.displayName ?: "",
                    userRole = userProfile?.role ?: "Student",
                    userTrack = if (userProfile?.background == "non-tech") "Non-Tech" else "Tech",
                    themeMode = themeMode,
                    onToggleThemeMode = onToggleThemeMode,
                    onSignOutClick = { Firebase.auth.signOut() }
                )
            },
            bottomBar = {
                androidx.compose.foundation.layout.Column {
                    HorizontalDivider(color = extraColors.cardBorder, thickness = 0.75.dp)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                        modifier = Modifier.testTag("app_bottom_bar")
                    ) {
                        ScreenDestination.entries.forEach { destination ->
                            val isSelected = currentScreen == destination
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { currentScreen = destination },
                                alwaysShowLabel = !metrics.isUltraCompact,
                                icon = {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = destination.title,
                                        modifier = Modifier.size(if (metrics.isUltraCompact) 20.dp else 22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (metrics.widthDp < 400.dp) destination.compactTitle else destination.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (metrics.isUltraCompact) 9.sp else 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(destination.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedScreenContent(
                    screen = currentScreen,
                    repository = repository,
                    userProfile = userProfile,
                    onNavigateTo = { currentScreen = it }
                )
            }
        }
    }
}

@Composable
fun AnimatedScreenContent(
    screen: ScreenDestination,
    repository: AskFacultyRepository,
    userProfile: UserProfile?,
    onNavigateTo: (ScreenDestination) -> Unit
) {
    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            (slideInHorizontally(
                animationSpec = tween(260),
                initialOffsetX = { fullWidth -> (fullWidth * 0.12f).toInt() }
            ) + fadeIn(animationSpec = tween(260)))
                .togetherWith(
                    slideOutHorizontally(
                        animationSpec = tween(260),
                        targetOffsetX = { fullWidth -> (-fullWidth * 0.12f).toInt() }
                    ) + fadeOut(animationSpec = tween(260))
                )
        },
        label = "navigation_screen_transition"
    ) { targetScreen ->
        when (targetScreen) {
            ScreenDestination.HOME -> HomeScreen(
                repository = repository,
                currentUserProfile = userProfile,
                onNavigateToDoubts = { onNavigateTo(ScreenDestination.DOUBTS) },
                onNavigateToClasses = { onNavigateTo(ScreenDestination.CLASSES) },
                onNavigateToMentors = { onNavigateTo(ScreenDestination.MENTORS) },
                onNavigateToChatbot = { onNavigateTo(ScreenDestination.CHATBOT) },
                onNavigateToProgress = { onNavigateTo(ScreenDestination.PROGRESS) }
            )

            ScreenDestination.DOUBTS -> DoubtsScreen(
                repository = repository,
                currentUserProfile = userProfile
            )

            ScreenDestination.CLASSES -> ClassesScreen(
                repository = repository,
                currentUserProfile = userProfile
            )

            ScreenDestination.MENTORS -> MentorsScreen(
                repository = repository,
                currentUserProfile = userProfile
            )

            ScreenDestination.CHATBOT -> AiTutorScreen(
                currentUserProfile = userProfile
            )

            ScreenDestination.PROGRESS -> ProgressScreen(
                repository = repository,
                currentUserProfile = userProfile
            )
        }
    }
}
