package com.thrm.employeemanagementapp.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.DepartmentSummary
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.Formatters
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UIGraphicsPDFRenderer
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.NSFontAttributeName
import platform.UIKit.UIViewController
import platform.UIKit.drawAtPoint
import platform.CoreGraphics.CGPointMake
import kotlin.time.Clock

@Composable
actual fun rememberPdfExporter(): PdfExporter = remember { IosPdfExporter() }

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosPdfExporter : PdfExporter {

    override suspend fun exportEmployeeProfile(
        employee: Employee,
        currency: AppCurrency,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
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
            val path = renderPdf(
                fileName = "employee_${employee.id}_${Clock.System.now().toEpochMilliseconds()}.pdf",
                title = "Employee Profile Report",
                subtitle = employee.fullName,
                lines = lines,
            )
            withContext(Dispatchers.Main) {
                presentShareSheet(path)
            }
            path
        }
    }

    override suspend fun exportDepartmentSummary(
        summaries: List<DepartmentSummary>,
        totalEmployees: Int,
        currency: AppCurrency,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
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
            val path = renderPdf(
                fileName = "department_summary_${Clock.System.now().toEpochMilliseconds()}.pdf",
                title = "Department Summary Report",
                subtitle = "Headcount & Payroll Overview",
                lines = lines,
            )
            withContext(Dispatchers.Main) {
                presentShareSheet(path)
            }
            path
        }
    }

    private fun renderPdf(
        fileName: String,
        title: String,
        subtitle: String,
        lines: List<String>,
    ): String {
        val bounds = CGRectMake(0.0, 0.0, 595.0, 842.0)
        val renderer = UIGraphicsPDFRenderer(bounds = bounds)
        val titleAttrs: Map<Any?, Any?> = mapOf(
            NSFontAttributeName to UIFont.boldSystemFontOfSize(20.0),
            NSForegroundColorAttributeName to UIColor.colorWithRed(
                red = 29.0 / 255.0,
                green = 78.0 / 255.0,
                blue = 216.0 / 255.0,
                alpha = 1.0,
            ),
        )
        val subtitleAttrs: Map<Any?, Any?> = mapOf(
            NSFontAttributeName to UIFont.systemFontOfSize(14.0),
            NSForegroundColorAttributeName to UIColor.darkGrayColor,
        )
        val bodyAttrs: Map<Any?, Any?> = mapOf(
            NSFontAttributeName to UIFont.systemFontOfSize(12.0),
            NSForegroundColorAttributeName to UIColor.blackColor,
        )

        val data = renderer.PDFDataWithActions { context ->
            context?.beginPage()
            var y = 48.0
            NSString.create(string = title).drawAtPoint(CGPointMake(40.0, y), withAttributes = titleAttrs)
            y += 28.0
            NSString.create(string = subtitle).drawAtPoint(CGPointMake(40.0, y), withAttributes = subtitleAttrs)
            y += 30.0
            for (line in lines) {
                if (line.isEmpty()) {
                    y += 12.0
                    continue
                }
                if (y > 800.0) break
                NSString.create(string = line).drawAtPoint(CGPointMake(40.0, y), withAttributes = bodyAttrs)
                y += 22.0
            }
        }
        val path = NSTemporaryDirectory() + fileName
        data.writeToFile(path, atomically = true)
        return path
    }

    private fun presentShareSheet(path: String) {
        val controller = topRootViewController() ?: return
        val fileUrl = NSURL.fileURLWithPath(path)
        val shareSheet = UIActivityViewController(
            activityItems = listOf(fileUrl),
            applicationActivities = null,
        )
        controller.presentViewController(shareSheet, animated = true, completion = null)
    }

    private fun topRootViewController(): UIViewController? {
        val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
        var current: UIViewController = root
        while (current.presentedViewController != null) {
            current = current.presentedViewController!!
        }
        return current
    }
}
