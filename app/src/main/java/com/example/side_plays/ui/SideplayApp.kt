package com.example.side_plays.ui

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SideplayApp(isDarkMode: Boolean, onToggleTheme: () -> Unit) {
    Scaffold { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadsImagesAutomatically = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                // Inject JavaScript to prevent YouTube / HTML5 from pausing when screen locks or app goes to background
                                view?.evaluateJavascript(
                                    """
                                    (function() {
                                        Object.defineProperty(document, 'hidden', { value: false, writable: true, configurable: true });
                                        Object.defineProperty(document, 'visibilityState', { value: 'visible', writable: true, configurable: true });
                                        window.addEventListener('visibilitychange', function(e) { e.stopImmediatePropagation(); }, true);
                                        document.addEventListener('visibilitychange', function(e) { e.stopImmediatePropagation(); }, true);
                                    })();
                                    """.trimIndent(),
                                    null
                                )
                            }
                        }
                        webChromeClient = WebChromeClient()
                        loadUrl("https://custome-you-tube.vercel.app/")
                    }
                },
                update = { view ->
                    view.loadUrl("https://custome-you-tube.vercel.app/")
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
