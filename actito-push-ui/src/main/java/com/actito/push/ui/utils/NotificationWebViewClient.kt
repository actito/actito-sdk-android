package com.actito.push.ui.utils

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.actito.Actito
import com.actito.models.ActitoNotification
import com.actito.push.ui.ActitoPushUI
import com.actito.push.ui.closeWindowQueryParameter
import com.actito.push.ui.internal.logger
import com.actito.push.ui.notifications.fragments.base.NotificationFragment
import com.actito.push.ui.openActionQueryParameter
import com.actito.push.ui.openActionsQueryParameter
import com.actito.push.ui.urlSchemes
import com.actito.utilities.threading.onMainThread

internal open class NotificationWebViewClient(
    private val notification: ActitoNotification,
    private val callback: NotificationFragment.Callback,
    isRestored: Boolean = false,
) : WebViewClient() {
    // A re-created fragment already reported the outcome of the initial load.
    private var hasInitialLoadCompleted = isRestored

    @RequiresApi(Build.VERSION_CODES.N)
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
        handleOpenActions(request.url) || handleOpenAction(request.url) || handleUri(view, request.url)

    @Suppress("OVERRIDE_DEPRECATION")
    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
        val uri = url.toUri()
        return handleOpenActions(uri) || handleOpenAction(uri) || handleUri(view, uri)
    }

    override fun onPageFinished(view: WebView, url: String) {
        super.onPageFinished(view, url)

        view.evaluateJavascript("(function() { return (document.body.innerHTML); })();") { html ->
            val openActionQueryParameter = checkNotNull(Actito.options).openActionQueryParameter
            val openActionsQueryParameter = checkNotNull(Actito.options).openActionsQueryParameter

            if (html != null && (html.contains(openActionQueryParameter) || html.contains(openActionsQueryParameter))) {
                callback.onNotificationFragmentCanHideActionsMenu()
            }
        }

        if (hasInitialLoadCompleted) {
            return
        }

        hasInitialLoadCompleted = true

        if (view.isHostFinishing) return

        onMainThread {
            ActitoPushUI.lifecycleListeners.forEach {
                it.get()?.onNotificationPresented(notification)
            }
        }
    }

    override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
        super.onReceivedError(view, request, error)

        if (hasInitialLoadCompleted || request?.isForMainFrame == false) {
            return
        }

        hasInitialLoadCompleted = true

        if (view?.isHostFinishing == true) return

        onMainThread {
            ActitoPushUI.lifecycleListeners.forEach {
                it.get()?.onNotificationFailedToPresent(notification)
            }
        }
    }

    private val WebView.isHostFinishing: Boolean
        get() = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .firstOrNull()
            ?.isFinishing == true

    private fun shouldCloseWindow(uri: Uri?): Boolean {
        if (uri != null && uri.isHierarchical) {
            val closeWindowParameter = uri.getQueryParameter(checkNotNull(Actito.options).closeWindowQueryParameter)
            return closeWindowParameter != null && (closeWindowParameter == "1" || closeWindowParameter == "true")
        }

        return false
    }

    private fun handleOpenActions(uri: Uri?): Boolean {
        if (uri != null && uri.isHierarchical) {
            val openActionsWindowParameter = uri.getQueryParameter(
                checkNotNull(Actito.options).openActionsQueryParameter,
            )

            if (
                openActionsWindowParameter != null &&
                (openActionsWindowParameter == "1" || openActionsWindowParameter == "true")
            ) {
                callback.onNotificationFragmentShowActions()
                return true
            }
        }

        return false
    }

    private fun handleOpenAction(uri: Uri?): Boolean {
        if (uri != null && uri.isHierarchical) {
            val openActionWindowParameter = uri.getQueryParameter(
                checkNotNull(Actito.options).openActionQueryParameter,
            )

            if (openActionWindowParameter != null) {
                val action = notification.actions.firstOrNull { it.label == openActionWindowParameter }
                if (action != null) {
                    callback.onNotificationFragmentHandleAction(action)
                    return true
                }
            }
        }

        return false
    }

    private fun handleUri(@Suppress("UNUSED_PARAMETER") view: WebView, uri: Uri?): Boolean {
        if (uri == null || uri.scheme == null) {
            // Relative URL
            if (shouldCloseWindow(uri)) {
                callback.onNotificationFragmentFinished()
            }

            return false
        }

        val options = checkNotNull(Actito.options)
        if (options.urlSchemes.contains(uri.scheme)) {
            onMainThread {
                ActitoPushUI.lifecycleListeners.forEach {
                    it.get()?.onNotificationUrlClicked(notification, uri)
                }
            }

            if (shouldCloseWindow(uri)) {
                callback.onNotificationFragmentFinished()
            }

            return true
        } else if (uri.scheme == "http" || uri.scheme == "https") {
            // Normal HTTP links will be handled by the webView itself, unless they match any of the app's intent filters
            val httpIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(Actito.requireContext().packageName)
            }

            if (httpIntent.resolveActivity(Actito.requireContext().packageManager) != null) {
                // current application context can handle the intent itself
                callback.onNotificationFragmentStartActivity(httpIntent)

                if (shouldCloseWindow(uri)) {
                    callback.onNotificationFragmentFinished()
                }

                return true
            }

            if (shouldCloseWindow(uri)) {
                callback.onNotificationFragmentFinished()
                return true
            }

            // let other http links be handled by the webView itself
            return false
        } else {
            val uriIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(Actito.requireContext().packageName)
            }

            if (uriIntent.resolveActivity(Actito.requireContext().packageManager) != null) {
                // current application context can handle the intent itself
                callback.onNotificationFragmentStartActivity(uriIntent)
            } else {
                try {
                    // see if there is an application that can handle this intent
                    uriIntent.setPackage(null)

                    callback.onNotificationFragmentStartActivity(uriIntent)
                } catch (e: ActivityNotFoundException) {
                    logger.warning("Could not find an activity capable of opening the URL.", e)
                }
            }

            if (shouldCloseWindow(uri)) {
                callback.onNotificationFragmentFinished()
            }

            return true
        }
    }
}
