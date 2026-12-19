package com.sevengod007.bambarakuma

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.sevengod007.bambarakuma.data.DjeliaClient
import com.sevengod007.bambarakuma.data.SecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private data class AppPalette(
    val background: Color,
    val surface: Color,
    val border: Color,
    val primaryText: Color,
    val muted: Color,
    val error: Color
)

private val DarkPalette = AppPalette(
    background = Color(0xFF0D1117), surface = Color(0xFF161B22), border = Color(0xFF30363D),
    primaryText = Color(0xFFE6EDF3), muted = Color(0xFF8B949E), error = Color(0xFFF85149)
)
private val LightPalette = AppPalette(
    background = Color(0xFFF4F6F8), surface = Color(0xFFFFFFFF), border = Color(0xFFD0D7DE),
    primaryText = Color(0xFF1F2328), muted = Color(0xFF59636E), error = Color(0xFFB42318)
)
private val Gold = Color(0xFFD4A017)
private val Copper = Color(0xFFC4703A)
private val Green = Color(0xFF3FB950)
private val Red = Color(0xFFF85149)
private val LocalAppPalette = androidx.compose.runtime.staticCompositionLocalOf { DarkPalette }
private val Bg: Color @Composable get() = LocalAppPalette.current.background
private val SurfaceDark: Color @Composable get() = LocalAppPalette.current.surface
private val Border: Color @Composable get() = LocalAppPalette.current.border
private val PrimaryText: Color @Composable get() = LocalAppPalette.current.primaryText
private val Muted: Color @Composable get() = LocalAppPalette.current.muted
private val ThemeError: Color @Composable get() = LocalAppPalette.current.error

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ConversationApp(this) }
    }
}

private data class ConversationTurn(
    val sourceLanguage: String,
    val source: String,
    val targetLanguage: String,
    val translation: String
)

private val conversationTurnsSaver = listSaver<List<ConversationTurn>, String>(
    save = { turns -> turns.flatMap { listOf(it.sourceLanguage, it.source, it.targetLanguage, it.translation) } },
    restore = { saved ->
        saved.chunked(4).mapNotNull { values ->
            if (values.size == 4) ConversationTurn(values[0], values[1], values[2], values[3]) else null
        }
    }
)
private fun defaultUiLanguage(): String = when (Locale.getDefault().language) {
    "zh" -> "ZH"
    "en" -> "EN"
    "fr" -> "FR"
    else -> "EN"
}

