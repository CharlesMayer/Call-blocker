package com.example.callblocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberRulesTest {

    @Test fun normalisesUsFormats() {
        assertEquals("5551234567", NumberRules.toNational("+1 (555) 123-4567"))
        assertEquals("5551234567", NumberRules.toNational("15551234567"))
        assertEquals("5551234567", NumberRules.toNational("555.123.4567"))
        assertNull(NumberRules.toNational(""))
        assertNull(NumberRules.toNational(null))
        assertNull(NumberRules.toNational("+44 20 7946 0958"))
        assertNull(NumberRules.toNational("12345"))
    }

    @Test fun cleansPrefixInput() {
        assertEquals("555123", NumberRules.cleanPrefix("555123"))
        assertEquals("555123", NumberRules.cleanPrefix("(555) 123"))
        assertEquals("555123", NumberRules.cleanPrefix("+1 555 123"))
        assertNull(NumberRules.cleanPrefix("55512"))
        assertNull(NumberRules.cleanPrefix("5551234"))
    }

    @Test fun blocksByPrefixAndNumber() {
        val numbers = setOf("2125550000")
        val prefixes = setOf("555123")
        assertEquals("Prefix (555) 123-xxxx", NumberRules.blockReason("5551239999", numbers, prefixes))
        assertEquals("Blocked number", NumberRules.blockReason("2125550000", numbers, prefixes))
        assertNull(NumberRules.blockReason("5551249999", numbers, prefixes))
        assertNull(NumberRules.blockReason("2125550001", numbers, prefixes))
    }
}
