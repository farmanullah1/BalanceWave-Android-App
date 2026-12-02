package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CarrierRepository
import com.example.domain.Carrier
import com.example.domain.CarrierDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CarrierDetectorTest {
  private lateinit var repository: CarrierRepository
  private lateinit var detector: CarrierDetector

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    repository = CarrierRepository(context)
    detector = repository.detector
  }

  @Test
  fun `carriers json has no prefix mapped to two carriers`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val json = context.assets.open(CarrierRepository.CARRIERS_ASSET_PATH).bufferedReader().use { it.readText() }
    val entries = CarrierRepository.parseEntries(json)

    val seen = mutableMapOf<String, Carrier>()
    for ((prefix, carrier) in entries) {
      val previous = seen.put(prefix, carrier)
      assertTrue(
        "Prefix $prefix was mapped to both $previous and $carrier",
        previous == null || previous == carrier,
      )
    }
    assertTrue(seen.isNotEmpty())
  }

  @Test
  fun `normalizes canonical 03001234567`() {
    assertEquals("03001234567", detector.normalize("03001234567"))
  }

  @Test
  fun `normalizes 10 digit 3001234567`() {
    assertEquals("03001234567", detector.normalize("3001234567"))
  }

  @Test
  fun `normalizes +923001234567 with spaces and dashes`() {
    assertEquals("03001234567", detector.normalize("+92 (300) 123-4567"))
  }

  @Test
  fun `normalizes 00923001234567`() {
    assertEquals("03001234567", detector.normalize("0092 300 1234567"))
  }

  @Test
  fun `rejects invalid length or non-03 prefix`() {
    assertNull(detector.normalize("0300123456"))
    assertNull(detector.normalize("02112345678"))
    assertNull(detector.normalize("abc12345678"))
  }

  @Test
  fun `detects Jazz for 0300 and 0321`() {
    assertEquals(Carrier.JAZZ, detector.detect("03001234567"))
    assertEquals(Carrier.JAZZ, detector.detect("03211234567"))
  }

  @Test
  fun `detects Zong for 0312 and 0370`() {
    assertEquals(Carrier.ZONG, detector.detect("03121234567"))
    assertEquals(Carrier.ZONG, detector.detect("03701234567"))
  }

  @Test
  fun `detects Ufone for 0333`() {
    assertEquals(Carrier.UFONE, detector.detect("03331234567"))
  }

  @Test
  fun `detects Telenor for 0345`() {
    assertEquals(Carrier.TELENOR, detector.detect("03451234567"))
  }

  @Test
  fun `detects SCOM for 0355`() {
    assertEquals(Carrier.SCOM, detector.detect("03551234567"))
  }

  @Test
  fun `returns Unknown rather than guessing for unassigned 0399 prefix`() {
    assertEquals(Carrier.UNKNOWN, detector.detect("03991234567"))
    val analysis = detector.analyze("03991234567")
    assertTrue(analysis.isCompleteValid)
    assertTrue(analysis.hasPrefixCandidate)
    assertEquals(Carrier.UNKNOWN, analysis.carrier)
    assertFalse(analysis.isInvalidFormat)
  }
}
