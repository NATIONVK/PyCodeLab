package com.nationvk.pythonmaster.feature.editor

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

private class EditorBridge(
    context: Context,
    private val onCodeChangeCallback: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    @JavascriptInterface
    fun copyToClipboard(text: String) {
        clipboard.setPrimaryClip(ClipData.newPlainText("Python code", text))
    }

    @JavascriptInterface
    fun readClipboard(): String =
        clipboard.primaryClip?.getItemAt(0)?.coerceToText(appContext)?.toString().orEmpty()

    @JavascriptInterface
    fun onCodeChanged(code: String) {
        onCodeChangeCallback.invoke(code)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EditorCodeEditor(
    sourceCode: String,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    editorHeight: Dp = 320.dp
) {
    val context = LocalContext.current
    val bridge = remember(context, onCodeChange) {
        EditorBridge(context, onCodeChange)
    }

    AndroidView(
        modifier = modifier.fillMaxWidth().height(editorHeight),
        factory = { viewContext ->
            WebView(viewContext).apply {
                setBackgroundColor(android.graphics.Color.rgb(16, 16, 24))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                settings.allowFileAccessFromFileURLs = false
                settings.allowUniversalAccessFromFileURLs = false
                addJavascriptInterface(bridge, "EditorBridge")
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript(
                            "setEditorValue(${JSONObject.quote(sourceCode)})",
                            null
                        )
                    }
                }
                loadUrl("file:///android_asset/editor/index.html")
            }
        },
        update = { webView ->
            webView.evaluateJavascript(
                "setEditorValue(${JSONObject.quote(sourceCode)})",
                null
            )
        }
    )
}
