package com.bimbinganta.android.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bimbinganta.android.ui.components.LoadingView
import com.bimbinganta.android.ui.screens.AuthScreen
import com.bimbinganta.android.ui.screens.DashboardScreen
import com.bimbinganta.android.ui.screens.ExportPdfScreen
import com.bimbinganta.android.ui.screens.JournalsScreen
import com.bimbinganta.android.ui.screens.ProjectSetupScreen
import com.bimbinganta.android.ui.screens.RevisionsScreen
import com.bimbinganta.android.ui.screens.SessionDetailScreen
import com.bimbinganta.android.ui.screens.SessionsScreen
import com.bimbinganta.android.viewmodel.AuthViewModel
import com.bimbinganta.android.viewmodel.ExportPdfViewModel
import com.bimbinganta.android.viewmodel.JournalsViewModel
import com.bimbinganta.android.viewmodel.MagicLinkViewModel
import com.bimbinganta.android.viewmodel.MainWorkspaceViewModel
import kotlinx.coroutines.launch

object BimbinganRoutes {
    const val DASHBOARD = "dashboard"
    const val SESSIONS = "sessions"
    const val REVISIONS = "revisions"
    const val JOURNALS = "journals"
    const val EXPORT = "export"
    const val SESSION_DETAIL = "session/{sessionId}"
    const val PROJECT_EDIT = "project_edit"

    fun sessionDetail(sessionId: String): String = "session/$sessionId"
}

private data class BottomNavTab(val route: String, val label: String, val icon: ImageVector)

private val BOTTOM_TABS = listOf(
    BottomNavTab(BimbinganRoutes.DASHBOARD, "Beranda", Icons.Outlined.Dashboard),
    BottomNavTab(BimbinganRoutes.SESSIONS, "Bimbingan", Icons.Outlined.EditCalendar),
    BottomNavTab(BimbinganRoutes.REVISIONS, "Revisi", Icons.Outlined.TaskAlt),
    BottomNavTab(BimbinganRoutes.JOURNALS, "Jurnal", Icons.AutoMirrored.Outlined.MenuBook),
    BottomNavTab(BimbinganRoutes.EXPORT, "Kartu PDF", Icons.Outlined.PictureAsPdf),
)