private fun text(language: String, key: String): String = when (language) {
    "EN" -> when (key) {
        "subtitle" -> "Conversation interpreter"
        "settings" -> "Settings"
        "configure" -> "Configure"
        "ready" -> "Ready"
        "configureKey" -> "Add your Djelia API key in Settings"
        "copied" -> "Copied"
        "error" -> "Error"
        "microphonePermission" -> "Microphone permission is required."
        "microphoneStart" -> "Could not start the microphone. Check its permission."
        "recordingShort" -> "The recording is too short. Try again."
        "recordingFailed" -> "Recording failed. Try again."
        "recognitionNone" -> "No speech was recognized."
        "recognitionUnavailable" -> "System speech recognition is unavailable."
        "recognitionStart" -> "Could not start speech recognition. Check the system speech service."
        "translationError" -> "Translation failed."
        "audioError" -> "Audio playback failed. Try again."
        "apiKeyError" -> "The Djelia API key was rejected. Check your key."
        "apiRequestError" -> "The request sent to Djelia was invalid."
        "creditError" -> "Djelia credit is insufficient."
        "serviceMissing" -> "The requested Djelia service is unavailable."
        "rateLimited" -> "Too many requests. Try again shortly."
        "serviceUnavailable" -> "Djelia is temporarily unavailable. Try again later."
        "serviceError" -> "Djelia returned an error."
        "responseEmpty" -> "Djelia returned an empty response."
        "responseUnreadable" -> "The service returned an unreadable response."
        "recognitionError" -> "Djelia could not recognize the speech."
        "voiceError" -> "Djelia returned no audio."
        "audioTooLarge" -> "The audio file is too large."
        "encryptionError" -> "Could not encrypt the key on this device. Try again."
        "keyRequired" -> "Enter an API key."
        "keyInvalid" -> "The saved key is invalid. Enter a new key."
        "keyWhitespace" -> "The key cannot contain spaces or line breaks."
        "keyEncrypt" -> "Could not encrypt the key on this device. Try again."
        "voiceUnavailable" -> "That voice is unavailable. Choose Moussa."
        "recognitionFailed" -> "Speech recognition failed. Try again."
        "listening" -> "Listening…"
        "recording" -> "Recording…"
        "transcribing" -> "Recognizing Bambara…"
        "translating" -> "Translating…"
        "translated" -> "Translation complete"
        "generating" -> "Generating audio…"
        "playing" -> "Playing…"
        "done" -> "Done"
        "audioStopped" -> "Audio stopped"
        "invalidKey" -> "Invalid API key"
        "micUnavailable" -> "Microphone unavailable"
        "conversationEmpty" -> "Your conversation will appear here"
        "tapMic" -> "Tap the microphone to speak"
        "chooseLanguage" -> "Choose language"
        "keyboard" -> "Type"
        "speakLanguage" -> "Speak %s"
        "typeLanguage" -> "Type in %s"
        "translationTarget" -> "Translate to %s"
        "recognizing" -> "Recognizing…"
        "listen" -> "Listen"
        "copy" -> "Copy"
        "you" -> "You"
        "bambaraSpeaker" -> "Bambara speaker"
        "typeMessage" -> "Type a message…"
        "send" -> "Send"
        "clear" -> "Clear"
        "swap" -> "Swap languages"
        "stop" -> "Stop"
        "apiKey" -> "Djelia API key"
        "apiKeyDescription" -> "Your key is encrypted on this device and is not bundled in the app."
        "interfaceLanguage" -> "Interface language"
        "displayMode" -> "Display mode"
        "displayLight" -> "Day"
        "displayDark" -> "Night"
        "displaySystem" -> "Follow system"
        "speechCache" -> "Bambara speech cache"
        "speechCacheDescription" -> "Generated Bambara audio is saved on this device to avoid repeat API calls."
        "clearSpeechCache" -> "Clear speech cache"
        "speechCacheCleared" -> "Speech cache cleared"
        "ttsUnavailable" -> "System text-to-speech is unavailable."
        "showKey" -> "Show API key"
        "hideKey" -> "Hide API key"
        "save" -> "Save"
        "cancel" -> "Cancel"
        "apiKeyRequired" -> "Add your Djelia API key in Settings to translate."
        "languageChinese" -> "中文"
        "languageEnglish" -> "English"
        "languageFrench" -> "Français"
        else -> key
    }
    "FR" -> when (key) {
        "subtitle" -> "Interprète conversationnel"
        "settings" -> "Réglages"
        "configure" -> "Configurer"
        "ready" -> "Prêt"
        "configureKey" -> "Ajoutez votre clé API Djelia dans les réglages"
        "copied" -> "Copié"
        "microphonePermission" -> "L’autorisation du microphone est nécessaire."
        "microphoneStart" -> "Impossible de démarrer le microphone. Vérifiez son autorisation."
        "recordingShort" -> "Enregistrement trop court. Réessayez."
        "recordingFailed" -> "L’enregistrement a échoué. Réessayez."
        "recognitionFailed" -> "La reconnaissance vocale a échoué. Réessayez."
        "recognitionNone" -> "Aucune parole reconnue."
        "recognitionUnavailable" -> "La reconnaissance vocale du système n’est pas disponible."
        "recognitionStart" -> "Impossible de démarrer la reconnaissance vocale. Vérifiez le service système."
        "translationError" -> "Échec de la traduction."
        "audioError" -> "Impossible de lire cet audio. Réessayez."
        "apiKeyError" -> "La clé API Djelia a été refusée. Vérifiez votre clé."
        "apiRequestError" -> "La demande envoyée à Djelia est invalide."
        "creditError" -> "Crédit Djelia insuffisant."
        "serviceMissing" -> "Le service Djelia demandé est indisponible."
        "rateLimited" -> "Trop de demandes. Réessayez dans un instant."
        "serviceUnavailable" -> "Djelia est temporairement indisponible. Réessayez plus tard."
        "serviceError" -> "Djelia a renvoyé une erreur."
        "responseEmpty" -> "Djelia a renvoyé une réponse vide."
        "responseUnreadable" -> "Le service a renvoyé une réponse illisible."
        "recognitionError" -> "Djelia n’a pas reconnu la parole."
        "voiceError" -> "Djelia n’a renvoyé aucun audio."
        "audioTooLarge" -> "Le fichier audio est trop volumineux."
        "encryptionError" -> "Impossible de chiffrer la clé sur cet appareil. Réessayez."
        "keyRequired" -> "Saisissez une clé API."
        "error" -> "Erreur"
        "listening" -> "Écoute…"
        "recording" -> "Enregistrement…"
        "transcribing" -> "Reconnaissance Bambara…"
        "translating" -> "Traduction…"
        "translated" -> "Traduction terminée"
        "generating" -> "Génération audio…"
        "playing" -> "Lecture…"
        "done" -> "Terminé"
        "audioStopped" -> "Audio arrêté"
        "invalidKey" -> "Clé API invalide"
        "micUnavailable" -> "Microphone indisponible"
        "conversationEmpty" -> "Votre conversation apparaîtra ici"
        "tapMic" -> "Appuyez sur le microphone pour parler"
        "chooseLanguage" -> "Choisissez la langue"
        "keyboard" -> "Écrire"
        "speakLanguage" -> "Parler en %s"
        "typeLanguage" -> "Écrire en %s"
        "translationTarget" -> "Traduire en %s"
        "recognizing" -> "Reconnaissance…"
        "listen" -> "Écouter"
        "copy" -> "Copier"
        "you" -> "Vous"
        "bambaraSpeaker" -> "Locuteur Bambara"
        "typeMessage" -> "Écrivez un message…"
        "send" -> "Envoyer"
        "clear" -> "Effacer"
        "swap" -> "Inverser les langues"
        "stop" -> "Arrêter"
        "apiKey" -> "Clé API Djelia"
        "apiKeyDescription" -> "Votre clé est chiffrée sur cet appareil et n’est pas intégrée à l’application."
        "interfaceLanguage" -> "Langue de l’interface"
        "displayMode" -> "Mode d’affichage"
        "displayLight" -> "Jour"
        "displayDark" -> "Nuit"
        "displaySystem" -> "Selon le système"
        "speechCache" -> "Cache vocal Bambara"
        "speechCacheDescription" -> "L’audio Bambara généré est enregistré sur cet appareil pour éviter les appels API répétés."
        "clearSpeechCache" -> "Vider le cache vocal"
        "speechCacheCleared" -> "Cache vocal vidé"
        "ttsUnavailable" -> "La synthèse vocale du système n’est pas disponible."
        "showKey" -> "Afficher la clé API"
        "hideKey" -> "Masquer la clé API"
        "save" -> "Enregistrer"
        "cancel" -> "Annuler"
        "apiKeyRequired" -> "Ajoutez votre clé API Djelia dans les réglages pour traduire."
        "languageChinese" -> "中文"
        "languageEnglish" -> "English"
        "languageFrench" -> "Français"
        else -> key
    }
    else -> when (key) {
        "subtitle" -> "同传对话"
        "settings" -> "设置"
        "configure" -> "配置"
        "ready" -> "准备就绪"
        "configureKey" -> "请在设置中添加 Djelia API 密钥"
        "copied" -> "已复制"
        "error" -> "错误"
        "microphonePermission" -> "需要麦克风权限，也可以使用文字输入。"
        "microphoneStart" -> "无法启动麦克风，请检查权限。"
        "recordingShort" -> "录音太短，请重试。"
        "recordingFailed" -> "录音失败，请重试。"
        "recognitionNone" -> "没有识别到语音。"
        "recognitionUnavailable" -> "此设备的系统语音识别服务不可用，可改用文字输入。"
        "recognitionStart" -> "无法启动语音识别，请检查系统语音服务。"
        "recognitionFailed" -> "语音识别失败，请重试。"
        "translationError" -> "翻译失败，请重试。"
        "audioError" -> "无法播放语音，请重试。"
        "apiKeyError" -> "Djelia API 密钥被拒绝，请检查密钥。"
        "apiRequestError" -> "发送给 Djelia 的请求无效。"
        "creditError" -> "Djelia 余额不足。"
        "serviceMissing" -> "请求的 Djelia 服务不可用。"
        "rateLimited" -> "请求过于频繁，请稍后重试。"
        "serviceUnavailable" -> "Djelia 暂时不可用，请稍后重试。"
        "serviceError" -> "Djelia 服务返回错误。"
        "responseEmpty" -> "Djelia 返回了空内容。"
        "responseUnreadable" -> "无法读取服务返回的内容。"
        "recognitionError" -> "未能识别班巴拉语，请重试或改用文字输入。"
        "audioTooLarge" -> "录音文件过大，请缩短录音。"
        "listening" -> "正在听…"
        "recording" -> "正在录音…"
        "transcribing" -> "正在识别班巴拉语…"
        "translating" -> "正在翻译…"
        "translated" -> "翻译完成"
        "generating" -> "正在生成语音…"
        "playing" -> "正在播放…"
        "done" -> "完成"
        "audioStopped" -> "已停止语音"
        "invalidKey" -> "API 密钥无效"
        "micUnavailable" -> "麦克风不可用"
        "conversationEmpty" -> "对话内容会显示在这里"
        "tapMic" -> "点击麦克风开始说话"
        "chooseLanguage" -> "选择语言"
        "keyboard" -> "文字输入"
        "speakLanguage" -> "说%s"
        "typeLanguage" -> "输入%s文字"
        "translationTarget" -> "翻译成%s"
        "recognizing" -> "正在识别…"
        "listen" -> "朗读"
        "copy" -> "复制"
        "you" -> "你"
        "bambaraSpeaker" -> "班巴拉语说话者"
        "typeMessage" -> "输入文字…"
        "send" -> "发送"
        "clear" -> "清空"
        "swap" -> "交换语言"
        "stop" -> "停止"
        "apiKey" -> "Djelia API 密钥"
        "apiKeyDescription" -> "密钥会在本机加密保存，不会内置到应用中。"
        "interfaceLanguage" -> "界面语言"
        "displayMode" -> "显示模式"
        "displayLight" -> "日间"
        "displayDark" -> "夜间"
        "displaySystem" -> "跟随系统"
        "speechCache" -> "班巴拉语音缓存"
        "speechCacheDescription" -> "生成的班巴拉语音会保存在本机，重复播放时无需再次调用 API。"
        "clearSpeechCache" -> "清除语音缓存"
        "speechCacheCleared" -> "语音缓存已清除"
        "ttsUnavailable" -> "系统文字转语音不可用。"
        "showKey" -> "显示 API 密钥"
        "hideKey" -> "隐藏 API 密钥"
        "save" -> "保存"
        "cancel" -> "取消"
        "apiKeyRequired" -> "请在设置中添加 Djelia API 密钥后再翻译。"
        "languageChinese" -> "中文"
        "languageEnglish" -> "English"
        "languageFrench" -> "Français"
        else -> key
    }
}

