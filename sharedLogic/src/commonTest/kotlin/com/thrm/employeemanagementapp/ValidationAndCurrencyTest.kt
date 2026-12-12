package com.thrm.employeemanagementapp

import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.Formatters
import com.thrm.employeemanagementapp.domain.model.Gender
import com.thrm.employeemanagementapp.domain.model.Skill
import com.thrm.employeemanagementapp.domain.validation.EmployeeFormInput
import com.thrm.employeemanagementapp.domain.validation.EmployeeFormValidator
import com.thrm.employeemanagementapp.domain.validation.PhoneNormalizer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidationAndCurrencyTest {

    @Test
    fun normalizePhoneStripsFormattingAndCountryPrefix() {
        assertEquals("9876543210", PhoneNormalizer.normalize("+91 98765-43210"))
        assertEquals("9876543210", PhoneNormalizer.normalize("(987) 654-3210"))
        assertEquals("9876543210", PhoneNormalizer.normalize("09876543210"))
    }

    @Test
    fun normalizePhonePreservesValid10DigitNumberStartingWith91() {
        assertEquals("9123456789", PhoneNormalizer.normalize("9123456789"))
    }

    @Test
    fun validateFullNameTrimsWhitespaceAndChecksMinLength() {
        assertNotNull(EmployeeFormValidator.validateFullName("   "))
        assertNotNull(EmployeeFormValidator.validateFullName(" Al "))
        assertNull(EmployeeFormValidator.validateFullName("  Ada Lovelace  "))
    }

    @Test
    fun validateEmailRejectsInvalidFormatsAndAcceptsValid() {
        assertNotNull(EmployeeFormValidator.validateEmail(""))
        assertNotNull(EmployeeFormValidator.validateEmail("bad-email"))
        assertNotNull(EmployeeFormValidator.validateEmail("user@domain"))
        assertNull(EmployeeFormValidator.validateEmail("  Alice.Smith@Company.com "))
    }

    @Test
    fun validatePhoneRequiresExactly10DigitsAfterNormalization() {
        assertNotNull(EmployeeFormValidator.validatePhone("12345"))
        assertNotNull(EmployeeFormValidator.validatePhone("98765abc10"))
        assertNull(EmployeeFormValidator.validatePhone("+91 98765-43210"))
    }

    @Test
    fun validateAddressJoiningDateAndSalaryEnforceConstraints() {
        val todayEnd = 1_750_000_000_000L
        assertNotNull(EmployeeFormValidator.validateAddress("Short"))
        assertNull(EmployeeFormValidator.validateAddress("221B Baker Street"))

        assertNotNull(EmployeeFormValidator.validateJoiningDate(todayEnd + 86_400_000L, todayEnd))
        assertNull(EmployeeFormValidator.validateJoiningDate(todayEnd - 86_400_000L, todayEnd))

        assertNotNull(EmployeeFormValidator.validateSalary("0"))
        assertNotNull(EmployeeFormValidator.validateSalary("-500"))
        assertNotNull(EmployeeFormValidator.validateSalary("abc"))
        assertNull(EmployeeFormValidator.validateSalary("75000.5"))
    }

    @Test
    fun validateAllReturnsValidOnlyWhenEveryFieldPasses() {
        val todayEnd = 1_750_000_000_000L
        val invalid = EmployeeFormInput(
            fullName = "Ada",
            email = "ada@company.com",
            phoneNumber = "9876543210",
            address = "123 Main Street",
            gender = Gender.FEMALE,
            department = Department.ENGINEERING,
            skills = emptySet(),
            employmentType = EmploymentType.FULL_TIME,
            joiningDateMillis = todayEnd - 1_000L,
            salary = "120000",
        )
        assertFalse(EmployeeFormValidator.validateAll(invalid, todayEnd).isValid)

        val valid = invalid.copy(skills = setOf(Skill.KOTLIN))
        assertTrue(EmployeeFormValidator.validateAll(valid, todayEnd).isValid)
    }

    @Test
    fun currencyDefaultsToUsdAndFormatsAmountsAcrossCurrencies() {
        assertEquals(AppCurrency.USD, AppCurrency.DEFAULT)
        assertEquals("$120,000", AppCurrency.USD.format(120_000.0))
        assertEquals("₹1,250,000.50", AppCurrency.INR.format(1_250_000.5))
        assertEquals("€99", AppCurrency.EUR.format(99.0))
    }

    @Test
    fun formatDateUsesDdMmmYyyy() {
        // 2026-12-12T00:00:00Z = 1797033600000 ms
        assertEquals("12 Dec 2026", Formatters.formatDateDdMmmYyyy(1_797_033_600_000L))
    }
}
