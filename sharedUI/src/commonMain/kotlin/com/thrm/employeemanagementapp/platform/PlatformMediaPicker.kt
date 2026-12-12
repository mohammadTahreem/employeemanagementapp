package com.thrm.employeemanagementapp.platform

import androidx.compose.runtime.Composable
import com.thrm.employeemanagementapp.ui.viewmodel.ResumeAttachment

interface MediaPickerLauncher {
    fun launchCamera()
    fun launchGallery()
    fun launchDocumentPicker()
}

@Composable
expect fun rememberMediaPickerLauncher(
    onImagePicked: (localPath: String) -> Unit,
    onDocumentPicked: (attachment: ResumeAttachment?, errorMessage: String?) -> Unit,
    onError: (String) -> Unit,
): MediaPickerLauncher
