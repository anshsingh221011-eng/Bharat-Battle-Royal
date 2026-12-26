package com.example.game.engine

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.BuildConfig
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.ControlSettings
import com.example.game.CustomizationData
import com.example.game.DistrictId
import com.example.game.EmoteType
import com.example.game.GameModeType
import com.example.game.GameplayHudSnapshot
import com.example.game.GraphicsSettings
import com.example.game.MovementState
import com.example.game.TrainingResults
import com.example.game.WorldPreferences
import com.example.ui.theme.MistText
import com.example.ui.theme.VoidObsidian
import org.json.JSONObject

/**
 * Controller handle to push live state, input, camera orbit, and actions into the
 * bundled offline Three.js WebGL 3D scene running inside Android WebView.
 */
class BharatThreeController {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    internal var isReady: Boolean = false
        private set
    private var pendingViewCall: String? = null
    private var pendingStateJson: String? = null
    private var pendingPaused: Boolean? = null

    internal fun attach(view: WebView) {
        webView = view
        isReady = false
    }

    internal fun detach() {
        webView = null
        isReady = false
    }

    internal fun markReady() {
        isReady = true
        pendingViewCall?.let { eval(it) }
        pendingStateJson?.let { eval("window.BharatGame && window.BharatGame.applyState($it);") }
        pendingPaused?.let { eval("window.BharatGame && window.BharatGame.setPaused($it);") }
    }

    fun setView(mode: String, gameMode: GameModeType, district: DistrictId) {
        val js = "window.BharatGame && window.BharatGame.setView(${quote(mode)}, ${quote(gameMode.name)}, ${quote(district.name)});"
        pendingViewCall = js
        if (isReady) eval(js)
    }

    fun applyState(
        customization: CustomizationData,
        graphics: GraphicsSettings,
        world: WorldPreferences,
        controls: ControlSettings,
    ) {
        val json = JSONObject().apply {
            put("outfit", customization.outfit.name)
            put("accentColor", customization.accentColor.name)
            put("headgear", customization.headgear.name)
            put("favoriteEmote", customization.favoriteEmote.name)
            put("preset", graphics.preset.name)
            put("resScale", graphics.resolutionScale.toDouble())
            put("fpsLimit", graphics.fpsLimit)
            put("weatherMode", world.weatherMode.name)
            put("timeOfDay", world.timeOfDayHours.toDouble())
            put("sensitivity", controls.cameraSensitivity.toDouble())
            put("invertY", controls.invertY)
            put("showFps", world.showFpsCounter)
            put("showTips", world.showTutorialTips)
            put("crowdDensity", world.crowdDensity)
        }.toString()
        pendingStateJson = json
        if (isReady) eval("window.BharatGame && window.BharatGame.applyState($json);")
    }

    fun setPaused(paused: Boolean) {
        pendingPaused = paused
        if (isReady) eval("window.BharatGame && window.BharatGame.setPaused($paused);")
    }

    fun setInput(moveX: Float, moveY: Float, sprint: Boolean, crouch: Boolean) {
        if (!isReady) return
        eval("window.BharatGame && window.BharatGame.setInput($moveX, $moveY, $sprint, $crouch);")
    }

    fun orbit(dx: Float, dy: Float) {
        if (!isReady) return
        eval("window.BharatGame && window.BharatGame.orbit($dx, $dy);")
    }

    fun jump() {
        if (isReady) eval("window.BharatGame && window.BharatGame.jump();")
    }

    fun vault() {
        if (isReady) eval("window.BharatGame && window.BharatGame.vault();")
    }

    fun playEmote(emote: EmoteType) {
        if (isReady) eval("window.BharatGame && window.BharatGame.playEmote(${quote(emote.name)});")
    }

    fun zoomPreview(delta: Float) {
        if (isReady) eval("window.BharatGame && window.BharatGame.zoomPreview($delta);")
    }

    fun greet() {
        if (isReady) eval("window.BharatGame && window.BharatGame.greet();")
    }

    fun restartCourse() {
        if (isReady) eval("window.BharatGame && window.BharatGame.restartCourse();")
    }

    fun teleport(district: DistrictId) {
        if (isReady) eval("window.BharatGame && window.BharatGame.teleport(${quote(district.name)});")
    }

    fun toggleDiagnostics() {
        if (isReady) eval("window.BharatGame && window.BharatGame.toggleDiagnostics();")
    }

    private fun eval(script: String) {
        val wv = webView ?: return
        mainHandler.post {
            runCatching { wv.evaluateJavascript(script, null) }
        }
    }

    private fun quote(raw: String): String = JSONObject.quote(raw)
}

