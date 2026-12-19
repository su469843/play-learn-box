package xyz.doaluan.ui.navigation

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import xyz.doaluan.ToolboxApp
import xyz.doaluan.data.model.BookKinds
import xyz.doaluan.data.model.SessionModes
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.data.prefs.AppearanceSettings
import xyz.doaluan.data.prefs.ThemeModes
import xyz.doaluan.di.AppContainer
import xyz.doaluan.growth.GrowthEvent
import xyz.doaluan.ui.LocalAppContainer
import xyz.doaluan.ui.banks.BankDetailScreen
import xyz.doaluan.ui.banks.BanksScreen
import xyz.doaluan.ui.banks.BookEditScreen
import xyz.doaluan.ui.banks.PhotoImportScreen
import xyz.doaluan.ui.checkin.CheckinScreen
import xyz.doaluan.ui.dictation.DictationSessionScreen
import xyz.doaluan.ui.dictation.DictationSetupScreen
import xyz.doaluan.ui.discipline.DisciplineScreen
import xyz.doaluan.ui.growth.CelebrationDialog
import xyz.doaluan.ui.growth.GrowthScreen
import xyz.doaluan.ui.home.HomeScreen
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.quiz.QuizHubScreen
import xyz.doaluan.ui.quiz.QuizReportScreen
import xyz.doaluan.ui.quiz.QuizSessionScreen
import xyz.doaluan.ui.recite.ReciteScreen
import xyz.doaluan.ui.settings.AiConfigScreen
import xyz.doaluan.ui.settings.BackupScreen
import xyz.doaluan.ui.settings.MemoryDetailScreen
import xyz.doaluan.ui.settings.MemoryScreen
import xyz.doaluan.ui.settings.SettingsScreen
import xyz.doaluan.ui.settings.UsageScreen
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.ui.theme.ToolboxTheme
import xyz.doaluan.ui.theme.isDeepSeek

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as ToolboxApp).container }
    CompositionLocalProvider(LocalAppContainer provides container) {
        val appearance by container.settingsStore.appearance.collectAsStateWithLifecycle(initialValue = AppearanceSettings())
        val systemDark = isSystemInDarkTheme()
        val darkTheme = when (appearance.mode) {
            ThemeModes.LIGHT -> false
            ThemeModes.DARK -> true
            else -> systemDark
        }
        ToolboxTheme(style = appearance.style, darkTheme = darkTheme) {
            AppContent(container)
        }
    }
}