private fun languageName(language: String, uiLanguage: String): String = when (language) {
    "bam_Latn" -> when (uiLanguage) {
        "EN" -> "Bambara"
        "FR" -> "Bamanankan"
        else -> "班巴拉语"
    }
    "eng_Latn" -> "English"
    else -> "Français"
}

private fun localizedStatus(status: String, uiLanguage: String): String = when (status) {
    "Configurez votre clé API Djelia" -> text(uiLanguage, "configureKey")
    "Prêt" -> text(uiLanguage, "ready")
    "Écoute…" -> text(uiLanguage, "listening")
    "Enregistrement…" -> text(uiLanguage, "recording")
    "Reconnaissance Bambara…" -> text(uiLanguage, "transcribing")
    "Reconnaissance…" -> text(uiLanguage, "recognizing")
    "Traduction…" -> text(uiLanguage, "translating")
    "Traduction terminée" -> text(uiLanguage, "translated")
    "Génération audio…" -> text(uiLanguage, "generating")
    "Lecture…" -> text(uiLanguage, "playing")
    "Terminé" -> text(uiLanguage, "done")
    "Audio arrêté" -> text(uiLanguage, "audioStopped")
    "Clé API invalide" -> text(uiLanguage, "invalidKey")
    "Microphone indisponible" -> text(uiLanguage, "micUnavailable")
    "Copié" -> text(uiLanguage, "copied")
    "Erreur" -> text(uiLanguage, "error")
    else -> status
}

