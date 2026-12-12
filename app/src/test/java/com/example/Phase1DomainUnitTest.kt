package com.example

import com.example.data.repository.Phase1SeedCatalog
import com.example.domain.model.AppLanguage
import com.example.domain.validation.InputValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1DomainUnitTest {

    @Test
    fun `validates Indian 10 digit mobile numbers starting with 6 to 9`() {
        assertTrue(InputValidators.isValidIndianMobile("9876543210"))
        assertTrue(InputValidators.isValidIndianMobile("6000012345"))
        assertFalse(InputValidators.isValidIndianMobile("5876543210"))
        assertFalse(InputValidators.isValidIndianMobile("987654321"))
        assertFalse(InputValidators.isValidIndianMobile("1234567890"))
    }

    @Test
    fun `formats E164 and masks phone numbers safely`() {
        assertEquals("+919876543210", InputValidators.formatE164("9876543210"))
        assertEquals("+91 ••••• 3210", InputValidators.maskPhone("+919876543210"))
    }

    @Test
    fun `validates 6 digit OTP and profile fields`() {
        assertTrue(InputValidators.isValidOtp("123456"))
        assertFalse(InputValidators.isValidOtp("12345"))
        assertFalse(InputValidators.isValidOtp("12a456"))
        assertTrue(InputValidators.isValidFullName("Aarav Sharma"))
        assertFalse(InputValidators.isValidFullName("A"))
        assertTrue(InputValidators.isValidCity("Jaipur"))
    }

    @Test
    fun `phase 1 seed catalog provides bilingual categories and all 13 RLS tables`() {
        val categories = Phase1SeedCatalog.defaultCategories
        assertEquals(6, categories.size)
        assertEquals("AC Repair & Service", categories.first().localizedName(AppLanguage.EN))
        assertEquals("एसी मरम्मत और सर्विस", categories.first().localizedName(AppLanguage.HI))
        assertEquals(13, Phase1SeedCatalog.phase1SchemaTables.size)
    }
}