private class BharatJsBridge(
    private val mainHandler: Handler,
    private val onReady: () -> Unit,
    private val onTelemetry: (GameplayHudSnapshot, Float, Float) -> Unit,
    private val onCheckpoint: (Int) -> Unit,
    private val onCourseComplete: (TrainingResults, Float, Float) -> Unit,
    private val onDistrictEnter: (DistrictId) -> Unit,
    private val onAction: (MovementState) -> Unit,
    private val onFootstep: (String) -> Unit,
    private val onNpcGreet: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    @JavascriptInterface
    fun onReady(status: String) {
        mainHandler.post { onReady() }
    }

    @JavascriptInterface
    fun onError(message: String) {
        Log.e("BharatWeb3D", "JS Error: $message")
        mainHandler.post { onError(message) }
    }

    @JavascriptInterface
    fun onCheckpoint(index: String) {
        val idx = index.toIntOrNull() ?: 0
        mainHandler.post { onCheckpoint(idx) }
    }

    @JavascriptInterface
    fun onDistrictEnter(districtName: String) {
        val d = DistrictId.entries.firstOrNull { it.name == districtName } ?: return
        mainHandler.post { onDistrictEnter(d) }
    }

    @JavascriptInterface
    fun onAction(actionName: String) {
        val st = MovementState.entries.firstOrNull { it.name == actionName } ?: return
        mainHandler.post { onAction(st) }
    }

    @JavascriptInterface
    fun onFootstep(surface: String) {
        mainHandler.post { onFootstep(surface) }
    }

    @JavascriptInterface
    fun onNpcGreet(message: String) {
        mainHandler.post { onNpcGreet(message) }
    }

    @JavascriptInterface
    fun onCourseComplete(json: String) {
        runCatching {
            val o = JSONObject(json)
            val res = TrainingResults(
                completionTimeSec = o.optDouble("completionTimeSec", 0.0).toFloat(),
                checkpointsCleared = o.optInt("checkpointsCleared", 6),
                totalCheckpoints = o.optInt("totalCheckpoints", 6),
                isNewPersonalBest = false,
                previousBestSec = null,
                averageSpeed = o.optDouble("averageSpeed", 0.0).toFloat(),
            )
            val totalDist = o.optDouble("totalDistance", 0.0).toFloat()
            val peak = o.optDouble("peakSpeed", 0.0).toFloat()
            mainHandler.post { onCourseComplete(res, totalDist, peak) }
        }.onFailure {
            Log.w("BharatWeb3D", "Failed parsing course results", it)
        }
    }

    @JavascriptInterface
    fun onTelemetry(json: String) {
        runCatching {
            val o = JSONObject(json)
            val district = DistrictId.entries.firstOrNull { it.name == o.optString("district") } ?: DistrictId.BANARAS
            val moveState = MovementState.entries.firstOrNull { it.name == o.optString("movementState") } ?: MovementState.IDLE
            val emoteStr = o.optString("activeEmote", "")
            val activeEmote = if (emoteStr.isNotEmpty() && emoteStr != "null") {
                EmoteType.entries.firstOrNull { it.name == emoteStr }
            } else null
            val ctxAction = o.optString("contextualAction", "").takeIf { it.isNotEmpty() && it != "null" }

            val snap = GameplayHudSnapshot(
                x = o.optDouble("x", 0.0).toFloat(),
                y = o.optDouble("y", 0.0).toFloat(),
                z = o.optDouble("z", 0.0).toFloat(),
                yawDeg = o.optDouble("yawDeg", 0.0).toFloat(),
                speed = o.optDouble("speed", 0.0).toFloat(),
                stamina = o.optDouble("stamina", 1.0).toFloat().coerceIn(0f, 1f),
                movementState = moveState,
                activeEmote = activeEmote,
                currentDistrict = district,
                activeCheckpointIndex = o.optInt("cpIndex", 0),
                totalCheckpoints = o.optInt("totalCp", 6),
                courseTimerSec = o.optDouble("courseTimerSec", 0.0).toFloat(),
                courseStarted = o.optBoolean("courseStarted", false),
                courseCompleted = o.optBoolean("courseCompleted", false),
                contextualAction = ctxAction,
                tutorialPrompt = o.optString("tutorialPrompt", ""),
                fps = o.optInt("fps", 0),
                inWater = o.optBoolean("inWater", false),
                grounded = o.optBoolean("grounded", true),
                nearbyNpcRole = o.optString("nearbyNpcRole", "").takeIf { it.isNotEmpty() && it != "null" },
            )
            val dist = o.optDouble("totalDistance", 0.0).toFloat()
            val peak = o.optDouble("peakSpeed", 0.0).toFloat()
            mainHandler.post { onTelemetry(snap, dist, peak) }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BharatThreeWebView(
    controller: BharatThreeController,
    mode: String,
    gameMode: GameModeType = GameModeType.EXPLORATION,
    startDistrict: DistrictId = DistrictId.BANARAS,
    modifier: Modifier = Modifier,
    onReady: () -> Unit = {},
    onTelemetry: (GameplayHudSnapshot, Float, Float) -> Unit = { _, _, _ -> },
    onCheckpoint: (Int) -> Unit = {},
    onCourseComplete: (TrainingResults, Float, Float) -> Unit = { _, _, _ -> },
    onDistrictEnter: (DistrictId) -> Unit = {},
    onAction: (MovementState) -> Unit = {},
    onFootstep: (String) -> Unit = {},
    onNpcGreet: (String) -> Unit = {},
    onError: (String) -> Unit = {},
) {
    val isInspection = LocalInspectionMode.current
    var fallbackError by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableStateOf(0) }

    val curOnReady by rememberUpdatedState(onReady)
    val curOnTelemetry by rememberUpdatedState(onTelemetry)
    val curOnCheckpoint by rememberUpdatedState(onCheckpoint)
    val curOnCourseComplete by rememberUpdatedState(onCourseComplete)
    val curOnDistrictEnter by rememberUpdatedState(onDistrictEnter)
    val curOnAction by rememberUpdatedState(onAction)
    val curOnFootstep by rememberUpdatedState(onFootstep)
    val curOnNpcGreet by rememberUpdatedState(onNpcGreet)
    val curOnError by rememberUpdatedState(onError)

    if (isInspection || fallbackError != null) {
        Box(
            modifier = modifier.fillMaxSize().background(VoidObsidian).padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = fallbackError ?: "Three.js WebGL 3D Preview",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistText,
                )
                if (!isInspection && fallbackError != null) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = {
                        fallbackError = null
                        reloadNonce++
                    }) {
                        Text("Reload 3D View")
                    }
                }
            }
        }
        return
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    DisposableEffect(controller, reloadNonce) {
        onDispose {
            controller.detach()
            webViewRef?.let { wv ->
                runCatching {
                    // Explicitly release Three.js geometries, textures, and WebGL context first
                    wv.evaluateJavascript("window.BharatGame && window.BharatGame.dispose && window.BharatGame.dispose();", null)
                    wv.removeJavascriptInterface("BharatBridge")
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.clearHistory()
                    wv.onPause()
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    val url = remember(mode, gameMode, startDistrict, reloadNonce) {
        "file:///android_asset/web3d/index.html?mode=$mode&gameMode=${gameMode.name}&district=${startDistrict.name}"
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            runCatching {
                if (BuildConfig.DEBUG) {
                    WebView.setWebContentsDebuggingEnabled(true)
                }
                WebView(context).apply {
                    // Use natural hardware-accelerated Activity surface; avoid forcing an extra
                    // offscreen LAYER_TYPE_HARDWARE texture layer which can render WebGL black.
                    setBackgroundColor(AndroidColor.parseColor("#142238"))
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = true
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = true
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = false
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        mediaPlaybackRequiresUserGesture = false
                        useWideViewPort = false
                        loadWithOverviewMode = false
                        setSupportZoom(false)
                    }
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = View.OVER_SCROLL_NEVER

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                            Log.d("BharatWeb3D", "[${msg.messageLevel()}] ${msg.message()} (${msg.sourceId()}:${msg.lineNumber()})")
                            return true
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            super.onPageFinished(view, loadedUrl)
                            if (loadedUrl != "about:blank" && !controller.isReady) {
                                controller.setView(mode, gameMode, startDistrict)
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            super.onReceivedError(view, request, error)
                            val msg = "Asset load error: ${error?.description ?: "unknown"} (${request?.url})"
                            Log.e("BharatWeb3D", msg)
                            if (request?.isForMainFrame == true) {
                                mainHandler.post {
                                    fallbackError = msg
                                    curOnError(msg)
                                }
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?,
                        ): Boolean {
                            val msg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && detail?.didCrash() == true) {
                                "3D WebView renderer stopped unexpectedly."
                            } else {
                                "3D WebView renderer ran low on memory."
                            }
                            Log.e("BharatWeb3D", msg)
                            mainHandler.post {
                                controller.detach()
                                runCatching { view?.destroy() }
                                webViewRef = null
                                fallbackError = msg
                                curOnError(msg)
                            }
                            return true
                        }
                    }

                    val bridge = BharatJsBridge(
                        mainHandler = mainHandler,
                        onReady = {
                            controller.markReady()
                            curOnReady()
                        },
                        onTelemetry = { snap, dist, peak -> curOnTelemetry(snap, dist, peak) },
                        onCheckpoint = { idx -> curOnCheckpoint(idx) },
                        onCourseComplete = { res, dist, peak -> curOnCourseComplete(res, dist, peak) },
                        onDistrictEnter = { d -> curOnDistrictEnter(d) },
                        onAction = { a -> curOnAction(a) },
                        onFootstep = { s -> curOnFootstep(s) },
                        onNpcGreet = { msg -> curOnNpcGreet(msg) },
                        onError = { err -> curOnError(err) },
                    )
                    addJavascriptInterface(bridge, "BharatBridge")
                    controller.attach(this)
                    webViewRef = this
                    loadUrl(url)
                }
            }.getOrElse { ex ->
                Log.w("BharatWeb3D", "WebView unavailable (likely JVM test env): ${ex.message}")
                fallbackError = "3D WebView unavailable in this environment"
                View(context)
            }
        },
    )
}