private fun localizedError(message: String?, uiLanguage: String): String {
    return when (message) {
        "L'autorisation du microphone est nécessaire." -> text(uiLanguage, "microphonePermission")
        "Impossible de démarrer le microphone. Vérifiez son autorisation." -> text(uiLanguage, "microphoneStart")
        "Enregistrement trop court. Réessayez." -> text(uiLanguage, "recordingShort")
        "L'enregistrement a échoué. Réessayez." -> text(uiLanguage, "recordingFailed")
        "Aucune parole reconnue." -> text(uiLanguage, "recognitionNone")
        "La reconnaissance vocale du système n'est pas disponible sur cet appareil." -> text(uiLanguage, "recognitionUnavailable")
        "Impossible de démarrer la reconnaissance vocale. Vérifiez le service vocal du système." -> text(uiLanguage, "recognitionStart")
        "La réponse de traduction est vide.",
        "Le service Djelia a renvoyé une réponse vide." -> text(uiLanguage, "responseEmpty")
        "Le service a renvoyé une réponse illisible." -> text(uiLanguage, "responseUnreadable")
        "Le service n'a pas reconnu de parole." -> text(uiLanguage, "recognitionError")
        "La demande envoyée au service Djelia est invalide." -> text(uiLanguage, "apiRequestError")
        "Clé API refusée ou accès non autorisé. Vérifiez votre clé Djelia." -> text(uiLanguage, "apiKeyError")
        "Crédit Djelia insuffisant." -> text(uiLanguage, "creditError")
        "Le modèle ou le service demandé est introuvable." -> text(uiLanguage, "serviceMissing")
        "Le fichier audio est trop volumineux." -> text(uiLanguage, "audioTooLarge")
        "Trop de demandes. Réessayez dans un instant." -> text(uiLanguage, "rateLimited")
        "Le service Djelia est temporairement indisponible. Réessayez plus tard." -> text(uiLanguage, "serviceUnavailable")
        else -> when {
            message?.startsWith("La reconnaissance vocale a échoué") == true -> text(uiLanguage, "recognitionFailed")
            message?.startsWith("Erreur du service Djelia") == true -> text(uiLanguage, "serviceError")
            message?.contains("traduction", ignoreCase = true) == true -> text(uiLanguage, "translationError")
            message?.contains("audio", ignoreCase = true) == true -> text(uiLanguage, "audioError")
            message.isNullOrBlank() -> text(uiLanguage, "error")
            else -> message
        }
    }
}