@Composable
fun BimbinganAppRoot(
    authViewModel: AuthViewModel,
    workspaceViewModel: MainWorkspaceViewModel,
    magicLinkViewModel: MagicLinkViewModel,
    journalsViewModel: JournalsViewModel,
    exportPdfViewModel: ExportPdfViewModel,
) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val workspaceState by workspaceViewModel.uiState.collectAsStateWithLifecycle()
    val magicLinkState by magicLinkViewModel.uiState.collectAsStateWithLifecycle()
    val journalsState by journalsViewModel.uiState.collectAsStateWithLifecycle()
    val exportState by exportPdfViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showSnackbar(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    // Load workspace automatically when student logs in
    LaunchedEffect(authState.student?.id) {
        if (authState.student != null) {
            workspaceViewModel.loadWorkspace()
        } else {
            workspaceViewModel.reset()
        }
    }

    // Sync references into JournalsViewModel whenever project loads or updates
    LaunchedEffect(workspaceState.project?.id, workspaceState.references.size) {
        workspaceState.project?.id?.let { projectId ->
            journalsViewModel.loadReferences(projectId)
        }
    }

    // Propagate info messages to Snackbar
    LaunchedEffect(workspaceState.infoMessage) {
        workspaceState.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            workspaceViewModel.clearMessages()
        }
    }
    LaunchedEffect(journalsState.infoMessage) {
        journalsState.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            journalsViewModel.clearMessages()
        }
    }
    LaunchedEffect(magicLinkState.infoMessage) {
        magicLinkState.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            magicLinkViewModel.clearMessages()
        }
    }

    if (authState.isCheckingSession) {
        LoadingView(message = "Menyiapkan ruang kerja BimbinganTA...")
        return
    }

    val student = authState.student
    if (student == null) {
        AuthScreen(
            uiState = authState,
            onToggleMode = authViewModel::toggleMode,
            onLogin = authViewModel::login,
            onRegister = authViewModel::register,
            onUpdateServerUrl = authViewModel::updateServerUrl,
            onDismissError = authViewModel::clearError,
        )
        return
    }

    if (!workspaceState.hasLoadedOnce || workspaceState.isLoading) {
        LoadingView(message = "Memuat profil Tugas Akhir Anda...")
        return
    }

    // Onboarding screen if student doesn't have a ThesisProject yet
    if (workspaceState.project == null) {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                ProjectSetupScreen(
                    student = student,
                    uiState = workspaceState,
                    serverUrl = authState.serverUrl,
                    isEditMode = false,
                    onNavigateBack = null,
                    onSaveProject = { title, year, chapters ->
                        workspaceViewModel.saveProject(title, year, chapters)
                    },
                    onAddAdvisor = workspaceViewModel::addAdvisor,
                    onUpdateAdvisor = workspaceViewModel::updateAdvisor,
                    onDeleteAdvisor = workspaceViewModel::deleteAdvisor,
                    onUpdateServerUrl = authViewModel::updateServerUrl,
                    onLogout = authViewModel::logout,
                    onDismissError = workspaceViewModel::clearMessages,
                )
            }
        }
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = BOTTOM_TABS.any { it.route == currentRoute }
    var openNewSessionDialog by remember { mutableStateOf(false) }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BOTTOM_TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BimbinganRoutes.DASHBOARD,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(BimbinganRoutes.DASHBOARD) {
                DashboardScreen(
                    student = student,
                    uiState = workspaceState,
                    onRefresh = { workspaceViewModel.loadWorkspace(silent = true) },
                    onOpenProjectSettings = { navController.navigate(BimbinganRoutes.PROJECT_EDIT) },
                    onQuickAddSession = {
                        openNewSessionDialog = true
                        navigateToTab(BimbinganRoutes.SESSIONS)
                    },
                    onOpenExportPdf = { navigateToTab(BimbinganRoutes.EXPORT) },
                    onOpenSessions = { navigateToTab(BimbinganRoutes.SESSIONS) },
                    onOpenRevisions = { navigateToTab(BimbinganRoutes.REVISIONS) },
                    onSessionClick = { id -> navController.navigate(BimbinganRoutes.sessionDetail(id)) },
                    onDismissError = workspaceViewModel::clearMessages,
                )
            }

            composable(BimbinganRoutes.SESSIONS) {
                SessionsScreen(
                    uiState = workspaceState,
                    openCreateDialogImmediately = openNewSessionDialog,
                    onCreateDialogHandled = { openNewSessionDialog = false },
                    onSessionClick = { id -> navController.navigate(BimbinganRoutes.sessionDetail(id)) },
                    onFilterAdvisor = { advId -> workspaceViewModel.setSessionFilters(advisorId = advId) },
                    onFilterChapter = { ch -> workspaceViewModel.setSessionFilters(chapter = ch) },
                    onFilterStatus = { st -> workspaceViewModel.setSessionFilters(status = st) },
                    onClearFilters = workspaceViewModel::clearSessionFilters,
                    onCreateSession = { advisorId, date, method, chapter, summary ->
                        workspaceViewModel.createSession(advisorId, date, method, chapter, summary)
                    },
                    onOpenProjectSettings = { navController.navigate(BimbinganRoutes.PROJECT_EDIT) },
                    onDismissError = workspaceViewModel::clearMessages,
                )
            }

            composable(
                route = BimbinganRoutes.SESSION_DETAIL,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
            ) { entry ->
                val sessionId = entry.arguments?.getString("sessionId").orEmpty()
                val session = workspaceState.findSession(sessionId)
                SessionDetailScreen(
                    student = student,
                    session = session,
                    workspaceState = workspaceState,
                    magicLinkState = magicLinkState,
                    onNavigateBack = {
                        magicLinkViewModel.clearGenerated()
                        navController.popBackStack()
                    },
                    onUpdateSession = workspaceViewModel::updateSession,
                    onDeleteSession = { id ->
                        workspaceViewModel.deleteSession(id) {
                            navController.popBackStack()
                        }
                    },
                    onCreateRevision = workspaceViewModel::createRevision,
                    onUpdateRevision = workspaceViewModel::updateRevision,
                    onDeleteRevision = workspaceViewModel::deleteRevision,
                    onLinkReference = { revId, refId ->
                        workspaceViewModel.linkReferenceToRevision(revId, refId)
                    },
                    onUnlinkReference = workspaceViewModel::unlinkReferenceFromRevision,
                    onOpenJournalsTab = { navigateToTab(BimbinganRoutes.JOURNALS) },
                    onLoadMagicLinks = magicLinkViewModel::loadLinks,
                    onSelectExpiryDays = magicLinkViewModel::selectExpiryDays,
                    onUpdatePin = magicLinkViewModel::updatePinInput,
                    onCreateMagicLink = { id ->
                        magicLinkViewModel.createLink(id) {
                            workspaceViewModel.loadWorkspace(silent = true)
                        }
                    },
                    onRevokeMagicLink = { sId, tokenId ->
                        magicLinkViewModel.revokeLink(sId, tokenId) {
                            workspaceViewModel.loadWorkspace(silent = true)
                        }
                    },
                    onDismissMagicLinkMessages = magicLinkViewModel::clearMessages,
                    onShowSnackbar = ::showSnackbar,
                )
            }

            composable(BimbinganRoutes.REVISIONS) {
                RevisionsScreen(
                    uiState = workspaceState,
                    onFilterChapter = { ch -> workspaceViewModel.setRevisionFilters(chapter = ch) },
                    onFilterPriority = { p -> workspaceViewModel.setRevisionFilters(priority = p) },
                    onFilterStatus = { st -> workspaceViewModel.setRevisionFilters(status = st) },
                    onClearFilters = workspaceViewModel::clearRevisionFilters,
                    onUpdateRevision = workspaceViewModel::updateRevision,
                    onDeleteRevision = workspaceViewModel::deleteRevision,
                    onLinkReference = { revId, refId ->
                        workspaceViewModel.linkReferenceToRevision(revId, refId)
                    },
                    onUnlinkReference = workspaceViewModel::unlinkReferenceFromRevision,
                    onOpenSession = { id -> navController.navigate(BimbinganRoutes.sessionDetail(id)) },
                    onOpenJournalsTab = { navigateToTab(BimbinganRoutes.JOURNALS) },
                    onDismissError = workspaceViewModel::clearMessages,
                )
            }

            composable(BimbinganRoutes.JOURNALS) {
                val projectId = workspaceState.project?.id
                JournalsScreen(
                    projectId = projectId,
                    uiState = journalsState,
                    onSelectTab = journalsViewModel::selectTab,
                    onDoiQueryChange = journalsViewModel::updateDoiQuery,
                    onKeywordQueryChange = journalsViewModel::updateKeywordQuery,
                    onLibraryFilterChange = journalsViewModel::updateLibraryFilter,
                    onSearchDoi = journalsViewModel::searchByDoi,
                    onSearchKeyword = journalsViewModel::searchByKeyword,
                    onSaveCrossrefWork = { item ->
                        if (projectId != null) {
                            journalsViewModel.saveCrossrefWork(projectId, item) {
                                workspaceViewModel.loadWorkspace(silent = true)
                            }
                        }
                    },
                    onSaveManualReference = { title, authors, container, year, doi ->
                        if (projectId != null) {
                            journalsViewModel.saveManualReference(
                                projectId = projectId,
                                title = title,
                                authorsRaw = authors,
                                containerTitle = container,
                                yearRaw = year,
                                doiRaw = doi,
                            ) {
                                workspaceViewModel.loadWorkspace(silent = true)
                            }
                        }
                    },
                    onDeleteReference = { refId ->
                        journalsViewModel.deleteReference(refId) {
                            workspaceViewModel.loadWorkspace(silent = true)
                        }
                    },
                    onToggleManualDialog = journalsViewModel::setManualDialogVisible,
                    onFormatApa7 = journalsViewModel::formatApa7,
                    onFormatIeee = journalsViewModel::formatIeee,
                    onShowSnackbar = ::showSnackbar,
                    onDismissError = journalsViewModel::clearMessages,
                )
            }

            composable(BimbinganRoutes.EXPORT) {
                val preview = exportPdfViewModel.previewSessions(workspaceState.sessions)
                ExportPdfScreen(
                    student = student,
                    workspaceState = workspaceState,
                    exportState = exportState,
                    previewSessions = preview,
                    onSelectAdvisor = exportPdfViewModel::selectAdvisor,
                    onFromDateChange = exportPdfViewModel::updateFromDate,
                    onToDateChange = exportPdfViewModel::updateToDate,
                    onResetFilters = exportPdfViewModel::resetFilters,
                    onExportPdf = { onReady ->
                        workspaceState.project?.let { project ->
                            exportPdfViewModel.exportPdf(
                                student = student,
                                project = project,
                                advisors = workspaceState.advisors,
                                allSessions = workspaceState.sessions,
                                onPdfReady = onReady,
                            )
                        }
                    },
                    onShowSnackbar = ::showSnackbar,
                    onDismissError = exportPdfViewModel::clearMessages,
                )
            }

            composable(BimbinganRoutes.PROJECT_EDIT) {
                ProjectSetupScreen(
                    student = student,
                    uiState = workspaceState,
                    serverUrl = authState.serverUrl,
                    isEditMode = true,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveProject = { title, year, chapters ->
                        workspaceViewModel.saveProject(title, year, chapters)
                    },
                    onAddAdvisor = workspaceViewModel::addAdvisor,
                    onUpdateAdvisor = workspaceViewModel::updateAdvisor,
                    onDeleteAdvisor = workspaceViewModel::deleteAdvisor,
                    onUpdateServerUrl = authViewModel::updateServerUrl,
                    onLogout = authViewModel::logout,
                    onDismissError = workspaceViewModel::clearMessages,
                )
            }
        }
    }
}
