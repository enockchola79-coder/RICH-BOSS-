package com.example

import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.configureAppCheck
import com.example.auth.signOut
import com.example.data.HubRepository
import com.example.data.ImprovementRepository
import com.example.data.MemberSessionRepository
import com.example.data.ModernAppPreferences
import com.example.data.PaymentAccountRepository
import com.example.data.PilotTaskRepository
import com.example.data.PublisherAccess
import com.example.data.PublisherRepository
import com.example.data.ReferralRepository
import com.example.data.ReturningMemberStore
import com.example.data.getPersistentFirestore
import com.example.ui.AdsAndTrustScreen
import com.example.ui.AuthScreen
import com.example.ui.FeedbackScreen
import com.example.ui.FeedbackViewModel
import com.example.ui.HomeScreen
import com.example.ui.HubViewModel
import com.example.ui.MarketplaceScreen
import com.example.ui.PaymentAccountsScreen
import com.example.ui.PaymentAccountsViewModel
import com.example.ui.PublisherConsoleScreen
import com.example.ui.PublisherViewModel
import com.example.ui.ReferralsScreen
import com.example.ui.ReferralsViewModel
import com.example.ui.RoyaltiesScreen
import com.example.ui.TaskDashboardScreen
import com.example.ui.TaskViewModel
import com.example.ui.theme.GhostLineTheme
import com.example.util.NetworkStatusMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class GhostLineTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TASKS(R.string.nav_tasks, Icons.Rounded.Checklist, Icons.Outlined.Checklist, "nav_tasks"),
    ROYALTIES(R.string.nav_royalties, Icons.Rounded.Paid, Icons.Outlined.Paid, "nav_royalties"),
    MARKET(R.string.nav_market, Icons.Rounded.Storefront, Icons.Outlined.Storefront, "nav_market"),
    ADS_TRUST(R.string.nav_ads_trust, Icons.Rounded.Campaign, Icons.Outlined.Campaign, "nav_ads_trust"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("ghostline_modern_prefs", Context.MODE_PRIVATE)
        setContent {
            var modernPrefs by remember {
                mutableStateOf(
                    ModernAppPreferences(
                        isDarkTheme = prefs.getBoolean("is_dark", true),
                        readableTextScale = prefs.getBoolean("readable_text", false),
                        calmSpacingMode = prefs.getBoolean("calm_spacing", false),
                        hideSponsoredSpotlights = prefs.getBoolean("hide_ads", false),
                    )
                )
            }
            val updatePrefs: (ModernAppPreferences) -> Unit = { updated ->
                modernPrefs = updated
                prefs.edit()
                    .putBoolean("is_dark", updated.isDarkTheme)
                    .putBoolean("readable_text", updated.readableTextScale)
                    .putBoolean("calm_spacing", updated.calmSpacingMode)
                    .putBoolean("hide_ads", updated.hideSponsoredSpotlights)
                    .apply()
            }
            GhostLineTheme(
                darkTheme = modernPrefs.isDarkTheme,
                readableTextScale = modernPrefs.readableTextScale,
                calmSpacingMode = modernPrefs.calmSpacingMode,
            ) {
                GhostLineApp(
                    preferences = modernPrefs,
                    onUpdatePreferences = updatePrefs,
                )
            }
        }
    }
}

