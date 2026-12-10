package com.example

import com.example.core.common.PhoneNumberNormalizer
import com.example.core.common.PhoneNumberType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {

    @Test
    fun `normalizes Vietnamese mobile formats to E164`() {
        val n1 = PhoneNumberNormalizer.normalize("090 123 4567")
        assertTrue(n1.isValid)
        assertEquals("+84901234567", n1.e164)
        assertEquals("MobiFone", n1.carrierHint)
        assertEquals(PhoneNumberType.MOBILE, n1.numberType)

        val n2 = PhoneNumberNormalizer.normalize("84381234567")
        assertTrue(n2.isValid)
        assertEquals("+84381234567", n2.e164)
        assertEquals("Viettel", n2.carrierHint)

        val n3 = PhoneNumberNormalizer.normalize("+840811234567")
        assertTrue(n3.isValid)
        assertEquals("+84811234567", n3.e164)
        assertEquals("Vinaphone", n3.carrierHint)
    }

    @Test
    fun `normalizes Vietnamese landlines and shortcodes`() {
        val hanoi = PhoneNumberNormalizer.normalize("02438123456")
        assertTrue(hanoi.isValid)
        assertEquals("+842438123456", hanoi.e164)
        assertEquals(PhoneNumberType.LANDLINE, hanoi.numberType)
        assertEquals("Landline (Hanoi)", hanoi.carrierHint)

        val service1900 = PhoneNumberNormalizer.normalize("19001234")
        assertTrue(service1900.isValid)
        assertEquals("+8419001234", service1900.e164)
        assertEquals(PhoneNumberType.PREMIUM_SERVICE, service1900.numberType)

        val emergency = PhoneNumberNormalizer.normalize("113")
        assertTrue(emergency.isValid)
        assertEquals("113", emergency.e164)
        assertEquals(PhoneNumberType.SHORTCODE, emergency.numberType)
    }

    @Test
    fun `normalizes international and hidden numbers`() {
        val us = PhoneNumberNormalizer.normalize("001-415-555-0100")
        assertTrue(us.isValid)
        assertEquals("+14155550100", us.e164)
        assertEquals("US / Canada", us.regionLabel)
        assertEquals(PhoneNumberType.INTERNATIONAL, us.numberType)

        val hidden = PhoneNumberNormalizer.normalize("PRIVATE")
        assertFalse(hidden.isValid)
        assertTrue(hidden.isHiddenOrPrivate)
        assertEquals("HIDDEN", hidden.e164)
    }

    @Test
    fun `matches national and E164 prefixes accurately`() {
        assertTrue(PhoneNumberNormalizer.matchesPrefix("+8419001234", "+841900"))
        assertTrue(PhoneNumberNormalizer.matchesPrefix("+8419001234", "1900"))
        assertTrue(PhoneNumberNormalizer.matchesPrefix("+84248881234", "024888"))
        assertFalse(PhoneNumberNormalizer.matchesPrefix("+84901234567", "024888"))
    }
}
