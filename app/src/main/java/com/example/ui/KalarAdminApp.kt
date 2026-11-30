package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AdminSession
import com.example.data.model.AuthState
import com.example.data.model.MovieItem
import com.example.di.AppContainer
import com.example.ui.components.CinematicBackground
import com.example.ui.components.KurdishLoadingView
import com.example.ui.screens.AccountDetailScreen
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AdsScreen
import com.example.ui.screens.ContentEditorScreen
import com.example.ui.screens.ContentScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SeasonsManagerScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.KalarFlixAdminTheme
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.AccountsViewModel
import com.example.ui.viewmodel.AdsViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.ContentViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.OperationsViewModel

enum class MainTab {
    DASHBOARD, ACCOUNTS, CONTENT, ADS, MORE
}

sealed interface SubRoute {
    data object None : SubRoute
    data class AccountDetail(val accountId: String) : SubRoute
    data class ContentEditor(val movie: MovieItem?) : SubRoute
    data class SeasonsManager(val movieId: String, val movieTitle: String) : SubRoute
    data object Subscriptions : SubRoute
    data object Reports : SubRoute
    data object Notifications : SubRoute
    data object Security : SubRoute
    data class Settings(val openSqlInitially: Boolean = false) : SubRoute
}

@Composable
fun KalarAdminApp(container: AppContainer) {
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(container.authRepository, container.sessionPreferences)
    )
    val language by authViewModel.language.collectAsStateWithLifecycle()
    val authState by authViewModel.authState.collectAsStateWithLifecycle()

    KalarFlixAdminTheme(language = language) {
        when (val state = authState) {
            is AuthState.CheckingSession -> {
                CinematicBackground {
                    KurdishLoadingView(
                        message = LocalAppStrings.current.verifyingAdmin,
                        modifier = Modifier.align(androidx.compose.ui.Alignment.Center)
                    )
                }
            }
            is AuthState.Unauthenticated,
            is AuthState.VerifyingAdmin,
            is AuthState.Error -> {
                LoginScreen(
                    authState = state,
                    onSignIn = { email, pass -> authViewModel.signIn(email, pass) },
                    onClearError = { authViewModel.clearError() },
                    onToggleLanguage = { authViewModel.setLanguage(it) }
                )
            }
            is AuthState.Authenticated -> {
                AuthenticatedAdminShell(
                    session = state.session,
                    container = container,
                    authViewModel = authViewModel
                )
            }
        }
    }
}