@Composable
private fun GhostLineApp(
    preferences: ModernAppPreferences,
    onUpdatePreferences: (ModernAppPreferences) -> Unit,
) {
    val isDarkTheme = preferences.isDarkTheme
    val onToggleTheme: (Boolean) -> Unit = { dark ->
        onUpdatePreferences(preferences.copy(isDarkTheme = dark))
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val networkMonitor = remember(context) { NetworkStatusMonitor(context) }
    val isOnline by networkMonitor.isOnlineFlow.collectAsStateWithLifecycle(
        initialValue = networkMonitor.isCurrentlyOnline()
    )
    val memberStore = remember(context) { ReturningMemberStore(context) }
    var memberSnapshot by remember { mutableStateOf(memberStore.readSnapshot()) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { /* Interactive Google Sign-In button stays visible */ },
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            returningMember = memberSnapshot,
            isOnline = isOnline,
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Pilot"
        val email = user.email.orEmpty()
        val isVerifiedPublisher = PublisherAccess.isVerifiedPublisher(email, user.isEmailVerified)
        val metricsRepo = remember(context) { PublisherRepository(getPersistentFirestore(context)) }
        val lifecycleOwner = LocalLifecycleOwner.current

        LaunchedEffect(uid) {
            val db = getPersistentFirestore(context)
            val sessionRepo = MemberSessionRepository(db, memberStore)
            memberSnapshot = sessionRepo.identifyAndRecordLogin(uid, displayName)
            metricsRepo.recordSessionOpen(uid)
        }

        // Flush anonymous foreground session duration when leaving the app
        DisposableEffect(uid, lifecycleOwner) {
            var resumedAtMs: Long = SystemClock.elapsedRealtime()
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> resumedAtMs = SystemClock.elapsedRealtime()
                    Lifecycle.Event.ON_PAUSE -> {
                        val elapsedSec = (SystemClock.elapsedRealtime() - resumedAtMs) / 1000L
                        if (elapsedSec >= 5L) {
                            scope.launch {
                                metricsRepo.recordForegroundDuration(uid, elapsedSec)
                            }
                        }
                        resumedAtMs = SystemClock.elapsedRealtime()
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                val elapsedSec = (SystemClock.elapsedRealtime() - resumedAtMs) / 1000L
                if (elapsedSec >= 5L) {
                    scope.launch {
                        metricsRepo.recordForegroundDuration(uid, elapsedSec)
                    }
                }
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        key(uid) {
            val taskViewModel: TaskViewModel = viewModel(
                key = "tasks_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = getPersistentFirestore(app)
                        TaskViewModel(
                            repository = PilotTaskRepository(db),
                            currentUserId = uid,
                        )
                    }
                },
            )
            val hubViewModel: HubViewModel = viewModel(
                key = "hub_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = getPersistentFirestore(app)
                        HubViewModel(
                            repository = HubRepository(db),
                            currentUserId = uid,
                            displayName = displayName,
                        )
                    }
                },
            )
            val feedbackViewModel: FeedbackViewModel = viewModel(
                key = "feedback_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = getPersistentFirestore(app)
                        FeedbackViewModel(
                            repository = ImprovementRepository(db),
                            currentUserId = uid,
                            displayName = displayName,
                        )
                    }
                },
            )
            val paymentAccountsViewModel: PaymentAccountsViewModel = viewModel(
                key = "payments_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = getPersistentFirestore(app)
                        PaymentAccountsViewModel(
                            repository = PaymentAccountRepository(db),
                            currentUserId = uid,
                        )
                    }
                },
            )
            val referralsViewModel: ReferralsViewModel = viewModel(
                key = "referrals_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = getPersistentFirestore(app)
                        ReferralsViewModel(
                            repository = ReferralRepository(db),
                            currentUserId = uid,
                            displayName = displayName,
                        )
                    }
                },
            )

            val handleSignOut: () -> Unit = {
                val credentialManager = CredentialManager.create(context)
                signOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = { currentUser = null },
                )
            }

            var selectedTabName by rememberSaveable { mutableStateOf(GhostLineTab.HOME.name) }
            val selectedTab = GhostLineTab.entries.firstOrNull { it.name == selectedTabName } ?: GhostLineTab.HOME
            var marketInitialTab by rememberSaveable { mutableIntStateOf(0) }
            var marketTabNonce by rememberSaveable { mutableIntStateOf(0) }
            var adsInitialTab by rememberSaveable { mutableIntStateOf(0) }
            var adsTabNonce by rememberSaveable { mutableIntStateOf(0) }
            var showFeedbackScreen by rememberSaveable { mutableStateOf(false) }
            var feedbackInitialTab by rememberSaveable { mutableIntStateOf(0) }
            var showPaymentsScreen by rememberSaveable { mutableStateOf(false) }
            var showReferralsScreen by rememberSaveable { mutableStateOf(false) }
            var showPublisherScreen by rememberSaveable { mutableStateOf(false) }

            val openMarketAt: (Int) -> Unit = { subTab ->
                marketInitialTab = subTab
                marketTabNonce += 1
                selectedTabName = GhostLineTab.MARKET.name
            }
            val openAdsAt: (Int) -> Unit = { subTab ->
                adsInitialTab = subTab
                adsTabNonce += 1
                selectedTabName = GhostLineTab.ADS_TRUST.name
            }
            val openFeedbackAt: (Int) -> Unit = { subTab ->
                feedbackInitialTab = subTab
                showFeedbackScreen = true
            }

            BackHandler(enabled = showPublisherScreen && isVerifiedPublisher) {
                showPublisherScreen = false
            }

            BackHandler(enabled = !(showPublisherScreen && isVerifiedPublisher) && showReferralsScreen) {
                showReferralsScreen = false
            }

            BackHandler(enabled = !(showPublisherScreen && isVerifiedPublisher) && !showReferralsScreen && showPaymentsScreen) {
                showPaymentsScreen = false
            }

            BackHandler(enabled = !(showPublisherScreen && isVerifiedPublisher) && !showReferralsScreen && !showPaymentsScreen && showFeedbackScreen) {
                showFeedbackScreen = false
            }

            BackHandler(enabled = !(showPublisherScreen && isVerifiedPublisher) && !showReferralsScreen && !showPaymentsScreen && !showFeedbackScreen && selectedTab != GhostLineTab.HOME) {
                selectedTabName = GhostLineTab.HOME.name
            }

            if (showPublisherScreen && isVerifiedPublisher) {
                val publisherViewModel: PublisherViewModel = viewModel(
                    key = "publisher_$uid",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            PublisherViewModel(PublisherRepository(getPersistentFirestore(app)))
                        }
                    },
                )
                PublisherConsoleScreen(
                    viewModel = publisherViewModel,
                    defaultHolderName = displayName,
                    onBack = { showPublisherScreen = false },
                )
            } else if (showReferralsScreen) {
                ReferralsScreen(
                    viewModel = referralsViewModel,
                    paymentAccountsViewModel = paymentAccountsViewModel,
                    defaultAccountHolder = displayName,
                    onBack = { showReferralsScreen = false },
                )
            } else if (showPaymentsScreen) {
                PaymentAccountsScreen(
                    viewModel = paymentAccountsViewModel,
                    defaultAccountHolder = displayName,
                    onBack = { showPaymentsScreen = false },
                )
            } else if (showFeedbackScreen) {
                FeedbackScreen(
                    feedbackViewModel = feedbackViewModel,
                    taskViewModel = taskViewModel,
                    preferences = preferences,
                    onUpdatePreferences = onUpdatePreferences,
                    initialSubTab = feedbackInitialTab,
                    onBack = { showFeedbackScreen = false },
                )
            } else BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 680.dp

                val contentBody: @Composable (Modifier) -> Unit = { contentModifier ->
                    Column(modifier = contentModifier.fillMaxSize()) {
                        if (!isOnline) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(GhostLineTheme.opsColors.pendingContainer)
                                    .statusBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = GhostLineTheme.opsColors.pending,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Active Offline · Changes save locally & sync when back online",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GhostLineTheme.opsColors.pending,
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (selectedTab) {
                                GhostLineTab.HOME -> HomeScreen(
                                    taskViewModel = taskViewModel,
                                    hubViewModel = hubViewModel,
                                    feedbackViewModel = feedbackViewModel,
                                    paymentAccountsViewModel = paymentAccountsViewModel,
                                    referralsViewModel = referralsViewModel,
                                    displayName = displayName,
                                    email = email,
                                    isDarkTheme = isDarkTheme,
                                    hideSponsoredSpotlights = preferences.hideSponsoredSpotlights,
                                    onToggleTheme = onToggleTheme,
                                    onSignOut = handleSignOut,
                                    onOpenTasks = { selectedTabName = GhostLineTab.TASKS.name },
                                    onOpenRoyalties = { selectedTabName = GhostLineTab.ROYALTIES.name },
                                    onOpenMarket = openMarketAt,
                                    onOpenAdsTrust = openAdsAt,
                                    onOpenFeedback = openFeedbackAt,
                                    onOpenPayments = { showPaymentsScreen = true },
                                    onOpenReferrals = { showReferralsScreen = true },
                                    onOpenPublisherConsole = if (isVerifiedPublisher) {
                                        { showPublisherScreen = true }
                                    } else {
                                        null
                                    },
                                    memberSnapshot = memberSnapshot,
                                    isOnline = isOnline,
                                )

                            GhostLineTab.TASKS -> TaskDashboardScreen(
                                viewModel = taskViewModel,
                                pilotDisplayName = displayName,
                                pilotEmail = email,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onSignOut = handleSignOut,
                            )

                            GhostLineTab.ROYALTIES -> RoyaltiesScreen(
                                hubViewModel = hubViewModel,
                                artistDisplayName = displayName,
                            )

                            GhostLineTab.MARKET -> MarketplaceScreen(
                                hubViewModel = hubViewModel,
                                displayName = displayName,
                                initialTab = marketInitialTab,
                                tabJumpNonce = marketTabNonce,
                            )

                            GhostLineTab.ADS_TRUST -> AdsAndTrustScreen(
                                hubViewModel = hubViewModel,
                                displayName = displayName,
                                email = email,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onSignOut = handleSignOut,
                                initialTab = adsInitialTab,
                                tabJumpNonce = adsTabNonce,
                            )
                        }
                        }
                    }
                }

                if (useRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight().safeDrawingPadding(),
                        ) {
                            GhostLineTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab == GhostLineTab.MARKET && selectedTab != GhostLineTab.MARKET) {
                                            marketInitialTab = 0
                                            marketTabNonce += 1
                                        } else if (tab == GhostLineTab.ADS_TRUST && selectedTab != GhostLineTab.ADS_TRUST) {
                                            adsInitialTab = 0
                                            adsTabNonce += 1
                                        }
                                        selectedTabName = tab.name
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                        contentBody(Modifier.weight(1f))
                    }
                } else {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                GhostLineTab.entries.forEach { tab ->
                                    val selected = tab == selectedTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (tab == GhostLineTab.MARKET && selectedTab != GhostLineTab.MARKET) {
                                                marketInitialTab = 0
                                                marketTabNonce += 1
                                            } else if (tab == GhostLineTab.ADS_TRUST && selectedTab != GhostLineTab.ADS_TRUST) {
                                                adsInitialTab = 0
                                                adsTabNonce += 1
                                            }
                                            selectedTabName = tab.name
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        modifier = Modifier.testTag(tab.testTag),
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        contentBody(Modifier.padding(innerPadding))
                    }
                }
            }
        }
    }
}