@Composable
private fun AppContent(container: AppContainer) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != null && (
        currentRoute == "home" || currentRoute == "banks" || currentRoute.startsWith("quiz") ||
            currentRoute == "growth" || currentRoute.startsWith("growth?") ||
            currentRoute == "discipline" || currentRoute == "settings"
        )

    var celebrations by remember { mutableStateOf<List<GrowthEvent>>(emptyList()) }
    LaunchedEffect(container) {
        container.ttsManager.notices.collect { msg ->
            Toast.makeText(context.applicationContext, msg, Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(container) {
        container.pomodoroController.events.collect { msg ->
            Toast.makeText(context.applicationContext, msg, Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(container) {
        container.growthRepository.events.collect { ev ->
            celebrations = celebrations + ev
        }
    }

    Scaffold(
        containerColor = ToolTheme.colors.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                ToolBottomBar(currentRoute = currentRoute, onSelect = { route ->
                    if (route != currentRoute) navController.navigateTab(route)
                })
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .imePadding()
        ) {
            NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        onOpenDue = { navController.navigate("recite/-1") },
                        onPhotoImport = { navController.navigate("import/photo") },
                        onOpenBanks = { navController.navigateTab("banks") },
                        onOpenQuiz = { navController.navigateTab("quiz") },
                        onOpenDiscipline = { navController.navigateTab("discipline") },
                        onOpenMemory = { id -> navController.navigate("memory/$id") },
                        onOpenCheckin = { navController.navigate("checkin") },
                        onOpenGrowth = { navController.navigateTab("growth") },
                        onOpenRelax = { navController.navigate("growth?tab=1") },
                    )
                }
                composable("banks") {
                    BanksScreen(
                        onOpenBank = { id -> navController.navigate("bank/$id") },
                        onCreateBook = { id, kind -> navController.navigate("book/edit?bankId=$id&kind=$kind") },
                        onPhotoImport = { navController.navigate("import/photo") },
                    )
                }
                composable(
                    route = "quiz?bankId={bankId}",
                    arguments = listOf(navArgument("bankId") { type = NavType.LongType; defaultValue = -1L }),
                ) {
                    QuizHubScreen(
                        onOpenSession = { id -> navController.navigate("quiz/session/$id") },
                        onOpenReport = { id -> navController.navigate("quiz/report/$id") },
                        onGoBanks = { navController.navigateTab("banks") },
                    )
                }
                composable(
                    route = "growth?tab={tab}",
                    arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 }),
                ) { entry ->
                    GrowthScreen(initialTab = entry.arguments?.getInt("tab") ?: 0)
                }
                composable("discipline") { DisciplineScreen() }
                composable("settings") {
                    SettingsScreen(
                        onOpenAiConfig = { navController.navigate("settings/ai") },
                        onOpenMemory = { navController.navigate("settings/memory") },
                        onOpenUsage = { navController.navigate("settings/usage") },
                        onOpenBackup = { navController.navigate("settings/backup") },
                        onOpenCheckin = { navController.navigate("checkin") },
                    )
                }
                composable(
                    route = "bank/{bankId}",
                    arguments = listOf(navArgument("bankId") { type = NavType.LongType }),
                ) {
                    BankDetailScreen(
                        onBack = { navController.popBackStack() },
                        onDictation = { id -> navController.navigate("dictation/setup/$id") },
                        onRecite = { id -> navController.navigate("recite/$id") },
                        onQuiz = { id -> navController.navigate("quiz?bankId=$id") },
                        onEditBook = { id -> navController.navigate("book/edit?bankId=$id&kind=${BookKinds.WORD_BANK}") },
                        onPhotoImport = { subject, bookId -> navController.navigate("import/photo?subject=$subject&bookId=$bookId") },
                    )
                }
                composable(
                    route = "book/edit?bankId={bankId}&kind={kind}",
                    arguments = listOf(
                        navArgument("bankId") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("kind") { type = NavType.StringType; defaultValue = BookKinds.WORD_BANK },
                    ),
                ) {
                    BookEditScreen(onDone = { navController.popBackStack() })
                }
                composable(
                    route = "import/photo?subject={subject}&bookId={bookId}",
                    arguments = listOf(
                        navArgument("subject") { type = NavType.StringType; defaultValue = Subjects.ENGLISH },
                        navArgument("bookId") { type = NavType.LongType; defaultValue = 0L },
                    ),
                ) {
                    PhotoImportScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { id, existing ->
                            if (existing) {
                                navController.popBackStack()
                            } else {
                                navController.popBackStack()
                                navController.navigate("bank/$id")
                            }
                        },
                    )
                }
                composable(
                    route = "dictation/setup/{bankId}",
                    arguments = listOf(navArgument("bankId") { type = NavType.LongType }),
                ) {
                    DictationSetupScreen(
                        onBack = { navController.popBackStack() },
                        onStart = { bankId, mode, count, shuffle ->
                            navController.navigate("dictation/session/$bankId?mode=$mode&count=$count&shuffle=$shuffle")
                        },
                    )
                }
                composable(
                    route = "dictation/session/{bankId}?mode={mode}&count={count}&shuffle={shuffle}",
                    arguments = listOf(
                        navArgument("bankId") { type = NavType.LongType },
                        navArgument("mode") { type = NavType.StringType; defaultValue = SessionModes.PAPER },
                        navArgument("count") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("shuffle") { type = NavType.BoolType; defaultValue = true },
                    ),
                ) {
                    DictationSessionScreen(onExit = { navController.popBackStack() })
                }
                composable(
                    route = "recite/{bankId}",
                    arguments = listOf(navArgument("bankId") { type = NavType.LongType }),
                ) {
                    ReciteScreen(onExit = { navController.popBackStack() })
                }
                composable(
                    route = "quiz/session/{sessionId}",
                    arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
                ) {
                    QuizSessionScreen(
                        onExit = { navController.popBackStack() },
                        onReportReady = { id ->
                            navController.navigate("quiz/report/$id") {
                                popUpTo("quiz/session/{sessionId}") { inclusive = true }
                            }
                        },
                    )
                }
                composable(
                    route = "quiz/report/{sessionId}",
                    arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
                ) {
                    QuizReportScreen(onBack = { navController.popBackStack() })
                }
                composable("checkin") { CheckinScreen(onBack = { navController.popBackStack() }) }
                composable("settings/ai") {
                    AiConfigScreen(onBack = { navController.popBackStack() })
                }
                composable("settings/usage") { UsageScreen(onBack = { navController.popBackStack() }) }
                composable("settings/memory") {
                    MemoryScreen(
                        onBack = { navController.popBackStack() },
                        onOpen = { id -> navController.navigate("memory/$id") },
                    )
                }
                composable(
                    route = "memory/{memoryId}",
                    arguments = listOf(navArgument("memoryId") { type = NavType.LongType }),
                ) {
                    MemoryDetailScreen(onBack = { navController.popBackStack() })
                }
                composable("settings/backup") { BackupScreen(onBack = { navController.popBackStack() }) }
            }
        }
    }

    if (celebrations.isNotEmpty()) {
        CelebrationDialog(
            event = celebrations.first(),
            onDismiss = { celebrations = celebrations.drop(1) },
        )
    }
}

@Composable
private fun ToolBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val c = ToolTheme.colors
    val items = listOf(
        BottomItem("home", "今日", ToolIcons.Home),
        BottomItem("banks", "词库", ToolIcons.Library),
        BottomItem("quiz", "检验", ToolIcons.Quiz),
        BottomItem("growth", "成长", ToolIcons.Sprout),
        BottomItem("discipline", "自律", ToolIcons.Timer),
        BottomItem("settings", "设置", ToolIcons.Sliders),
    )
    val selectedColor = if (c.isDeepSeek) c.accent else c.textPrimary
    val selectedPill = if (c.isDeepSeek) c.accentContainer else c.bgSecondary
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.bg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = c.divider)
        Row(Modifier.fillMaxWidth().height(62.dp), verticalAlignment = Alignment.CenterVertically) {
            items.forEach { item ->
                val selected = currentRoute != null && (
                    currentRoute == item.route || currentRoute.startsWith(item.route + "?")
                    )
                val tint by animateColorAsState(if (selected) selectedColor else c.textTertiary, label = "tabTint")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clickable { onSelect(item.route) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            Box(
                                Modifier
                                    .size(width = 40.dp, height = 26.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(selectedPill)
                            )
                        }
                        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(item.label, style = MaterialTheme.typography.labelSmall, color = tint)
                }
            }
        }
    }
}
