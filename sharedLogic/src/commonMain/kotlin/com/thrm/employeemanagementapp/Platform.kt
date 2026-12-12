package com.thrm.employeemanagementapp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