private data class NavTabItem(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun AuthenticatedAdminShell(
    session: AdminSession,
    container: AppContainer,
    authViewModel: AuthViewModel
) {
    val strings = LocalAppStrings.current
    val dashboardVm: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(container.operationsRepository)
    )
    val accountsVm: AccountsViewModel = viewModel(
        factory = AccountsViewModel.Factory(container.accountRepository)
    )
    val contentVm: ContentViewModel = viewModel(
        factory = ContentViewModel.Factory(container.contentRepository)
    )
    val adsVm: AdsViewModel = viewModel(
        factory = AdsViewModel.Factory(container.adRepository)
    )
    val operationsVm: OperationsViewModel = viewModel(
        factory = OperationsViewModel.Factory(container.operationsRepository)
    )

    val snackbarHostState = remember { SnackbarHostState() }

    val accMsg by accountsVm.actionMessage.collectAsStateWithLifecycle()
    val conMsg by contentVm.actionMessage.collectAsStateWithLifecycle()
    val adsMsg by adsVm.actionMessage.collectAsStateWithLifecycle()
    val opsMsg by operationsVm.message.collectAsStateWithLifecycle()

    LaunchedEffect(accMsg) {
        accMsg?.let {
            snackbarHostState.showSnackbar(it)
            accountsVm.clearMessage()
        }
    }
    LaunchedEffect(conMsg) {
        conMsg?.let {
            snackbarHostState.showSnackbar(it)
            contentVm.clearMessage()
        }
    }
    LaunchedEffect(adsMsg) {
        adsMsg?.let {
            snackbarHostState.showSnackbar(it)
            adsVm.clearMessage()
        }
    }
    LaunchedEffect(opsMsg) {
        opsMsg?.let {
            snackbarHostState.showSnackbar(it)
            operationsVm.clearMessage()
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }

    val navItems = listOf(
        NavTabItem(MainTab.DASHBOARD, strings.navDashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
        NavTabItem(MainTab.ACCOUNTS, strings.navAccounts, Icons.Rounded.Group, Icons.Outlined.Group, "nav_accounts"),
        NavTabItem(MainTab.CONTENT, strings.navContent, Icons.Rounded.Movie, Icons.Outlined.Movie, "nav_content"),
        NavTabItem(MainTab.ADS, strings.navAds, Icons.Rounded.Campaign, Icons.Outlined.Campaign, "nav_ads"),
        NavTabItem(MainTab.MORE, strings.navMore, Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_more")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && subRoute == SubRoute.None) {
                    NavigationBar(
                        containerColor = DeepObsidian.copy(alpha = 0.96f),
                        tonalElevation = 8.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = item.tab
                                    subRoute = SubRoute.None
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = CinemaRed,
                                    indicatorColor = DarkBurgundy,
                                    unselectedIconColor = MutedGray,
                                    unselectedTextColor = MutedGray
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            CinematicBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && subRoute == SubRoute.None) {
                        NavigationRail(
                            containerColor = DeepObsidian.copy(alpha = 0.92f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            navItems.forEach { item ->
                                val selected = currentTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = item.tab
                                        subRoute = SubRoute.None
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = CinemaRed,
                                        indicatorColor = DarkBurgundy,
                                        unselectedIconColor = MutedGray,
                                        unselectedTextColor = MutedGray
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AnimatedContent(
                            targetState = Pair(currentTab, subRoute),
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "main_nav_transition"
                        ) { (tab, route) ->
                            when (route) {
                                is SubRoute.AccountDetail -> {
                                    AccountDetailScreen(
                                        accountId = route.accountId,
                                        viewModel = accountsVm,
                                        onBack = { subRoute = SubRoute.None }
                                    )
                                }
                                is SubRoute.ContentEditor -> {
                                    ContentEditorScreen(
                                        existingMovie = route.movie,
                                        viewModel = contentVm,
                                        adminEmail = session.email,
                                        onOpenSeasonsManager = { m ->
                                            m.id?.let { id ->
                                                subRoute = SubRoute.SeasonsManager(id, m.title)
                                            }
                                        },
                                        onBack = { subRoute = SubRoute.None }
                                    )
                                }
                                is SubRoute.SeasonsManager -> {
                                    SeasonsManagerScreen(
                                        movieId = route.movieId,
                                        movieTitle = route.movieTitle,
                                        viewModel = contentVm,
                                        onBack = { subRoute = SubRoute.None }
                                    )
                                }
                                is SubRoute.Subscriptions -> {
                                    SubscriptionsScreen(
                                        operationsViewModel = operationsVm,
                                        accountsViewModel = accountsVm,
                                        adminId = session.userId,
                                        onBack = { subRoute = SubRoute.None }
                                    )
                                }
                                is SubRoute.Reports -> {
                                    ReportsScreen(
                                        dashboardViewModel = dashboardVm,
                                        contentViewModel = contentVm,
                                        operationsViewModel = operationsVm,
                                        onBack = { subRoute = SubRoute.None }
                                    )
                                }
                                is SubRoute.Notifications -> {
                                    NotificationsScreen(
                                        operationsViewModel = operationsVm,
                                        accountsViewModel = accountsVm,
                                        adminId = session.userId,
                                        onBack = { subRoute = SubRoute.None }
                                    )
                                }
                                is SubRoute.Security -> {
                                    SecurityScreen(
                                        session = session,
                                        operationsViewModel = operationsVm,
                                        onBack = { subRoute = SubRoute.None }
                                    )
                                }
                                is SubRoute.Settings -> {
                                    SettingsScreen(
                                        session = session,
                                        authViewModel = authViewModel,
                                        initialShowSql = route.openSqlInitially,
                                        onBack = { subRoute = SubRoute.None }
                                    )
                                }
                                SubRoute.None -> {
                                    when (tab) {
                                        MainTab.DASHBOARD -> DashboardScreen(
                                            viewModel = dashboardVm,
                                            onNavigateAccounts = { currentTab = MainTab.ACCOUNTS },
                                            onNavigateContent = { currentTab = MainTab.CONTENT },
                                            onNavigateAds = { currentTab = MainTab.ADS },
                                            onOpenSqlMigration = {
                                                currentTab = MainTab.MORE
                                                subRoute = SubRoute.Settings(openSqlInitially = true)
                                            }
                                        )
                                        MainTab.ACCOUNTS -> AccountsScreen(
                                            viewModel = accountsVm,
                                            onOpenAccountDetail = { item ->
                                                subRoute = SubRoute.AccountDetail(item.user.id)
                                            }
                                        )
                                        MainTab.CONTENT -> ContentScreen(
                                            viewModel = contentVm,
                                            adminEmail = session.email,
                                            onAddContent = { subRoute = SubRoute.ContentEditor(null) },
                                            onEditContent = { movie -> subRoute = SubRoute.ContentEditor(movie) }
                                        )
                                        MainTab.ADS -> AdsScreen(
                                            viewModel = adsVm,
                                            adminEmail = session.email
                                        )
                                        MainTab.MORE -> MoreHubScreen(
                                            session = session,
                                            onOpenSubscriptions = { subRoute = SubRoute.Subscriptions },
                                            onOpenReports = { subRoute = SubRoute.Reports },
                                            onOpenNotifications = { subRoute = SubRoute.Notifications },
                                            onOpenSecurity = { subRoute = SubRoute.Security },
                                            onOpenSettings = { subRoute = SubRoute.Settings() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
