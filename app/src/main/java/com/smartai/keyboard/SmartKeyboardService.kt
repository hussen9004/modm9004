package com.smartai.keyboard

import android.content.ClipDescription
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File
import java.io.FileOutputStream

class SmartKeyboardService : InputMethodService() {

    private var webView: WebView? = null

    override fun onCreateInputView(): View {
        val container = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dpToPx(320)
            )
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mediaPlaybackRequiresUserGesture = false
            }
            webViewClient = WebViewClient()
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    val intent = android.content.Intent(this@SmartKeyboardService, ImagePickerActivity::class.java).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    ImagePickerActivity.fileCallback = filePathCallback
                    startActivity(intent)
                    return true
                }
            }
            addJavascriptInterface(KeyboardBridge(), "AndroidIME")
            loadUrl("file:///android_asset/keyboard.html")
        }

        container.addView(webView)
        return container
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        webView?.evaluateJavascript("if(typeof updatePredictions === 'function') updatePredictions();", null)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    inner class KeyboardBridge {

        @JavascriptInterface
        fun commitText(text: String) {
            currentInputConnection?.commitText(text, 1)
        }

        @JavascriptInterface
        fun deleteSurroundingText(length: Int) {
            val ic = currentInputConnection ?: return
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingText(length, 0)
            }
        }

        @JavascriptInterface
        fun performEnter() {
            val ic = currentInputConnection ?: return
            val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(action)
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }

        @JavascriptInterface
        fun getSurroundingText(): String {
            val ic = currentInputConnection ?: return ""
            return ic.getTextBeforeCursor(500, 0)?.toString() ?: ""
        }

        @JavascriptInterface
        fun replaceCurrentInput(newText: String) {
            val ic = currentInputConnection ?: return
            val before = ic.getTextBeforeCursor(500, 0)?.length ?: 0
            val after = ic.getTextAfterCursor(500, 0)?.length ?: 0
            ic.deleteSurroundingText(before, after)
            ic.commitText(newText, 1)
        }

        @JavascriptInterface
        fun sendSticker(base64DataUrl: String) {
            val ic = currentInputConnection ?: return
            val editorInfo = currentInputEditorInfo ?: return

            try {
                val base64Clean = base64DataUrl.substringAfter("base64,")
                val bytes = Base64.decode(base64Clean, Base64.DEFAULT)

                val stickersDir = File(cacheDir, "stickers").apply { mkdirs() }
                val stickerFile = File(stickersDir, "sticker_${System.currentTimeMillis()}.png")
                FileOutputStream(stickerFile).use { it.write(bytes) }

                val contentUri: Uri = FileProvider.getUriForFile(
                    this@SmartKeyboardService,
                    "${packageName}.fileprovider",
                    stickerFile
                )

                val mimeTypes = EditorInfoCompat.getContentMimeTypes(editorInfo)
                val supportsPng = mimeTypes.any { ClipDescription.compareMimeTypes(it, "image/png") }

                if (supportsPng) {
                    val inputContentInfo = InputContentInfoCompat(
                        contentUri,
                        ClipDescription("AI Sticker", arrayOf("image/png")),
                        null
                    )
                    val flags = InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
                    InputConnectionCompat.commitContent(ic, editorInfo, inputContentInfo, flags, null)
                } else {
                    ic.commitText("🎨 [ملصق]", 1)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        @JavascriptInterface
        fun switchKeyboard() {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        @JavascriptInterface
        fun vibrateKey() {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(18)
                }
            } catch (_: Exception) {}
        }
    }
}
