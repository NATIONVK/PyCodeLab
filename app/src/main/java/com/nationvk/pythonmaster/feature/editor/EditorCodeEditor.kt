package com.nationvk.pythonmaster.feature.editor

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

private class EditorBridge(private val onCodeChanged: (String) -> Unit) {
    @JavascriptInterface
    fun onCodeChanged(code: String) {
        onCodeChanged.invoke(code)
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
    val latestOnCodeChange = rememberUpdatedState(onCodeChange)
    val bridge = remember { EditorBridge { code -> latestOnCodeChange.value(code) } }
    AndroidView(
        modifier = modifier.fillMaxWidth().height(editorHeight),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.rgb(16, 16, 24))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = false
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                settings.allowFileAccessFromFileURLs = false
                settings.allowUniversalAccessFromFileURLs = false
                addJavascriptInterface(bridge, "EditorBridge")
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: android.webkit.WebResourceRequest
                    ): Boolean {
                        val url = request.url
                        return url.scheme != "file" || url.path?.startsWith("/android_asset/") != true
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        if (url == "file:///android_asset/editor/index.html") {
                            view.evaluateJavascript("setEditorValue(${JSONObject.quote(sourceCode)})", null)
                        }
                    }
                }
                loadUrl("file:///android_asset/editor/index.html")
            }
        },
        update = { webView ->
            webView.evaluateJavascript("setEditorValue(${JSONObject.quote(sourceCode)})", null)
        }
    )
}
