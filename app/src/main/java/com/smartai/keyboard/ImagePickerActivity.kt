package com.smartai.keyboard

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback

class ImagePickerActivity : Activity() {

    companion object {
        var fileCallback: ValueCallback<Array<Uri>>? = null
        private const val REQ_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(Intent.createChooser(intent, "اختر صورة للملصق"), REQ_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CODE) {
            val uri = data?.data
            if (resultCode == RESULT_OK && uri != null) {
                fileCallback?.onReceiveValue(arrayOf(uri))
            } else {
                fileCallback?.onReceiveValue(null)
            }
            fileCallback = null
        }
        finish()
    }
}
