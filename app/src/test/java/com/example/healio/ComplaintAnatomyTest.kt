package com.example.healio

import com.example.healio.ui.screening.findTappedAnatomyZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComplaintAnatomyTest {

    @Test
    fun tappedZonesMapToExpectedComplaintCategories() {
        assertEquals("CHEST_EPIGASTRIC", findTappedAnatomyZone(0.49f, 0.48f))
        assertEquals("ABDOMINAL_PAIN", findTappedAnatomyZone(0.49f, 0.61f))
        assertEquals("DIARRHEA", findTappedAnatomyZone(0.49f, 0.74f))
        assertEquals("CONSTIPATION", findTappedAnatomyZone(0.585f, 0.873f))
        assertNull(findTappedAnatomyZone(0.10f, 0.10f))
    }
}
