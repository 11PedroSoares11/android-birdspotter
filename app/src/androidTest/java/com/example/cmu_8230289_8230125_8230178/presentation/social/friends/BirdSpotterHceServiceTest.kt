package com.example.cmu_8230289_8230125_8230178.presentation.social.friends

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BirdSpotterHceServiceTest {

    private lateinit var service: BirdSpotterHceService

    @Before
    fun setUp() {
        BirdSpotterHceService.activePayload = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            service = BirdSpotterHceService()
        }
    }

    @After
    fun tearDown() {
        BirdSpotterHceService.activePayload = null
    }

    @Test
    fun selectApdu_WithActiveFriendPayload_ReturnsPayloadAndSwOk() {
        val payload = "BS:FRIEND:user123"
        BirdSpotterHceService.activePayload = payload

        val response = service.processCommandApdu(NfcProtocol.SELECT_APDU, null)

        val expected = payload.toByteArray(Charsets.UTF_8) + NfcProtocol.SW_OK
        assertArrayEquals(expected, response)

        val decoded = String(response, 0, response.size - 2, Charsets.UTF_8)
        assertEquals(payload, decoded)
    }

    @Test
    fun selectApdu_WithoutActivePayload_ReturnsSwNotFound() {
        BirdSpotterHceService.activePayload = null

        val response = service.processCommandApdu(NfcProtocol.SELECT_APDU, null)

        assertArrayEquals(NfcProtocol.SW_NOT_FOUND, response)
    }

    @Test
    fun selectApdu_WithBlankPayload_ReturnsSwNotFound() {
        BirdSpotterHceService.activePayload = "   "

        val response = service.processCommandApdu(NfcProtocol.SELECT_APDU, null)

        assertArrayEquals(NfcProtocol.SW_NOT_FOUND, response)
    }

    @Test
    fun nullOrUnknownCommand_ReturnsSwNotFound() {
        BirdSpotterHceService.activePayload = "BS:GROUP:g1"

        val nullResponse = service.processCommandApdu(null, null)
        val invalidApdu = byteArrayOf(0x00, 0xB0.toByte(), 0x00, 0x00)
        val unknownResponse = service.processCommandApdu(invalidApdu, null)

        assertArrayEquals(NfcProtocol.SW_NOT_FOUND, nullResponse)
        assertArrayEquals(NfcProtocol.SW_NOT_FOUND, unknownResponse)
    }
}