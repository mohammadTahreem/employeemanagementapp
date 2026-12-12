package com.thrm.employeemanagementapp.platform

import androidx.compose.ui.graphics.ImageBitmap

expect suspend fun loadLocalImageBitmap(path: String): ImageBitmap?
