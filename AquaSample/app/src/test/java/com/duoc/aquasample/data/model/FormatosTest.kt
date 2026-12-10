package com.duoc.aquasample.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatosTest {

    @Test
    fun `los centimetros se muestran sin decimales sobrantes y con formato chileno`() {
        assertEquals("950 cm", formatearCm(950.0))
        assertEquals("1.250,5 cm", formatearCm(1250.5))
        assertEquals("1,5 cm", formatearCm(1.5))
    }
}
