package com.thrm.employeemanagementapp.domain.model

enum class Gender(val displayName: String) {
    MALE("Male"),
    FEMALE("Female"),
    PREFER_NOT_TO_SAY("Prefer not to say"),
    ;

    companion object {
        fun fromName(name: String?): Gender? =
            entries.firstOrNull { it.name == name }
    }
}

enum class Department(val displayName: String, val shortCode: String) {
    ENGINEERING("Engineering", "ENG"),
    HR("HR", "HR"),
    SALES("Sales", "SLS"),
    FINANCE("Finance", "FIN"),
    DESIGN("Design", "DSN"),
    OPS("Ops", "OPS"),
    ;

    companion object {
        fun fromName(name: String?): Department? =
            entries.firstOrNull { it.name == name }
    }
}

enum class Skill(val displayName: String) {
    KOTLIN("Kotlin"),
    COMPOSE("Compose"),
    SWIFT("Swift"),
    ANDROID("Android"),
    IOS("iOS"),
    SQL("SQL"),
    ARCHITECTURE("Architecture"),
    UI_UX("UI/UX"),
    TESTING("Testing"),
    CI_CD("CI/CD"),
    ;

    companion object {
        fun fromName(name: String?): Skill? =
            entries.firstOrNull { it.name == name }
    }
}

enum class EmploymentType(val displayName: String) {
    FULL_TIME("Full-Time"),
    PART_TIME("Part-Time"),
    CONTRACT("Contract"),
    ;

    companion object {
        fun fromName(name: String?): EmploymentType? =
            entries.firstOrNull { it.name == name }
    }
}

enum class SortOption(val displayName: String) {
    NAME_ASC("Name (A→Z)"),
    NAME_DESC("Name (Z→A)"),
    JOINING_DATE_NEWEST("Joining Date (Newest)"),
    JOINING_DATE_OLDEST("Joining Date (Oldest)"),
    SALARY_HIGH_LOW("Salary (High→Low)"),
    SALARY_LOW_HIGH("Salary (Low→High)"),
    ;
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}
