package kz.automarket.app

import org.junit.Assert.*
import org.junit.Test

class CarRulesTest {
    @Test fun validCar() = assertTrue(CarRules.valid("Toyota", "Camry", 2014, 8_500_000, 100000, "Almaty"))
    @Test fun emptyBrand() = assertFalse(CarRules.valid("", "Camry", 2014, 1, 0, "Almaty"))
    @Test fun invalidYear() = assertFalse(CarRules.valid("Kia", "Rio", 1500, 1, 0, "Almaty"))
    @Test fun invalidPrice() = assertFalse(CarRules.valid("Kia", "Rio", 2018, 0, 0, "Almaty"))
    @Test fun invalidMileage() = assertFalse(CarRules.valid("Kia", "Rio", 2018, 1, -1, "Almaty"))
    @Test fun missingYear() = assertFalse(CarRules.valid("Kia", "Rio", null, 1, 0, "Almaty"))
    @Test fun formattedPrice() = assertEquals("8 500 000 ₸", CarRules.money(8_500_000))
}
