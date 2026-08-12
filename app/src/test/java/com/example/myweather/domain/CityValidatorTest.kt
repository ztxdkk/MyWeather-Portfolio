package com.example.myweather.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CityValidatorTest {
    @Test
    fun `empty input is rejected`() {
        assertTrue(CityValidator.validate("   ") is CityValidation.Invalid)
    }

    @Test
    fun `Chinese city is accepted`() {
        assertEquals(CityValidation.Valid("北京"), CityValidator.validate("北京"))
    }

    @Test
    fun `English city and spaces are normalized`() {
        assertEquals(
            CityValidation.Valid("New York"),
            CityValidator.validate("  New   York  ")
        )
    }

    @Test
    fun `hyphenated city is accepted`() {
        assertEquals(
            CityValidation.Valid("Clermont-Ferrand"),
            CityValidator.validate("Clermont-Ferrand")
        )
    }

    @Test
    fun `digits and punctuation are rejected`() {
        assertTrue(CityValidator.validate("北京123!") is CityValidation.Invalid)
    }
}
