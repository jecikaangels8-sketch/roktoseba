package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.formatLocalBangladeshPhone
import com.example.auth.signOutUser
import com.example.data.repository.BloodRepository
import com.example.notifications.BloodAlertNotifier
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DonorProfileScreen
import com.example.ui.screens.EmergencyContactsScreen
import com.example.ui.screens.EmergencyRequestsScreen
import com.example.ui.screens.FindDonorScreen
import com.example.ui.theme.RoktoSebaTheme
import com.example.ui.viewmodel.BloodViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    FIND_DONOR("find_donor", R.string.nav_find_donor, Icons.Filled.Search, Icons.Outlined.Search, "tab_find_donor"),
    REQUESTS("requests", R.string.nav_requests, Icons.Filled.Bloodtype, Icons.Outlined.Bloodtype, "tab_requests"),
    CONTACTS("contacts", R.string.nav_contacts, Icons.Filled.Call, Icons.Outlined.Call, "tab_contacts"),
    PROFILE("profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "tab_profile"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        runCatching {
            BloodAlertNotifier.ensureChannel(this)
        }
        setContent {
            RoktoSebaTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val isFirebaseInitialized = remember {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseApp.getApps(context).isNotEmpty()
        }.getOrDefault(false)
    }

    if (!isFirebaseInitialized) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Firebase কনফিগারেশন পাওয়া যায়নি",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "GitHub-এ app/google-services.json ফাইলটি না থাকায় অ্যাপ চালু হতে পারছে না। AI Studio থেকে app/google-services.json ফাইলটি GitHub-এ যোগ করে পুনরায় APK বিল্ড করুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            RoktoSebaMainContent(
                currentUserId = user.uid,
                verifiedPhone = formatLocalBangladeshPhone(user.phoneNumber),
                defaultDisplayName = user.displayName.orEmpty(),
            )
        }
    }
}

@Composable
private fun RoktoSebaMainContent(
    currentUserId: String,
    verifiedPhone: String,
    defaultDisplayName: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BloodViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BloodViewModel(BloodRepository(db), currentUserId)
            }
        }
    )

    val donorsState by viewModel.donorsState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val myPrivatePhone by viewModel.myPrivatePhone.collectAsStateWithLifecycle()
    val activeRequestsState by viewModel.activeRequestsState.collectAsStateWithLifecycle()
    val myRequestsState by viewModel.myRequestsState.collectAsStateWithLifecycle()
    val emergencyContactsState by viewModel.emergencyContactsState.collectAsStateWithLifecycle()
    val matchingUrgentAlerts by viewModel.matchingUrgentAlerts.collectAsStateWithLifecycle()

    val selectedDonorBloodGroup by viewModel.selectedDonorBloodGroup.collectAsStateWithLifecycle()
    val donorAreaQuery by viewModel.donorAreaQuery.collectAsStateWithLifecycle()
    val onlyAvailableDonors by viewModel.onlyAvailableDonors.collectAsStateWithLifecycle()
    val selectedRequestBloodGroup by viewModel.selectedRequestBloodGroup.collectAsStateWithLifecycle()
    val selectedContactCategory by viewModel.selectedContactCategory.collectAsStateWithLifecycle()
    val contactAreaQuery by viewModel.contactAreaQuery.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var hasNotifPermission by remember {
        mutableStateOf(BloodAlertNotifier.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }
    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Dispatch local notification whenever a new compatible high-urgency request arrives in donor's area
    LaunchedEffect(matchingUrgentAlerts, hasNotifPermission) {
        if (matchingUrgentAlerts.isNotEmpty()) {
            val freshAlerts = viewModel.consumeUnnotifiedAlerts(matchingUrgentAlerts)
            freshAlerts.forEach { alert ->
                BloodAlertNotifier.notifyCompatibleUrgentRequest(context, alert)
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppTab.FIND_DONOR.route

    val navigateToTab: (AppTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val myProfile = (myProfileState as? UiState.Success)?.data
    val needsNotifBanner = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppTab.FIND_DONOR.route,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(AppTab.FIND_DONOR.route) {
                        FindDonorScreen(
                            donorsState = donorsState,
                            myProfile = myProfile,
                            selectedBloodGroup = selectedDonorBloodGroup,
                            areaQuery = donorAreaQuery,
                            onlyAvailable = onlyAvailableDonors,
                            matchingUrgentAlerts = matchingUrgentAlerts,
                            needsNotificationPermission = needsNotifBanner,
                            onRequestNotificationPermission = requestNotificationPermission,
                            onSelectBloodGroup = viewModel::setDonorBloodFilter,
                            onAreaQueryChange = viewModel::setDonorAreaQuery,
                            onToggleOnlyAvailable = viewModel::setOnlyAvailableDonors,
                            onGoToRequests = { navigateToTab(AppTab.REQUESTS) },
                            onGoToProfile = { navigateToTab(AppTab.PROFILE) },
                        )
                    }

                    composable(AppTab.REQUESTS.route) {
                        EmergencyRequestsScreen(
                            activeRequestsState = activeRequestsState,
                            myRequestsState = myRequestsState,
                            currentUserId = currentUserId,
                            defaultRequesterName = myProfile?.name?.ifBlank { defaultDisplayName }
                                ?: defaultDisplayName,
                            defaultPhone = myPrivatePhone.ifBlank { myProfile?.phone?.ifBlank { verifiedPhone } ?: verifiedPhone },
                            selectedBloodGroup = selectedRequestBloodGroup,
                            isSubmitting = isSubmitting,
                            onSelectBloodGroup = viewModel::setRequestBloodFilter,
                            onCreateRequest = viewModel::createBloodRequest,
                            onMarkRequestStatus = viewModel::markRequestStatus,
                            onReportRequest = viewModel::reportRequest,
                        )
                    }

                    composable(AppTab.CONTACTS.route) {
                        EmergencyContactsScreen(
                            contactsState = emergencyContactsState,
                            selectedCategory = selectedContactCategory,
                            areaQuery = contactAreaQuery,
                            isSubmitting = isSubmitting,
                            onSelectCategory = viewModel::setContactCategoryFilter,
                            onAreaQueryChange = viewModel::setContactAreaQuery,
                            onAddContact = viewModel::addEmergencyContact,
                        )
                    }

                    composable(AppTab.PROFILE.route) {
                        DonorProfileScreen(
                            myProfileState = myProfileState,
                            privatePhone = myPrivatePhone,
                            defaultVerifiedPhone = verifiedPhone,
                            defaultDisplayName = defaultDisplayName,
                            isSubmitting = isSubmitting,
                            needsNotificationPermission = needsNotifBanner,
                            onRequestNotificationPermission = requestNotificationPermission,
                            onSaveProfile = { existing, name, bg, div, area, date, avail, priv, phone, total, resp, alerts ->
                                viewModel.saveDonorProfile(
                                    existingProfile = existing,
                                    name = name,
                                    bloodGroup = bg,
                                    division = div,
                                    area = area,
                                    lastDonationDate = date,
                                    availability = avail,
                                    privacy = priv,
                                    phone = phone,
                                    totalDonations = total,
                                    emergencyResponses = resp,
                                    alertsEnabled = alerts,
                                )
                            },
                            onToggleAvailability = viewModel::toggleAvailability,
                            onRecordDonation = viewModel::recordCompletedDonation,
                            onSignOut = { signOutUser(credentialManager, scope) },
                        )
                    }
                }
            }
        }
    }
}
