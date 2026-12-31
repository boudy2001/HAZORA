package com.example.hazora.nfc

import android.app.Activity
import android.content.Context
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build
import android.os.Bundle
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Arrays

sealed class NfcReadResult {
    data class Success(val payload: String) : NfcReadResult()
    object EmptyTag : NfcReadResult()
    data class Error(val message: String) : NfcReadResult()
}

sealed class NfcWriteResult {
    data class Success(val bytesWritten: Int, val isLocked: Boolean) : NfcWriteResult()
    object TagReadOnly : NfcWriteResult()
    data class TagTooSmall(val required: Int, val capacity: Int) : NfcWriteResult()
    data class Error(val message: String) : NfcWriteResult()
}

object NfcHardwareManager {

    fun isNfcSupported(context: Context): Boolean {
        return try {
            NfcAdapter.getDefaultAdapter(context) != null
        } catch (e: Exception) {
            false
        }
    }

    fun isNfcEnabled(context: Context): Boolean {
        return try {
            val adapter = NfcAdapter.getDefaultAdapter(context)
            adapter?.isEnabled == true
        } catch (e: Exception) {
            false
        }
    }

    fun enableReaderMode(
        activity: Activity,
        onTagDiscovered: (Tag) -> Unit
    ) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        if (!adapter.isEnabled) return

        val flags = NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS

        val options = Bundle().apply {
            putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250)
        }

        try {
            adapter.enableReaderMode(activity, onTagDiscovered, flags, options)
        } catch (e: Exception) {
            // Graceful fallback if device restricted
        }
    }

    fun disableReaderMode(activity: Activity) {
        try {
            val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
            adapter.disableReaderMode(activity)
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun readNdefPayload(tag: Tag): NfcReadResult {
        return try {
            val ndef = Ndef.get(tag)
            if (ndef == null) {
                return NfcReadResult.Error("Tag does not support NDEF format. Format tag first.")
            }

            ndef.connect()
            val message = ndef.ndefMessage
            ndef.close()

            if (message == null || message.records.isEmpty()) {
                return NfcReadResult.EmptyTag
            }

            val record = message.records[0]
            val payloadText = parseTextRecord(record)
            if (payloadText != null) {
                NfcReadResult.Success(payloadText)
            } else {
                NfcReadResult.EmptyTag
            }
        } catch (e: Exception) {
            NfcReadResult.Error(e.message ?: "Failed to read physical NFC tag")
        }
    }

    fun writeNdefPayload(
        tag: Tag,
        payloadText: String,
        lockAntiTamper: Boolean = false
    ): NfcWriteResult {
        return try {
            val record = NdefRecord.createTextRecord("en", payloadText)
            val message = NdefMessage(arrayOf(record))
            val messageSize = message.byteArrayLength

            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                if (!ndef.isWritable) {
                    ndef.close()
                    return NfcWriteResult.TagReadOnly
                }
                if (ndef.maxSize < messageSize) {
                    val capacity = ndef.maxSize
                    ndef.close()
                    return NfcWriteResult.TagTooSmall(messageSize, capacity)
                }

                ndef.writeNdefMessage(message)

                var locked = false
                if (lockAntiTamper && ndef.canMakeReadOnly()) {
                    ndef.makeReadOnly()
                    locked = true
                }

                ndef.close()
                NfcWriteResult.Success(messageSize, locked)
            } else {
                // Try formatting blank tag
                val formatable = NdefFormatable.get(tag)
                if (formatable != null) {
                    formatable.connect()
                    if (lockAntiTamper) {
                        formatable.formatReadOnly(message)
                    } else {
                        formatable.format(message)
                    }
                    formatable.close()
                    NfcWriteResult.Success(messageSize, lockAntiTamper)
                } else {
                    NfcWriteResult.Error("Tag is not NDEF formatable.")
                }
            }
        } catch (e: Exception) {
            NfcWriteResult.Error(e.message ?: "Write failed to NFC tag.")
        }
    }

    private fun parseTextRecord(record: NdefRecord): String? {
        if (record.tnf != NdefRecord.TNF_WELL_KNOWN || !Arrays.equals(record.type, NdefRecord.RTD_TEXT)) {
            // Raw string fallback
            return try {
                String(record.payload, StandardCharsets.UTF_8)
            } catch (e: Exception) {
                null
            }
        }

        return try {
            val payload = record.payload
            val statusByte = payload[0].toInt()
            val isUtf8 = (statusByte and 0x80) == 0
            val languageCodeLength = statusByte and 0x3F
            val textEncoding: Charset = if (isUtf8) StandardCharsets.UTF_8 else StandardCharsets.UTF_16

            String(
                payload,
                1 + languageCodeLength,
                payload.size - 1 - languageCodeLength,
                textEncoding
            )
        } catch (e: Exception) {
            null
        }
    }
}
