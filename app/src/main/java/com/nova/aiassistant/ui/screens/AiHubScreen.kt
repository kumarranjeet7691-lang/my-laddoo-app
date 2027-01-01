package com.nova.aiassistant.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nova.aiassistant.ui.theme.NovaBg
import com.nova.aiassistant.ui.theme.NovaBorder
import com.nova.aiassistant.ui.theme.NovaCyan
import com.nova.aiassistant.ui.theme.NovaSurface
import com.nova.aiassistant.ui.theme.NovaSurfaceHigh
import com.nova.aiassistant.ui.theme.NovaTextPrimary
import com.nova.aiassistant.ui.theme.NovaTextSecondary

data class AiHubPortal(
    val id: String,
    val label: String,
    val url: String
)

val defaultAiHubPortals = listOf(
    AiHubPortal("google_login", "Google Login", "https://accounts.google.com"),
    AiHubPortal("chatgpt", "ChatGPT", "https://chatgpt.com"),
    AiHubPortal("gemini", "Gemini", "https://gemini.google.com"),
    AiHubPortal("claude", "Claude", "https://claude.ai"),
    AiHubPortal("perplexity", "Perplexity", "https://www.perplexity.ai"),
    AiHubPortal("deepseek", "DeepSeek", "https://chat.deepseek.com"),
    AiHubPortal("ssc", "SSC", "https://ssc.gov.in"),
    AiHubPortal("upsc", "UPSC", "https://upsc.gov.in"),
    AiHubPortal("sarkari", "Sarkari Result", "https://www.sarkariresult.com")
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AiHubScreen(
    requestedUrl: String?,
    onRequestedUrlConsumed: () -> Unit
) {
    var selectedPortal by remember { mutableStateOf(defaultAiHubPortals[1]) }
    var showLoginTip by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    LaunchedEffect(requestedUrl) {
        if (!requestedUrl.isNullOrBlank()) {
            val match = defaultAiHubPortals.firstOrNull { requestedUrl.startsWith(it.url) }
            if (match != null) selectedPortal = match
            webViewRef?.loadUrl(requestedUrl)
            onRequestedUrlConsumed()
        }
    }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
    ) {
        // Top Header + Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NovaSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    text = "AI & Exam Hub",
                    color = NovaTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "In-app login • ${selectedPortal.label}",
                    color = NovaTextSecondary,
                    fontSize = 11.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { webViewRef?.goBack() },
                    enabled = canGoBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (canGoBack) NovaCyan else NovaTextSecondary.copy(alpha = 0.4f)
                    )
                }
                IconButton(
                    onClick = { webViewRef?.goForward() },
                    enabled = canGoForward,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                        tint = if (canGoForward) NovaCyan else NovaTextSecondary.copy(alpha = 0.4f)
                    )
                }
                IconButton(
                    onClick = { webViewRef?.reload() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Reload",
                        tint = NovaCyan
                    )
                }
            }
        }

        // Portal Switcher Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NovaSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            defaultAiHubPortals.forEach { portal ->
                val active = portal.id == selectedPortal.id
                Text(
                    text = portal.label,
                    color = if (active) Color(0xFF041118) else NovaTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (active) NovaCyan else NovaSurfaceHigh)
                        .border(1.dp, if (active) NovaCyan else NovaBorder, RoundedCornerShape(18.dp))
                        .clickable {
                            selectedPortal = portal
                            webViewRef?.loadUrl(portal.url)
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        if (showLoginTip) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NovaSurfaceHigh)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tip: Sign in to 'Google Login' first, then tap 'Continue with Google' on each AI site. (If Google blocks WebView sign-in, use a free API key in Settings → Chat.)",
                    color = NovaTextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Hide tip",
                    tint = NovaTextSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { showLoginTip = false }
                )
            }
        }

        if (isLoading && progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = NovaCyan,
                trackColor = NovaSurface
            )
        }

        // Embedded In-App WebView (keeps all navigation inside My Laddoo!)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, false)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = false
                            allowFileAccess = false
                            allowContentAccess = false
                            allowFileAccessFromFileURLs = false
                            allowUniversalAccessFromFileURLs = false
                            safeBrowsingEnabled = true
                            loadsImagesAutomatically = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            userAgentString = settings.userAgentString
                                .replace("; wv", "")
                                .replace("Version/4.0 ", "")
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val u = request?.url?.toString().orEmpty()
                                return if (u.startsWith("https://", ignoreCase = true)) {
                                    false // Keep HTTPS pages inside the portal.
                                } else {
                                    true // Block insecure HTTP and non-web schemes.
                                }
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                                CookieManager.getInstance().flush()
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                                isLoading = newProgress in 1..99
                            }
                        }

                        val startUrl = requestedUrl?.takeIf { it.isNotBlank() } ?: selectedPortal.url
                        loadUrl(startUrl)
                        webViewRef = this
                    }
                },
                update = { view ->
                    webViewRef = view
                }
            )
        }
    }
}
