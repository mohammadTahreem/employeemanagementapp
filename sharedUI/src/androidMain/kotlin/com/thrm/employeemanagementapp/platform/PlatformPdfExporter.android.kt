package com.thrm.employeemanagementapp.platform

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.DepartmentSummary
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.Formatters
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
actual fun rememberPdfExporter(): PdfExporter {
    val context = LocalContext.current
    val pendingSave = remember { PendingSaveHolder() }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        pendingSave.complete(uri)
    }

    return remember(context, createDocumentLauncher) {
        AndroidPdfExporter(
            context = context,
            requestDestinationUri = { suggestedFileName ->
                val deferred = pendingSave.reset()
                createDocumentLauncher.launch(suggestedFileName)
                deferred.await()
            },
        )
    }
}

private class PendingSaveHolder {
    private var current: CompletableDeferred<Uri?>? = null

    fun reset(): CompletableDeferred<Uri?> {
        current?.cancel()
        return CompletableDeferred<Uri?>().also { current = it }
    }

    fun complete(uri: Uri?) {
        current?.complete(uri)
        current = null
    }
}

private class AndroidPdfExporter(
    private val context: Context,
    private val requestDestinationUri: suspend (suggestedFileName: String) -> Uri?,
) : PdfExporter {

    override suspend fun exportEmployeeProfile(
        employee: Employee,
        currency: AppCurrency,
    ): Result<String> = runCatching {
        val lines = listOf(
            "Name: ${employee.fullName}",
            "Email: ${employee.email}",
            "Phone: ${employee.phoneNumber}",
            "Gender: ${employee.gender.displayName}",
            "Department: ${employee.department.displayName}",
            "Employment Type: ${employee.employmentType.displayName}",
            "Status: ${if (employee.isActive) "Active" else "Inactive"}",
            "Joining Date: ${Formatters.formatDateDdMmmYyyy(employee.joiningDateMillis)}",
            "Salary: ${currency.format(employee.salary)}",
            "Address: ${employee.address}",
            "Skills: ${employee.skills.joinToString(", ") { it.displayName }}",
            "Resume: ${employee.resumeName ?: "None attached"}",
        )
        val safeName = employee.fullName.trim().replace(Regex("[^A-Za-z0-9._-]+"), "_")
        exportViaDocumentPicker(
            suggestedFileName = "${safeName}_Profile.pdf",
            title = "Employee Profile Report",
            subtitle = employee.fullName,
            lines = lines,
        )
    }

    override suspend fun exportDepartmentSummary(
        summaries: List<DepartmentSummary>,
        totalEmployees: Int,
        currency: AppCurrency,
    ): Result<String> = runCatching {
        val lines = buildList {
            add("Total Employees: $totalEmployees")
            add("Currency: ${currency.displayName}")
            add("")
            summaries.forEach { summary ->
                add(
                    "${summary.department.displayName}: " +
                        "${summary.totalCount} total (${summary.activeCount} active, ${summary.inactiveCount} inactive) | " +
                        "Payroll: ${currency.format(summary.totalPayroll)} | " +
                        "Avg: ${currency.format(summary.averageSalary)}",
                )
            }
        }
        exportViaDocumentPicker(
            suggestedFileName = "Department_Summary_${System.currentTimeMillis()}.pdf",
            title = "Department Summary Report",
            subtitle = "Headcount & Payroll Overview",
            lines = lines,
        )
    }

    private suspend fun exportViaDocumentPicker(
        suggestedFileName: String,
        title: String,
        subtitle: String,
        lines: List<String>,
    ): String {
        val tempFile = withContext(Dispatchers.IO) {
            writePdf(
                fileName = "temp_${System.currentTimeMillis()}.pdf",
                title = title,
                subtitle = subtitle,
                lines = lines,
            )
        }
        try {
            val destinationUri = withContext(Dispatchers.Main) {
                requestDestinationUri(suggestedFileName)
            } ?: return ""

            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                    tempFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to open destination file for writing")
            }
            return "Saved $suggestedFileName to local files"
        } finally {
            tempFile.delete()
        }
    }

    private fun writePdf(
        fileName: String,
        title: String,
        subtitle: String,
        lines: List<String>,
    ): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, fileName)

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(29, 78, 216)
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 14f
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
        }
        val dividerPaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1.5f
        }

        var y = 60f
        canvas.drawText(title, 40f, y, titlePaint)
        y += 24f
        canvas.drawText(subtitle, 40f, y, subtitlePaint)
        y += 14f
        canvas.drawLine(40f, y, 555f, y, dividerPaint)
        y += 28f

        for (line in lines) {
            if (line.isEmpty()) {
                y += 12f
                continue
            }
            val wrapped = wrapText(line, maxChars = 76)
            for (part in wrapped) {
                if (y > 800f) break
                canvas.drawText(part, 40f, y, bodyPaint)
                y += 20f
            }
        }

        document.finishPage(page)
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
        return file
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val out = mutableListOf<String>()
        var remaining = text
        while (remaining.length > maxChars) {
            val splitAt = remaining.lastIndexOf(' ', maxChars).let { if (it <= 0) maxChars else it }
            out.add(remaining.substring(0, splitAt).trim())
            remaining = remaining.substring(splitAt).trim()
        }
        if (remaining.isNotEmpty()) out.add(remaining)
        return out
    }
}
