package com.thrm.employeemanagementapp.platform

import androidx.compose.runtime.Composable
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.DepartmentSummary
import com.thrm.employeemanagementapp.domain.model.Employee

interface PdfExporter {
    suspend fun exportEmployeeProfile(employee: Employee, currency: AppCurrency): Result<String>
    suspend fun exportDepartmentSummary(
        summaries: List<DepartmentSummary>,
        totalEmployees: Int,
        currency: AppCurrency,
    ): Result<String>
}

@Composable
expect fun rememberPdfExporter(): PdfExporter
