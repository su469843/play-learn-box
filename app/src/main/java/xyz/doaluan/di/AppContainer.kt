package xyz.doaluan.di

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import xyz.doaluan.ai.AiClient
import xyz.doaluan.ai.AiService
import xyz.doaluan.data.backup.BackupManager
import xyz.doaluan.data.db.AppDatabase
import xyz.doaluan.data.prefs.SettingsStore
import xyz.doaluan.data.repo.BookRepository
import xyz.doaluan.data.repo.DisciplineRepository
import xyz.doaluan.data.repo.QuizRepository
import xyz.doaluan.data.repo.StudyRepository
import xyz.doaluan.data.repo.UsageRepository
import xyz.doaluan.growth.GrowthRepository
import xyz.doaluan.handwriting.HandwritingJudge
import xyz.doaluan.pomodoro.PomodoroController
import xyz.doaluan.speech.LocalAsr
import xyz.doaluan.speech.SpeechService
import xyz.doaluan.speech.TtsManager
import xyz.doaluan.speech.WavRecorder

class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database: AppDatabase = AppDatabase.get(context)
    val settingsStore = SettingsStore(context)

    val disciplineRepository = DisciplineRepository(database)
    val bookRepository = BookRepository(database)
    val studyRepository = StudyRepository(database, disciplineRepository)
    val quizRepository = QuizRepository(database, disciplineRepository)
    val usageRepository = UsageRepository(database)

    val httpClient = AiClient.defaultHttpClient()
    val aiClient = AiClient(usageRepository, httpClient)
    val aiService = AiService(settingsStore, aiClient)

    val localAsr = LocalAsr(context, httpClient)
    val speechService = SpeechService(settingsStore, aiClient, localAsr)
    val ttsManager = TtsManager(context, settingsStore, aiClient, appScope)
    val handwritingJudge = HandwritingJudge()
    val wavRecorder = WavRecorder()

    val pomodoroController = PomodoroController(disciplineRepository, appScope)
    val backupManager = BackupManager(database, settingsStore)
    val growthRepository = GrowthRepository(database, settingsStore, appScope)

    init {
        appScope.launch {
            runCatching { bookRepository.ensureDefaultMistakeBooks() }
        }
    }
}
