package com.thrm.employeemanagementapp.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.thrm.employeemanagementapp.domain.model.Formatters
import com.thrm.employeemanagementapp.domain.validation.EmployeeFormValidator
import com.thrm.employeemanagementapp.ui.viewmodel.ResumeAttachment
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.writeToFile
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHPhotoLibrary
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypePDF
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.time.Clock

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberMediaPickerLauncher(
    onImagePicked: (localPath: String) -> Unit,
    onDocumentPicked: (attachment: ResumeAttachment?, errorMessage: String?) -> Unit,
    onError: (String) -> Unit,
): MediaPickerLauncher {
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    val currentOnDocumentPicked by rememberUpdatedState(onDocumentPicked)
    val currentOnError by rememberUpdatedState(onError)

    val holder = remember {
        IosPickerHolder(
            onImagePicked = { currentOnImagePicked(it) },
            onDocumentPicked = { att, err -> currentOnDocumentPicked(att, err) },
            onError = { currentOnError(it) },
        )
    }
    holder.onImagePicked = currentOnImagePicked
    holder.onDocumentPicked = currentOnDocumentPicked
    holder.onError = currentOnError

    return holder
}

@OptIn(ExperimentalForeignApi::class)
private class IosPickerHolder(
    var onImagePicked: (String) -> Unit,
    var onDocumentPicked: (ResumeAttachment?, String?) -> Unit,
    var onError: (String) -> Unit,
) : MediaPickerLauncher {

    private var activeImageDelegate: ImagePickerDelegate? = null
    private var activeDocDelegate: DocumentPickerDelegate? = null

    override fun launchCamera() {
        val sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        if (!UIImagePickerController.isSourceTypeAvailable(sourceType)) {
            onError("Camera is not available on this device/simulator")
            return
        }
        when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
            AVAuthorizationStatusAuthorized -> presentImagePicker(sourceType)
            AVAuthorizationStatusNotDetermined -> {
                AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (granted) {
                            presentImagePicker(sourceType)
                        } else {
                            onError("Camera permission is required to take a photo")
                        }
                    }
                }
            }
            else -> onError("Camera permission denied. Enable it in Settings.")
        }
    }

    override fun launchGallery() {
        val sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
        if (!UIImagePickerController.isSourceTypeAvailable(sourceType)) {
            onError("Photo library is unavailable")
            return
        }
        when (PHPhotoLibrary.authorizationStatus()) {
            PHAuthorizationStatusAuthorized, PHAuthorizationStatusLimited -> presentImagePicker(sourceType)
            PHAuthorizationStatusNotDetermined -> {
                PHPhotoLibrary.requestAuthorization { status ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (status == PHAuthorizationStatusAuthorized || status == PHAuthorizationStatusLimited) {
                            presentImagePicker(sourceType)
                        } else {
                            onError("Photo library permission denied")
                        }
                    }
                }
            }
            else -> onError("Photo library permission denied. Enable it in Settings.")
        }
    }

    override fun launchDocumentPicker() {
        val controller = topViewController() ?: run {
            onError("Unable to present document picker")
            return
        }
        val docType = UTType.typeWithFilenameExtension("doc")
        val docxType = UTType.typeWithFilenameExtension("docx")
        val types = listOfNotNull(UTTypePDF, docType, docxType)
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = types, asCopy = true)
        val delegate = DocumentPickerDelegate(
            onDocumentPicked = { att, err ->
                activeDocDelegate = null
                onDocumentPicked(att, err)
            },
            onCancelled = { activeDocDelegate = null },
        )
        activeDocDelegate = delegate
        picker.delegate = delegate
        picker.allowsMultipleSelection = false
        controller.presentViewController(picker, animated = true, completion = null)
    }

    private fun presentImagePicker(sourceType: UIImagePickerControllerSourceType) {
        val controller = topViewController() ?: run {
            onError("Unable to present image picker")
            return
        }
        val picker = UIImagePickerController()
        picker.sourceType = sourceType
        val delegate = ImagePickerDelegate(
            onImagePicked = { path ->
                activeImageDelegate = null
                onImagePicked(path)
            },
            onError = { err ->
                activeImageDelegate = null
                onError(err)
            },
            onCancelled = { activeImageDelegate = null },
        )
        activeImageDelegate = delegate
        picker.delegate = delegate
        controller.presentViewController(picker, animated = true, completion = null)
    }

    private class ImagePickerDelegate(
        private val onImagePicked: (String) -> Unit,
        private val onError: (String) -> Unit,
        private val onCancelled: () -> Unit,
    ) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {

        override fun imagePickerController(
            picker: UIImagePickerController,
            didFinishPickingMediaWithInfo: Map<Any?, *>,
        ) {
            val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
            picker.dismissViewControllerAnimated(true, completion = null)
            if (image == null) {
                onError("Failed to read selected image")
                return
            }
            val jpegData = UIImageJPEGRepresentation(image, 0.85)
            if (jpegData == null) {
                onError("Failed to encode image")
                return
            }
            val avatarsDir = ensureDocumentsSubdir("avatars")
            if (avatarsDir == null) {
                onError("Failed to access storage directory")
                return
            }
            val destPath = "$avatarsDir/avatar_${Clock.System.now().toEpochMilliseconds()}.jpg"
            val written = jpegData.writeToFile(destPath, atomically = true)
            if (written) {
                onImagePicked(destPath)
            } else {
                onError("Failed to write image file")
            }
        }

        override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
            picker.dismissViewControllerAnimated(true, completion = null)
            onCancelled()
        }
    }

    private class DocumentPickerDelegate(
        private val onDocumentPicked: (ResumeAttachment?, String?) -> Unit,
        private val onCancelled: () -> Unit,
    ) : NSObject(), UIDocumentPickerDelegateProtocol {

        override fun documentPicker(
            controller: UIDocumentPickerViewController,
            didPickDocumentsAtURLs: List<*>,
        ) {
            val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
            controller.dismissViewControllerAnimated(true, completion = null)
            val srcPath = url?.path ?: run {
                onDocumentPicked(null, "Unable to read selected file")
                return
            }
            val attrs = NSFileManager.defaultManager.attributesOfItemAtPath(srcPath, error = null)
            val fileSize = (attrs?.get(NSFileSize) as? NSNumber)?.longLongValue ?: 0L
            if (fileSize > EmployeeFormValidator.MAX_RESUME_BYTES) {
                onDocumentPicked(
                    null,
                    "File exceeds 5 MB limit (${Formatters.formatFileSize(fileSize)})",
                )
                return
            }
            val fileName = url.lastPathComponent ?: "resume.pdf"
            val resumesDir = ensureDocumentsSubdir("resumes") ?: run {
                onDocumentPicked(null, "Failed to access documents directory")
                return
            }
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val destPath = "$resumesDir/${Clock.System.now().toEpochMilliseconds()}_$safeName"
            val destUrl = NSURL.fileURLWithPath(destPath)
            NSFileManager.defaultManager.removeItemAtURL(destUrl, error = null)
            val copied = NSFileManager.defaultManager.copyItemAtURL(url, toURL = destUrl, error = null)
            if (!copied) {
                onDocumentPicked(null, "Failed to copy selected document")
                return
            }
            val mimeType = when {
                fileName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
                fileName.endsWith(".doc", ignoreCase = true) -> "application/msword"
                fileName.endsWith(".docx", ignoreCase = true) ->
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                else -> "application/octet-stream"
            }
            onDocumentPicked(
                ResumeAttachment(
                    path = destPath,
                    name = fileName,
                    sizeBytes = fileSize,
                    mimeType = mimeType,
                ),
                null,
            )
        }

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
            controller.dismissViewControllerAnimated(true, completion = null)
            onCancelled()
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ensureDocumentsSubdir(subdir: String): String? {
    val docDir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )?.path ?: return null
    val full = "$docDir/$subdir"
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = full,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return full
}

private fun topViewController(): UIViewController? {
    val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
    var current: UIViewController = root
    while (current.presentedViewController != null) {
        current = current.presentedViewController!!
    }
    return current
}
