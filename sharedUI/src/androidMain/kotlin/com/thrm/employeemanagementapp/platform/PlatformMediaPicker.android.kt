package com.thrm.employeemanagementapp.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.thrm.employeemanagementapp.domain.model.Formatters
import com.thrm.employeemanagementapp.domain.validation.EmployeeFormValidator
import com.thrm.employeemanagementapp.ui.viewmodel.ResumeAttachment
import java.io.File
import java.io.FileOutputStream

@Composable
actual fun rememberMediaPickerLauncher(
    onImagePicked: (localPath: String) -> Unit,
    onDocumentPicked: (attachment: ResumeAttachment?, errorMessage: String?) -> Unit,
    onError: (String) -> Unit,
): MediaPickerLauncher {
    val context = LocalContext.current
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    val currentOnDocumentPicked by rememberUpdatedState(onDocumentPicked)
    val currentOnError by rememberUpdatedState(onError)

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null && file.exists() && file.length() > 0L) {
            val savedPath = moveToPrivateAvatars(context, file)
            if (savedPath != null) {
                currentOnImagePicked(savedPath)
            } else {
                currentOnError("Failed to save captured photo")
            }
        } else {
            file?.delete()
        }
    }

    val launchCameraCapture = {
        val tempDir = File(context.cacheDir, "camera_temp").apply { mkdirs() }
        val tempFile = File(tempDir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile,
        )
        pendingCameraFile = tempFile
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            currentOnError("Camera permission is required to take a photo")
        }
    }

    val pickVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val saved = copyUriToPrivateAvatars(context, uri)
            if (saved != null) {
                currentOnImagePicked(saved)
            } else {
                currentOnError("Failed to import selected image")
            }
        }
    }

    val galleryPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pickVisualMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        } else {
            currentOnError("Photo library permission is required to select an image")
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            handlePickedDocument(context, uri, currentOnDocumentPicked)
        }
    }

    return remember(context) {
        object : MediaPickerLauncher {
            override fun launchCamera() {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    launchCameraCapture()
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }

            override fun launchGallery() {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    galleryPermission,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    pickVisualMediaLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                } else {
                    galleryPermissionLauncher.launch(galleryPermission)
                }
            }

            override fun launchDocumentPicker() {
                openDocumentLauncher.launch(
                    arrayOf(
                        "application/pdf",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    ),
                )
            }
        }
    }
}

private fun moveToPrivateAvatars(context: Context, source: File): String? = runCatching {
    val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
    val dest = File(avatarsDir, "avatar_${System.currentTimeMillis()}.jpg")
    source.inputStream().use { input ->
        FileOutputStream(dest).use { output -> input.copyTo(output) }
    }
    source.delete()
    dest.absolutePath
}.getOrNull()

private fun copyUriToPrivateAvatars(context: Context, uri: Uri): String? = runCatching {
    val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
    val dest = File(avatarsDir, "avatar_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(dest).use { output -> input.copyTo(output) }
    } ?: return null
    dest.absolutePath
}.getOrNull()

private fun handlePickedDocument(
    context: Context,
    uri: Uri,
    onResult: (ResumeAttachment?, String?) -> Unit,
) {
    val resolver = context.contentResolver
    var displayName = "resume.pdf"
    var reportedSize = -1L

    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    reportedSize = cursor.getLong(sizeIdx)
                }
            }
        }

    if (reportedSize > EmployeeFormValidator.MAX_RESUME_BYTES) {
        onResult(
            null,
            "File exceeds 5 MB limit (${Formatters.formatFileSize(reportedSize)})",
        )
        return
    }

    val mimeType = resolver.getType(uri) ?: inferMimeType(displayName)
    val resumesDir = File(context.filesDir, "resumes").apply { mkdirs() }
    val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val dest = File(resumesDir, "${System.currentTimeMillis()}_$safeName")

    val copiedBytes = runCatching {
        var total = 0L
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                val buffer = ByteArray(8192)
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    total += read
                    if (total > EmployeeFormValidator.MAX_RESUME_BYTES) {
                        return@runCatching -1L
                    }
                    output.write(buffer, 0, read)
                }
            }
        } ?: return@runCatching -2L
        total
    }.getOrDefault(-2L)

    when {
        copiedBytes == -1L -> {
            dest.delete()
            onResult(null, "File exceeds 5 MB limit")
        }
        copiedBytes < 0L -> {
            dest.delete()
            onResult(null, "Unable to read selected document")
        }
        else -> {
            onResult(
                ResumeAttachment(
                    path = dest.absolutePath,
                    name = displayName,
                    sizeBytes = copiedBytes,
                    mimeType = mimeType,
                ),
                null,
            )
        }
    }
}

private fun inferMimeType(name: String): String = when {
    name.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
    name.endsWith(".doc", ignoreCase = true) -> "application/msword"
    name.endsWith(".docx", ignoreCase = true) ->
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    else -> "application/octet-stream"
}