@Composable
private fun ConversationApp(activity: ComponentActivity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val secretStore = remember { SecretStore(context.applicationContext) }
    val uiPreferences = remember { context.getSharedPreferences("ui_settings", Context.MODE_PRIVATE) }
    val initialUiLanguage = remember { uiPreferences.getString("ui_language", defaultUiLanguage()) ?: defaultUiLanguage() }
    val initialDisplayMode = remember { uiPreferences.getString("display_mode", "system") ?: "system" }
    var uiLanguage by rememberSaveable { mutableStateOf(initialUiLanguage) }
    var displayMode by rememberSaveable { mutableStateOf(initialDisplayMode) }
    val ui = { key: String -> text(uiLanguage, key) }
    var apiKey by remember { mutableStateOf(secretStore.load().orEmpty()) }
    var showKeyDialog by remember { mutableStateOf(apiKey.isBlank()) }
    var keyDraft by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    var partnerLanguage by rememberSaveable { mutableStateOf("fra_Latn") }
    var partnerDraft by rememberSaveable { mutableStateOf("") }
    var bambaraDraft by rememberSaveable { mutableStateOf("") }
    var keyboardSide by rememberSaveable { mutableStateOf<String?>(null) }
    var captureSide by remember { mutableStateOf<ConversationSide?>(null) }
    var pendingPermissionSide by remember { mutableStateOf<ConversationSide?>(null) }
    var captureSession by remember { mutableIntStateOf(0) }
    var finishingRecognition by remember { mutableStateOf(false) }
    var turns by rememberSaveable(stateSaver = conversationTurnsSaver) { mutableStateOf(emptyList<ConversationTurn>()) }
    var busy by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(if (apiKey.isBlank()) "Configurez votre clé API Djelia" else "Prêt") }
    var error by remember { mutableStateOf("") }
    var systemTtsReady by remember { mutableStateOf(false) }
    var systemTtsSpeaking by remember { mutableStateOf(false) }
    val systemTts = remember(context) {
        TextToSpeech(context) { result -> systemTtsReady = result == TextToSpeech.SUCCESS }
    }
    val speechCache = remember { SpeechCache(File(context.cacheDir, "speech-cache")) }
    DisposableEffect(systemTts) {
        systemTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { systemTtsSpeaking = true; status = "Lecture…" }
            override fun onDone(utteranceId: String?) { systemTtsSpeaking = false; status = "Prêt" }
            override fun onError(utteranceId: String?) { systemTtsSpeaking = false; status = "Erreur" }
        })
        onDispose {
            systemTts.stop()
            systemTts.shutdown()
        }
    }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordFile by remember { mutableStateOf<File?>(null) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playbackFile by remember { mutableStateOf<File?>(null) }
    var keyError by remember { mutableStateOf("") }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun stopPlayback() {
        val hadPlayback = player != null || systemTtsSpeaking
        runCatching { player?.release() }
        player = null
        playbackFile = null
        runCatching { systemTts.stop() }
        systemTtsSpeaking = false
        if (hadPlayback) status = "Prêt"
    }

    fun stopCapture() {
        // Invalidate callbacks before releasing a recognizer that may still reply.
        captureSession += 1
        captureSide = null
        pendingPermissionSide = null
        finishingRecognition = false
        listening = false
        val speech = recognizer
        recognizer = null
        runCatching { speech?.cancel() }
        runCatching { speech?.destroy() }
        runCatching { recorder?.release() }
        recorder = null
        recording = false
        recordFile?.delete()
        recordFile = null
    }

    fun requireApiKey(): DjeliaClient? {
        if (apiKey.isBlank()) {
            keyDraft = ""
            showKeyDialog = true
            status = "Configurez votre clé API Djelia"
            return null
        }
        return try {
            DjeliaClient(apiKey)
        } catch (_: Exception) {
            keyDraft = ""
            keyError = "La clé enregistrée est invalide. Saisissez une nouvelle clé."
            showKeyDialog = true
            status = "Clé API invalide"
            null
        }
    }

    fun runTextTranslation(side: ConversationSide, value: String, clearDraft: Boolean = false) {
        val sourceText = value.trim()
        if (sourceText.isEmpty() || busy || recording || listening) return
        val client = requireApiKey() ?: return
        val direction = conversationDirection(side, partnerLanguage)
        stopPlayback()
        busy = true
        error = ""
        status = "Traduction…"
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    client.translate(sourceText, direction.source, direction.target)
                }
                turns = turns + ConversationTurn(direction.source, sourceText, direction.target, result)
                if (clearDraft) {
                    if (side == ConversationSide.Partner) partnerDraft = "" else bambaraDraft = ""
                    keyboardSide = null
                }
                status = "Traduction terminée"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Erreur de traduction"
                status = "Erreur"
            } finally { busy = false }
        }
    }

    fun copyText(value: String) {
        if (value.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Bambara Kuma", value))
        status = "Copié"
    }

    fun playText(value: String, language: String) {
        if (value.isBlank() || busy || recording || listening) return
        if (player != null || systemTtsSpeaking) {
            stopPlayback()
            return
        }
        if (usesSystemTextToSpeech(language)) {
            if (!systemTtsReady) {
                error = "System text-to-speech is unavailable."
                status = "Erreur"
                return
            }
            val locale = if (language == "fra_Latn") Locale.FRENCH else Locale.ENGLISH
            if (systemTts.setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) {
                error = "System text-to-speech is unavailable."
                status = "Erreur"
                return
            }
            systemTtsSpeaking = true
            status = "Lecture…"
            systemTts.speak(value, TextToSpeech.QUEUE_FLUSH, null, "system-${System.nanoTime()}")
            return
        }
        val client = requireApiKey() ?: return
        busy = true
        error = ""
        status = "Génération audio…"
        scope.launch {
            var audioFile: File? = null
            try {
                audioFile = withContext(Dispatchers.IO) { speechCache.find(value) }
                    ?: withContext(Dispatchers.IO) {
                        speechCache.store(value, client.synthesize(value, "moussa"))
                    }
                if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    status = "Prêt"
                    return@launch
                }
                playbackFile = audioFile
                val mediaPlayer = MediaPlayer()
                player = mediaPlayer
                mediaPlayer.setDataSource(audioFile.absolutePath)
                mediaPlayer.setOnCompletionListener { stopPlayback(); status = "Prêt" }
                mediaPlayer.setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    error = "Impossible de lire cet audio. Réessayez."
                    status = "Erreur"
                    true
                }
                withContext(Dispatchers.IO) { mediaPlayer.prepare() }
                if (player === mediaPlayer) {
                    mediaPlayer.start()
                    status = "Lecture…"
                }
            } catch (e: CancellationException) {
                stopPlayback()
                throw e
            } catch (e: Exception) {
                stopPlayback()
                error = e.message ?: "Erreur audio"
                status = "Erreur"
            } finally { busy = false }
        }
    }

    fun translateRecording(file: File) {
        val client = requireApiKey()
        if (client == null) { file.delete(); return }
        val direction = conversationDirection(ConversationSide.Bambara, partnerLanguage)
        stopPlayback()
        busy = true
        error = ""
        status = "Reconnaissance Bambara…"
        scope.launch {
            try {
                val transcript = withContext(Dispatchers.IO) { client.transcribe(file) }
                status = "Traduction…"
                val result = withContext(Dispatchers.IO) {
                    client.translate(transcript, direction.source, direction.target)
                }
                turns = turns + ConversationTurn(direction.source, transcript, direction.target, result)
                status = "Terminé"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Échec de la reconnaissance"
                status = "Erreur"
            } finally {
                busy = false
                file.delete()
            }
        }
    }

    fun beginCapture(side: ConversationSide) {
        if (busy || recording || listening || requireApiKey() == null) return
        stopPlayback()
        keyboardSide = null
        finishingRecognition = false
        captureSession += 1
        val session = captureSession
        captureSide = side
        if (side == ConversationSide.Bambara) {
            startRecording(context, { mediaRecorder, file ->
                recorder = mediaRecorder
                recordFile = file
                captureSide = side
                recording = true
                status = "Enregistrement…"
                error = ""
            }, { captureSide = null; error = it; status = "Erreur" })
        } else {
            startSpeechRecognition(activity, partnerLanguage, {
                recognizer = it
                captureSide = side
                listening = true
                status = "Écoute…"
                error = ""
            }, { textValue ->
                if (session == captureSession && captureSide == side) {
                    listening = false
                    finishingRecognition = false
                    captureSide = null
                    recognizer = null
                    runTextTranslation(side, textValue)
                }
            }, {
                if (session == captureSession && captureSide == side) {
                    error = it
                    listening = false
                    finishingRecognition = false
                    captureSide = null
                    recognizer = null
                    status = "Erreur"
                }
            })
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val side = pendingPermissionSide
        pendingPermissionSide = null
        if (!granted) {
            error = "L'autorisation du microphone est nécessaire."
            status = "Microphone indisponible"
        } else if (side != null && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            beginCapture(side)
        }
    }

    fun toggleCapture(side: ConversationSide) {
        if (busy || pendingPermissionSide != null) return
        if (recording || listening) {
            if (captureSide != side) return
            if (recording) {
                stopRecording(recorder, recordFile, { file ->
                    recorder = null
                    recordFile = null
                    recording = false
                    captureSide = null
                    translateRecording(file)
                }, {
                    error = it
                    recorder = null
                    recordFile = null
                    recording = false
                    captureSide = null
                    status = "Erreur"
                })
            } else if (!finishingRecognition) {
                // Stop accepting speech, but keep the final recognition result.
                finishingRecognition = true
                status = "Reconnaissance…"
                runCatching { recognizer?.stopListening() }.onFailure {
                    stopCapture()
                    error = "Aucune parole reconnue."
                    status = "Erreur"
                }
            }
        } else if (hasMicPermission(context)) {
            beginCapture(side)
        } else {
            pendingPermissionSide = side
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val hadAudio = recording || listening || player != null
                stopCapture()
                stopPlayback()
                if (hadAudio) status = "Audio arrêté"
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopCapture()
            stopPlayback()
        }
    }

    val canInteract = !busy && !recording && !listening && pendingPermissionSide == null
    val activeKeyboardSide = ConversationSide.entries.firstOrNull { it.name == keyboardSide }
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (displayMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val palette = if (useDarkTheme) DarkPalette else LightPalette

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(colorScheme = if (useDarkTheme) darkColorScheme(
            primary = Gold, secondary = Copper, background = Bg, surface = SurfaceDark,
            onPrimary = Color.White, onBackground = PrimaryText, onSurface = PrimaryText, error = ThemeError
        ) else lightColorScheme(
            primary = Color(0xFF8A6500), secondary = Color(0xFF9A4F20), background = Bg, surface = SurfaceDark,
            onPrimary = Color.White, onBackground = PrimaryText, onSurface = PrimaryText, error = ThemeError
        )) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                ConversationHeader(
                    configured = apiKey.isNotBlank(),
                    title = ui("settings"),
                    subtitle = ui("subtitle"),
                    enabled = canInteract
                ) { keyDraft = apiKey; keyVisible = false; keyError = ""; showKeyDialog = true }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (turns.isEmpty()) {
                        Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(22.dp)) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 42.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🎙", fontSize = 42.sp)
                                Spacer(Modifier.height(12.dp))
                                Text(ui("conversationEmpty"), color = PrimaryText, fontSize = 17.sp, textAlign = TextAlign.Center)
                                Text(ui("tapMic"), color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    } else {
                        turns.forEach { turn ->
                            ConversationTurnCard(turn, uiLanguage, canInteract, ::copyText) { value, language -> playText(value, language) }
                        }
                        TextButton(onClick = { turns = emptyList() }, enabled = canInteract, modifier = Modifier.align(Alignment.End)) {
                            Text(ui("clear"), color = Muted)
                        }
                    }
                    if (error.isNotBlank()) {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF351B1B)), shape = RoundedCornerShape(12.dp)) {
                            Text(localizedError(error, uiLanguage), color = Color(0xFFFFB4AB), modifier = Modifier.padding(14.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Column(
                    Modifier.fillMaxWidth().background(SurfaceDark).imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PartnerLanguageSelector(partnerLanguage, uiLanguage, canInteract, Modifier.weight(1f)) {
                            partnerLanguage = it
                            error = ""
                            stopPlayback()
                        }
                        LanguagePanel(languageName(BAMBARA_LANGUAGE, uiLanguage), Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (busy || finishingRecognition) {
                            CircularProgressIndicator(Modifier.size(14.dp), color = Gold, strokeWidth = 2.dp)
                        }
                        Text(localizedStatus(status, uiLanguage), color = Muted, fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SpeakerControls(
                            languageName(partnerLanguage, uiLanguage), uiLanguage,
                            captureSide == ConversationSide.Partner && listening,
                            !busy && !finishingRecognition && pendingPermissionSide == null &&
                                (!recording && !listening || captureSide == ConversationSide.Partner),
                            canInteract, Modifier.weight(1f),
                            { toggleCapture(ConversationSide.Partner) },
                            { stopPlayback(); keyboardSide = ConversationSide.Partner.name }
                        )
                        SpeakerControls(
                            languageName(BAMBARA_LANGUAGE, uiLanguage), uiLanguage,
                            captureSide == ConversationSide.Bambara && recording,
                            !busy && !finishingRecognition && pendingPermissionSide == null &&
                                (!recording && !listening || captureSide == ConversationSide.Bambara),
                            canInteract, Modifier.weight(1f),
                            { toggleCapture(ConversationSide.Bambara) },
                            { stopPlayback(); keyboardSide = ConversationSide.Bambara.name }
                        )
                    }
                }
            }
        }

        if (activeKeyboardSide != null && !showKeyDialog) {
            val direction = conversationDirection(activeKeyboardSide, partnerLanguage)
            SideTextInputDialog(
                languageName(direction.source, uiLanguage),
                languageName(direction.target, uiLanguage),
                if (activeKeyboardSide == ConversationSide.Partner) partnerDraft else bambaraDraft,
                uiLanguage, !busy, if (error.isBlank()) "" else localizedError(error, uiLanguage),
                { if (activeKeyboardSide == ConversationSide.Partner) partnerDraft = it else bambaraDraft = it },
                {
                    val draft = if (activeKeyboardSide == ConversationSide.Partner) partnerDraft else bambaraDraft
                    runTextTranslation(activeKeyboardSide, draft, clearDraft = true)
                },
                { keyboardSide = null }
            )
        }

        if (showKeyDialog) {
            AlertDialog(
                onDismissRequest = { keyDraft = ""; keyVisible = false; keyError = ""; showKeyDialog = false },
                title = { Text(ui("settings")) },
                text = {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(ui("interfaceLanguage"), color = PrimaryText, fontWeight = FontWeight.SemiBold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChoiceButton(ui("languageChinese"), uiLanguage == "ZH", Modifier.fillMaxWidth()) {
                                uiLanguage = "ZH"
                                uiPreferences.edit { putString("ui_language", "ZH") }
                            }
                            ChoiceButton(ui("languageEnglish"), uiLanguage == "EN", Modifier.fillMaxWidth()) {
                                uiLanguage = "EN"
                                uiPreferences.edit { putString("ui_language", "EN") }
                            }
                            ChoiceButton(ui("languageFrench"), uiLanguage == "FR", Modifier.fillMaxWidth()) {
                                uiLanguage = "FR"
                                uiPreferences.edit { putString("ui_language", "FR") }
                            }
                        }
                        Text(ui("displayMode"), color = PrimaryText, fontWeight = FontWeight.SemiBold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChoiceButton(ui("displayLight"), displayMode == "light", Modifier.fillMaxWidth()) {
                                displayMode = "light"
                                uiPreferences.edit { putString("display_mode", "light") }
                            }
                            ChoiceButton(ui("displayDark"), displayMode == "dark", Modifier.fillMaxWidth()) {
                                displayMode = "dark"
                                uiPreferences.edit { putString("display_mode", "dark") }
                            }
                            ChoiceButton(ui("displaySystem"), displayMode == "system", Modifier.fillMaxWidth()) {
                                displayMode = "system"
                                uiPreferences.edit { putString("display_mode", "system") }
                            }
                        }
                        Text(ui("apiKey"), color = PrimaryText, fontWeight = FontWeight.SemiBold)
                        Text(ui("apiKeyDescription"), color = Muted, fontSize = 12.sp)
                        OutlinedTextField(
                            value = keyDraft,
                            onValueChange = { keyDraft = it; keyError = "" },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation('*'),
                            trailingIcon = {
                                if (keyDraft.isNotBlank()) {
                                    IconButton(onClick = { keyVisible = !keyVisible }) {
                                        Icon(
                                            painterResource(if (keyVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                                            contentDescription = ui(if (keyVisible) "hideKey" else "showKey"),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        )
                        if (keyError.isNotBlank()) Text(keyError, color = MaterialTheme.colorScheme.error)
                        Text(ui("speechCache"), color = PrimaryText, fontWeight = FontWeight.SemiBold)
                        Text(ui("speechCacheDescription"), color = Muted, fontSize = 12.sp)
                        OutlinedButton(
                            onClick = { speechCache.clear(); status = "Speech cache cleared" },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(ui("clearSpeechCache"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    val trimmedKey = keyDraft.trim()
                    if (trimmedKey.isBlank()) keyError = text(uiLanguage, "keyRequired")
                    else if (trimmedKey.any { it.code !in 33..126 }) keyError = text(uiLanguage, "keyWhitespace")
                    else try {
                        secretStore.save(trimmedKey)
                        apiKey = trimmedKey
                        keyDraft = ""
                        keyVisible = false
                        keyError = ""
                        showKeyDialog = false
                        status = "Prêt"
                        error = ""
                    } catch (_: Exception) { keyError = text(uiLanguage, "keyEncrypt") }
                }) { Text(ui("save")) } },
                dismissButton = { TextButton(onClick = { keyDraft = ""; keyVisible = false; keyError = ""; showKeyDialog = false }) { Text(ui("cancel")) } }
            )
        }
        }
    }
}

@Composable
private fun ConversationHeader(configured: Boolean, title: String, subtitle: String, enabled: Boolean, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Bambara Kuma", color = PrimaryText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        TextButton(onClick = onSettings, enabled = enabled) {
            Text(if (configured) "⚙" else "⚙  $title", color = Gold)
        }
    }
}

@Composable
private fun LanguagePanel(label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Bg), shape = RoundedCornerShape(16.dp)) {
        Text(label, color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp, horizontal = 6.dp))
    }
}

@Composable
private fun PartnerLanguageSelector(
    language: String, uiLanguage: String, enabled: Boolean, modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Card(
            modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { expanded = true },
            colors = CardDefaults.cardColors(containerColor = Bg), shape = RoundedCornerShape(16.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text(languageName(language, uiLanguage), color = PrimaryText, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Icon(painterResource(R.drawable.ic_expand_more), text(uiLanguage, "chooseLanguage"),
                    tint = Gold, modifier = Modifier.size(22.dp))
            }
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            PARTNER_LANGUAGES.forEach { code ->
                DropdownMenuItem(
                    text = { Text(languageName(code, uiLanguage), color = if (code == language) Gold else PrimaryText) },
                    onClick = { expanded = false; onSelect(code) }
                )
            }
        }
    }
}

@Composable
private fun SpeakerControls(
    language: String, uiLanguage: String, active: Boolean, micEnabled: Boolean,
    keyboardEnabled: Boolean, modifier: Modifier = Modifier,
    onMicrophone: () -> Unit, onKeyboard: () -> Unit
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(onClick = onMicrophone, enabled = micEnabled, modifier = Modifier.size(76.dp),
            shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = if (active) Red else Copper)) {
            Icon(painterResource(if (active) R.drawable.ic_stop else R.drawable.ic_mic),
                if (active) text(uiLanguage, "stop") else text(uiLanguage, "speakLanguage").format(language),
                modifier = Modifier.size(30.dp))
        }
        Text(if (active) text(uiLanguage, "stop") else text(uiLanguage, "tapMic"),
            color = if (active) Color(0xFFFFB4AB) else Muted, fontSize = 11.sp,
            textAlign = TextAlign.Center, modifier = Modifier.heightIn(min = 30.dp))
        TextButton(onClick = onKeyboard, enabled = keyboardEnabled) {
            Icon(painterResource(R.drawable.ic_keyboard), text(uiLanguage, "typeLanguage").format(language),
                modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(text(uiLanguage, "keyboard"), fontSize = 13.sp)
        }
    }
}

