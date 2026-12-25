package com.echocycle.app

import com.echocycle.app.system.OemBrand
import com.echocycle.app.system.OemCompatibilityHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class OemCompatibilityHelperTest {

    @Test
    fun detectsSamsungDevices() {
        assertEquals(
            OemBrand.SAMSUNG,
            OemCompatibilityHelper.detectOemBrand(manufacturer = "samsung", brand = "samsung")
        )
        assertEquals(
            OemBrand.SAMSUNG,
            OemCompatibilityHelper.detectOemBrand(manufacturer = "Samsung Electronics", brand = "Galaxy")
        )
    }

    @Test
    fun detectsXiaomiRedmiAndPocoDevices() {
        assertEquals(
            OemBrand.XIAOMI_REDMI,
            OemCompatibilityHelper.detectOemBrand(manufacturer = "Xiaomi", brand = "Redmi")
        )
        assertEquals(
            OemBrand.XIAOMI_REDMI,
            OemCompatibilityHelper.detectOemBrand(manufacturer = "Xiaomi", brand = "POCO")
        )
        assertEquals(
            OemBrand.XIAOMI_REDMI,
            OemCompatibilityHelper.detectOemBrand(manufacturer = "redmi", brand = "redmi")
        )
    }

    @Test
    fun detectsGenericDevices() {
        assertEquals(
            OemBrand.GENERIC,
            OemCompatibilityHelper.detectOemBrand(manufacturer = "Google", brand = "google")
        )
        assertEquals(
            OemBrand.GENERIC,
            OemCompatibilityHelper.detectOemBrand(manufacturer = "motorola", brand = "motorola")
        )
    }
}
