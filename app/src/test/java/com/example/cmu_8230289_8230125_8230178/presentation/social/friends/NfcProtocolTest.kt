
package com.example.cmu_8230289_8230125_8230178.presentation.social.friends

import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Test

class NfcProtocolTest {

    @After
    fun tearDown() {
        BirdSpotterHceService.activePayload = null
    }

    @Test
    fun processCommandApdu_ValidSelectWithPayload_ReturnsPayloadAndSwOk() {
        BirdSpotterHceService.activePayload = "BS:FRIEND:user123"

        val service = BirdSpotterHceService()

        val response = service.processCommandApdu(
            NfcProtocol.SELECT_APDU,
            null
        )

        val payload = String(
            response,
            0,
            response.size - 2,
            Charsets.UTF_8
        )

        val status = response.copyOfRange(
            response.size - 2,
            response.size
        )

        assertThat(payload).isEqualTo("BS:FRIEND:user123")
        assertThat(status).isEqualTo(NfcProtocol.SW_OK)
    }

    @Test
    fun processCommandApdu_NullOrUnknownCommand_ReturnsNotFound() {
        BirdSpotterHceService.activePayload = "BS:FRIEND:user123"

        val service = BirdSpotterHceService()

        assertThat(
            service.processCommandApdu(null, null)
        ).isEqualTo(NfcProtocol.SW_NOT_FOUND)

        assertThat(
            service.processCommandApdu(byteArrayOf(0x00, 0x00), null)
        ).isEqualTo(NfcProtocol.SW_NOT_FOUND)
    }
}