@Composable
private fun SideTextInputDialog(
    sourceLabel: String, targetLabel: String, value: String, uiLanguage: String,
    enabled: Boolean, error: String, onValueChange: (String) -> Unit,
    onSend: () -> Unit, onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focusRequester.requestFocus(); keyboard?.show() }
    AlertDialog(
        onDismissRequest = { if (enabled) onDismiss() },
        title = { Text(text(uiLanguage, "typeLanguage").format(sourceLabel)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text(uiLanguage, "translationTarget").format(targetLabel), color = Muted, fontSize = 13.sp)
                OutlinedTextField(value, onValueChange,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester), enabled = enabled,
                    minLines = 3, maxLines = 6, placeholder = { Text(text(uiLanguage, "typeMessage")) })
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { keyboard?.hide(); onSend() }, enabled = enabled && value.isNotBlank()) {
                if (!enabled) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(text(uiLanguage, "send"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = enabled) { Text(text(uiLanguage, "cancel")) } }
    )
}

@Composable
private fun ConversationTurnCard(
    turn: ConversationTurn,
    uiLanguage: String,
    actionsEnabled: Boolean,
    onCopy: (String) -> Unit,
    onSpeak: (String, String) -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(languageName(turn.sourceLanguage, uiLanguage), color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(turn.source, color = PrimaryText, fontSize = 18.sp, lineHeight = 25.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (canReadAloud(turn.sourceLanguage)) {
                    TextButton(onClick = { onSpeak(turn.source, turn.sourceLanguage) }, enabled = actionsEnabled) {
                        Text("🔊  ${text(uiLanguage, "listen")}")
                    }
                }
                TextButton(onClick = { onCopy(turn.source) }, enabled = actionsEnabled) {
                    Text("📋  ${text(uiLanguage, "copy")}")
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Border))
            Text(languageName(turn.targetLanguage, uiLanguage), color = Copper, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(turn.translation, color = PrimaryText, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (canReadAloud(turn.targetLanguage)) {
                    TextButton(onClick = { onSpeak(turn.translation, turn.targetLanguage) }, enabled = actionsEnabled) {
                        Text("🔊  ${text(uiLanguage, "listen")}")
                    }
                }
                TextButton(onClick = { onCopy(turn.translation) }, enabled = actionsEnabled) {
                    Text("📋  ${text(uiLanguage, "copy")}")
                }
            }
        }
    }
}

