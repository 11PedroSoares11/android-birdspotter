package com.example.cmu_8230289_8230125_8230178.presentation.social.friends

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.nfc.NfcAdapter
import android.nfc.cardemulation.HostApduService
import android.nfc.tech.IsoDep
import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

object NfcProtocol {
    val SELECT_APDU = byteArrayOf(
        0x00, 0xA4.toByte(), 0x04, 0x00,
        0x07,
        0xF0.toByte(), 0x01, 0x02, 0x03, 0x04, 0x05, 0x06,
        0x00
    )
    val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
    val SW_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())
}

class BirdSpotterHceService : HostApduService() {
    companion object {
        @Volatile
        var activePayload: String? = null
    }

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        if (commandApdu == null) return NfcProtocol.SW_NOT_FOUND

        val isSelectCommand = commandApdu.size >= 4 &&
                commandApdu[0] == 0x00.toByte() &&
                commandApdu[1] == 0xA4.toByte() &&
                commandApdu[2] == 0x04.toByte() &&
                commandApdu[3] == 0x00.toByte()

        if (isSelectCommand) {
            val payload = activePayload
            if (!payload.isNullOrBlank()) {
                return payload.toByteArray(Charsets.UTF_8) + NfcProtocol.SW_OK
            }
        }
        return NfcProtocol.SW_NOT_FOUND
    }

    override fun onDeactivated(reason: Int) {
        Log.d("BirdSpotterHCE", "Desativado: $reason")
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun NfcReaderEffect(
    onPayloadRead: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()

    DisposableEffect(activity) {
        val nfcAdapter = activity?.let { NfcAdapter.getDefaultAdapter(it) }

        if (activity != null && nfcAdapter != null && nfcAdapter.isEnabled) {
            val readerCallback = NfcAdapter.ReaderCallback { tag ->
                try {
                    val isoDep = IsoDep.get(tag) ?: return@ReaderCallback
                    isoDep.connect()
                    val response = isoDep.transceive(NfcProtocol.SELECT_APDU)
                    isoDep.close()

                    if (response.size > 2 &&
                        response[response.size - 2] == 0x90.toByte() &&
                        response[response.size - 1] == 0x00.toByte()
                    ) {
                        val payload = String(response, 0, response.size - 2, Charsets.UTF_8)
                        if (payload.isNotBlank()) {
                            activity.runOnUiThread {
                                onPayloadRead(payload)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("BirdSpotterNFC", "Erro ao ler tag NFC: ${e.message}", e)
                }
            }

            nfcAdapter.enableReaderMode(
                activity,
                readerCallback,
                NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
                null
            )
        }

        onDispose {
            if (activity != null && nfcAdapter != null) {
                try {
                    nfcAdapter.disableReaderMode(activity)
                } catch (_: Exception) {
                }
            }
        }
    }
}