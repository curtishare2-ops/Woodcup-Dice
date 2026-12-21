package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray

private class TimberJsBridge(
    private val context: Context,
    private val onDieTapped: (Int) -> Unit,
    private val onCupTapped: () -> Unit,
    private val onRollComplete: () -> Unit,
    private val onReady: () -> Unit,
    private val onError: (String) -> Unit,
) {
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @JavascriptInterface
    fun onDieTapped(index: Int) {
        onDieTapped.invoke(index)
    }

    @JavascriptInterface
    fun onCupTapped() {
        onCupTapped.invoke()
    }

    @JavascriptInterface
    fun onRollAnimationComplete() {
        onRollComplete.invoke()
    }

    @JavascriptInterface
    fun onReady() {
        onReady.invoke()
    }

    @JavascriptInterface
    fun onError(message: String) {
        Log.e("WoodcupDiceWebGL", "Scene notice: $message")
        onError.invoke(message)
    }

    @JavascriptInterface
    fun onHaptic(type: String) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            val ms = when (type) {
                "shake" -> 26L
                "celebrate" -> 60L
                "land" -> 10L
                else -> 16L
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = when (type) {
                    "celebrate" -> 220
                    "shake" -> 160
                    "land" -> 70
                    else -> 110
                }
                v.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DiceTableWebView(
    diceValues: List<Int>,
    heldMask: List<Boolean>,
    isMuted: Boolean,
    isInteractive: Boolean,
    highlightCup: Boolean,
    rollCommandId: Long,
    rollIsOpponent: Boolean,
    syncCommandId: Long,
    syncInstant: Boolean,
    celebrateCommandId: Long,
    resetCommandId: Long,
    onDieTapped: (Int) -> Unit,
    onCupTapped: () -> Unit,
    onRollComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isSceneReady by remember { mutableStateOf(false) }

    val latestDieTap by rememberUpdatedState(onDieTapped)
    val latestCupTap by rememberUpdatedState(onCupTapped)
    val latestRollComplete by rememberUpdatedState(onRollComplete)

    LaunchedEffect(isSceneReady, isMuted) {
        if (isSceneReady) {
            webViewRef?.evaluateJavascript("window.TimberScene?.setMuted($isMuted);", null)
        }
    }

    LaunchedEffect(isSceneReady, isInteractive) {
        if (isSceneReady) {
            webViewRef?.evaluateJavascript("window.TimberScene?.setInteractive($isInteractive);", null)
        }
    }

    LaunchedEffect(isSceneReady, highlightCup) {
        if (isSceneReady) {
            webViewRef?.evaluateJavascript("window.TimberScene?.setCupHighlight($highlightCup);", null)
        }
    }

    LaunchedEffect(isSceneReady, rollCommandId) {
        if (isSceneReady && rollCommandId > 0L) {
            val vJson = JSONArray(diceValues).toString()
            val hJson = JSONArray(heldMask).toString()
            webViewRef?.evaluateJavascript(
                "window.TimberScene?.roll($vJson, $hJson, $rollIsOpponent);",
                null,
            )
        }
    }

    LaunchedEffect(isSceneReady, syncCommandId) {
        if (isSceneReady && syncCommandId > 0L) {
            val vJson = JSONArray(diceValues).toString()
            val hJson = JSONArray(heldMask).toString()
            webViewRef?.evaluateJavascript(
                "window.TimberScene?.syncDice($vJson, $hJson, $syncInstant);",
                null,
            )
        }
    }

    LaunchedEffect(isSceneReady, celebrateCommandId) {
        if (isSceneReady && celebrateCommandId > 0L) {
            webViewRef?.evaluateJavascript("window.TimberScene?.celebrate();", null)
        }
    }

    LaunchedEffect(isSceneReady, resetCommandId) {
        if (isSceneReady && resetCommandId > 0L) {
            webViewRef?.evaluateJavascript("window.TimberScene?.resetTray();", null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                try {
                    wv.evaluateJavascript("window.TimberScene?.stopAndReset();", null)
                } catch (_: Exception) {
                }
                wv.removeJavascriptInterface("TimberBridge")
                wv.stopLoading()
                wv.onPause()
                wv.destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(0xFF2A1A10.toInt())
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = true
                    allowContentAccess = true
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    mediaPlaybackRequiresUserGesture = false
                    useWideViewPort = false
                    loadWithOverviewMode = false
                    textZoom = 100
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                        Log.d(
                            "WoodcupDiceWebView",
                            "${consoleMessage.messageLevel()}: ${consoleMessage.message()} (${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})",
                        )
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        Log.e("WoodcupDiceWebView", "WebView error: ${error?.description}")
                    }
                }
                addJavascriptInterface(
                    TimberJsBridge(
                        context = ctx.applicationContext,
                        onDieTapped = { idx -> post { latestDieTap(idx) } },
                        onCupTapped = { post { latestCupTap() } },
                        onRollComplete = { post { latestRollComplete() } },
                        onReady = { post { isSceneReady = true } },
                        onError = { msg -> Log.e("WoodcupDiceWebView", msg) },
                    ),
                    "TimberBridge",
                )
                loadUrl("file:///android_asset/dice_table.html")
                webViewRef = this
            }
        },
        update = { wv ->
            if (webViewRef == null) webViewRef = wv
        },
    )
}