@Composable
private fun TabButton(label: String, selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    if (selected) Button(onClick, modifier.height(48.dp), shape = RoundedCornerShape(13.dp), enabled = enabled, colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark)) { Text(label, color = Gold, fontWeight = FontWeight.SemiBold) }
    else OutlinedButton(onClick, modifier.height(48.dp), shape = RoundedCornerShape(13.dp), enabled = enabled, colors = ButtonDefaults.outlinedButtonColors(contentColor = Muted)) { Text(label) }
}

@Composable
private fun ChoiceButton(label: String, selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    if (selected) Button(onClick, modifier.height(46.dp), shape = RoundedCornerShape(12.dp), enabled = enabled, colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark)) { Text(label, color = Gold) }
    else OutlinedButton(onClick, modifier.height(46.dp), shape = RoundedCornerShape(12.dp), enabled = enabled, colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryText)) { Text(label) }
}

@Composable
private fun ResultCard(title: String, value: String, placeholder: Boolean, onSpeak: () -> Unit, onCopy: () -> Unit, showSpeak: Boolean = true, actionsEnabled: Boolean = true) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Text(title.uppercase(), color = Muted, fontSize = 11.sp, letterSpacing = 1.sp, modifier = Modifier.padding(start = 14.dp, top = 13.dp, end = 14.dp))
            Text(value, color = if (placeholder) Muted else PrimaryText, fontSize = 17.sp, lineHeight = 26.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                if (showSpeak) TextButton(onClick = onSpeak, enabled = !placeholder && actionsEnabled) { Text("🔊  Écouter") }
                TextButton(onClick = onCopy, enabled = !placeholder && actionsEnabled) { Text("📋  Copier") }
            }
        }
    }
}

