package com.thrm.employeemanagementapp.platform

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

actual suspend fun loadLocalImageBitmap(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val file = File(path)
        if (!file.exists()) return@runCatching null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()
}
