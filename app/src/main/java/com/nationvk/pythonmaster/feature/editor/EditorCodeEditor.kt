package com.nationvk.pythonmaster.feature.editor

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

private class EditorBridge(context: Context, private val onCodeChangeCallback: (String) -> Unit, private val onBreakpointToggle: (Int) -> Unit) {
    private val appContext = context.applicationContext
    private val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    @JavascriptInterface
    fun copyToClipboard(text: String) { clipboard.setPrimaryClip(ClipData.newPlainText("Python code", text)) }

    @JavascriptInterface
    fun readClipboard(): String = clipboard.primaryClip?.getItemAt(0)?.coerceToText(appContext)?.toString().orEmpty()

    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onCodeChanged(code: String) { mainHandler.post { onCodeChangeCallback.invoke(code) } }

    @JavascriptInterface
    fun onBreakpointToggle(line: Int) { mainHandler.post { onBreakpointToggle.invoke(line) } }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EditorCodeEditor(sourceCode: String, onCodeChange: (String) -> Unit, modifier: Modifier = Modifier, editorHeight: Dp? = 320.dp, debuggerLine: Int? = null, breakpoints: Set<Int> = emptySet(), onBreakpointToggle: (Int) -> Unit = {}) {
    val context = LocalContext.current
    val latestCodeChange = rememberUpdatedState(onCodeChange)
    val latestBreakpointToggle = rememberUpdatedState(onBreakpointToggle)
    val bridge = remember(context) {
        EditorBridge(context, { latestCodeChange.value(it) }, { latestBreakpointToggle.value(it) })
    }

    AndroidView(
        modifier = if (editorHeight == null) modifier.fillMaxSize() else modifier.fillMaxWidth().height(editorHeight),
        factory = { viewContext ->
            WebView(viewContext).apply {
                setBackgroundColor(android.graphics.Color.rgb(23, 25, 35))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                settings.allowFileAccessFromFileURLs = false
                settings.allowUniversalAccessFromFileURLs = false
                addJavascriptInterface(bridge, "EditorBridge")
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript("setEditorValue(${JSONObject.quote(sourceCode)})", null)
                        view.evaluateJavascript("window.PythonMasterEditor && window.PythonMasterEditor.setDebuggerState(${debuggerLine ?: "null"}, ${breakpoints.sorted().joinToString(prefix = "[", postfix = "]")})", null)
                    }
                }
                loadUrl("file:///android_asset/editor/index.html")
            }
        },
        update = { webView ->
            webView.evaluateJavascript("setEditorValue(${JSONObject.quote(sourceCode)})", null)
            webView.evaluateJavascript("window.PythonMasterEditor && window.PythonMasterEditor.setDebuggerState(${debuggerLine ?: "null"}, ${breakpoints.sorted().joinToString(prefix = "[", postfix = "]")})", null)
        }
    )
}