private fun hasMicPermission(context: Context) = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

@Suppress("DEPRECATION")
private fun createRecorder(context: Context): MediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()

private fun startRecording(context: Context, onReady: (MediaRecorder, File) -> Unit, onError: (String) -> Unit) {
    val file = File(context.cacheDir, "bambara-${System.currentTimeMillis()}.m4a")
    var mediaRecorder: MediaRecorder? = null
    try {
        val activeRecorder = createRecorder(context)
        mediaRecorder = activeRecorder
        activeRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(128000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        onReady(activeRecorder, file)
    } catch (_: Exception) {
        runCatching { mediaRecorder?.release() }
        file.delete()
        onError("Impossible de démarrer le microphone. Vérifiez son autorisation.")
    }
}

private fun stopRecording(recorder: MediaRecorder?, file: File?, onStopped: (File) -> Unit, onError: (String) -> Unit) {
    try {
        recorder?.stop()
        recorder?.release()
        if (file == null || !file.exists() || file.length() < 1000) {
            file?.delete()
            onError("Enregistrement trop court. Réessayez.")
        } else onStopped(file)
    } catch (_: Exception) {
        runCatching { recorder?.release() }
        file?.delete()
        onError("L'enregistrement a échoué. Réessayez.")
    }
}

private fun startSpeechRecognition(
    activity: ComponentActivity,
    language: String,
    onReady: (SpeechRecognizer) -> Unit,
    onResult: (String) -> Unit,
    onFailure: (String) -> Unit
) {
    if (!SpeechRecognizer.isRecognitionAvailable(activity)) {
        onFailure("La reconnaissance vocale du système n'est pas disponible sur cet appareil.")
        return
    }
    var createdRecognizer: SpeechRecognizer? = null
    runCatching {
        SpeechRecognizer.createSpeechRecognizer(activity).also { speech ->
            createdRecognizer = speech
            speech.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onError(errorCode: Int) {
                    speech.destroy()
                    onFailure("La reconnaissance vocale a échoué (code $errorCode). Réessayez.")
                }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    speech.destroy()
                    if (text.isNullOrBlank()) onFailure("Aucune parole reconnue.") else onResult(text)
                }
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == "fra_Latn") "fr-FR" else "en-US")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            onReady(speech)
            speech.startListening(intent)
        }
    }.onFailure {
        runCatching { createdRecognizer?.destroy() }
        onFailure("Impossible de démarrer la reconnaissance vocale. Vérifiez le service vocal du système.")
    }
}
