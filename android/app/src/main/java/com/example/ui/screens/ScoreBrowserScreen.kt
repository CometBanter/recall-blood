package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.forms.ScorePageContext
import com.example.ui.components.RecallCircleBackButton
import com.example.ui.theme.ArabicRecallStrings
import com.example.ui.theme.LocalRecallColors
import com.example.ui.theme.LocalRecallStrings
import org.json.JSONObject
import org.json.JSONTokener

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ScoreBrowserScreen(
    contextData: ScorePageContext,
    onBack: () -> Unit,
    onReadAnswers: (html: String, plainText: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings

    val hasViewScoreUrl = !contextData.viewScoreUrl.isNullOrBlank()
    val hasConfirmationHtml = !contextData.confirmationHtml.isNullOrBlank()
    var showConfirmationMode by remember(contextData) {
        mutableStateOf(!hasViewScoreUrl && hasConfirmationHtml)
    }

    var currentUrl by remember(contextData) {
        mutableStateOf(
            if (showConfirmationMode) {
                contextData.formResponseUrl.orEmpty()
            } else {
                contextData.viewScoreUrl.orEmpty()
            },
        )
    }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isPageLoading by remember { mutableStateOf(true) }
    var isExtracting by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val onViewScorePage = currentUrl.contains("viewscore", ignoreCase = true)

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    fun loadTarget(view: WebView, confirmationFirst: Boolean) {
        syncCookiesToWebView(contextData)
        if (confirmationFirst && !contextData.confirmationHtml.isNullOrBlank()) {
            val baseUrl = contextData.formResponseUrl
                ?.takeIf { it.startsWith("https://") }
                ?: "https://docs.google.com/forms/"
            currentUrl = baseUrl
            view.loadDataWithBaseURL(
                baseUrl,
                contextData.confirmationHtml,
                "text/html",
                "UTF-8",
                null,
            )
        } else if (!contextData.viewScoreUrl.isNullOrBlank()) {
            currentUrl = contextData.viewScoreUrl
            view.loadUrl(contextData.viewScoreUrl)
        } else if (!contextData.formResponseUrl.isNullOrBlank()) {
            currentUrl = contextData.formResponseUrl
            view.loadUrl(contextData.formResponseUrl)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RecallCircleBackButton(onClick = onBack)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRtlApp) "تحقّق من النتيجة" else "Check your score",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (onViewScorePage) {
                            if (isRtlApp) "صفحة النتيجة جاهزة للقراءة" else "Score page loaded — ready to read"
                        } else {
                            if (isRtlApp) "اضغط «عرض النتيجة» في الصفحة" else "Tap View score on the page below"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (onViewScorePage) rc.onLimeContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = {
                        webViewRef?.let { view ->
                            if (view.url.isNullOrBlank() || view.url == "about:blank") {
                                loadTarget(view, showConfirmationMode)
                            } else {
                                view.reload()
                            }
                        }
                    },
                    modifier = Modifier.testTag("score_browser_reload_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = if (isRtlApp) "إعادة تحميل" else "Reload page",
                    )
                }
            }

            // Optional switch between Confirmation page & Score link when both exist
            if (hasViewScoreUrl && hasConfirmationHtml) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            showConfirmationMode = false
                            webViewRef?.let { loadTarget(it, confirmationFirst = false) }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (!showConfirmationMode) rc.violetSoft else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (!showConfirmationMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("score_tab_viewscore"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isRtlApp) "صفحة النتيجة" else "Score page",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (!showConfirmationMode) rc.onVioletSoft else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            showConfirmationMode = true
                            webViewRef?.let { loadTarget(it, confirmationFirst = true) }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (showConfirmationMode) rc.violetSoft else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (showConfirmationMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("score_tab_confirmation"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isRtlApp) "صفحة التأكيد" else "Confirmation page",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (showConfirmationMode) rc.onVioletSoft else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Status hint banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (onViewScorePage) rc.limeContainer else rc.violetSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (onViewScorePage) Icons.Filled.CheckCircle else Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = if (onViewScorePage) rc.onLimeContainer else rc.onVioletSoft,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (onViewScorePage) {
                            if (isRtlApp) "بعد تحميل الأسئلة والإجابات، اضغط الزر بالأسفل لقراءتها تلقائياً."
                            else "Once the answers appear below, tap the button to read them automatically."
                        } else {
                            if (isRtlApp) "اضغط زر «عرض النتيجة» في صفحة Google بالأسفل، ثم اضغط قراءة الإجابات."
                            else "Tap Google's \"View score\" button below, then tap Read answers."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (onViewScorePage) rc.onLimeContainer else rc.onVioletSoft,
                    )
                }
            }

            AnimatedVisibility(visible = isPageLoading && loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .height(3.dp),
                )
            }

            // Embedded WebView showing Google's confirmation / viewscore page
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                    isPageLoading = newProgress < 100
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val target = request?.url ?: return true
                                    return !isAllowedGoogleFormsUri(target)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    isPageLoading = false
                                    if (!url.isNullOrBlank() && url != "about:blank") {
                                        currentUrl = url
                                    }
                                }
                            }

                            webViewRef = this
                            loadTarget(this, showConfirmationMode)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("score_browser_webview"),
                )
            }

            // Bottom primary action: extract both outerHTML & rendered innerText
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = {
                            val view = webViewRef ?: return@Button
                            if (isExtracting) return@Button
                            isExtracting = true
                            view.evaluateJavascript(EXTRACT_PAGE_JS) { rawResult ->
                                isExtracting = false
                                val (html, text) = decodeExtractedJson(rawResult)
                                onReadAnswers(html, text)
                            }
                        },
                        enabled = !isExtracting,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("read_answers_from_page_button"),
                    ) {
                        if (isExtracting) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.4.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(if (isRtlApp) "جارٍ قراءة الإجابات…" else "Reading answers…")
                        } else {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRtlApp) "اقرأ الإجابات من هذه الصفحة" else "Read answers from this page",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun syncCookiesToWebView(contextData: ScorePageContext) {
    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    val urls = listOfNotNull(
        "https://docs.google.com",
        contextData.viewScoreUrl,
        contextData.formResponseUrl,
    ).distinct()
    contextData.cookies.forEach { cookie ->
        val header = buildString {
            append("${cookie.name}=${cookie.value}; path=${cookie.path}")
            if (cookie.domain.isNotBlank()) append("; domain=${cookie.domain}")
            if (cookie.secure) append("; Secure")
        }
        urls.forEach { targetUrl ->
            cookieManager.setCookie(targetUrl, header)
        }
    }
    cookieManager.flush()
}

private fun isAllowedGoogleFormsUri(uri: Uri): Boolean {
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    val host = uri.host?.lowercase() ?: return false
    return host == "docs.google.com" ||
        host == "forms.gle" ||
        host.endsWith(".google.com") ||
        host == "google.com"
}

private fun decodeExtractedJson(rawJsResult: String?): Pair<String, String> {
    if (rawJsResult.isNullOrBlank() || rawJsResult == "null") return "" to ""
    return try {
        val unquoted = JSONTokener(rawJsResult).nextValue() as? String ?: return "" to ""
        val obj = JSONObject(unquoted)
        obj.optString("html", "") to obj.optString("text", "")
    } catch (_: Exception) {
        "" to ""
    }
}

private const val EXTRACT_PAGE_JS =
    "(function(){try{return JSON.stringify({html:document.documentElement?document.documentElement.outerHTML:'',text:document.body?document.body.innerText:''});}catch(e){return JSON.stringify({html:'',text:''});}})();"
