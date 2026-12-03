package com.fm1live.app

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * USB-MIDI diretto sul cavo USB-OTG, senza il servizio MIDI di Android (che esiste solo da Android 6):
 * cosi' l'app funziona da Android 5.0. Stessa logica di UsbMidi.java dell'app fm1-mirror-spyglass:
 * l'interfaccia MIDI Streaming (classe Audio 1, sottoclasse 3), pacchetti USB-MIDI da 4 byte.
 */
class UsbMidiLink private constructor(
    val device: UsbDevice,
    private val conn: UsbDeviceConnection,
    private val intf: UsbInterface,
    private val epIn: UsbEndpoint,
    private val epOut: UsbEndpoint,
) {
    @Volatile
    private var closed = false
    private var reader: Thread? = null

    /** Riceve un messaggio SysEx completo (da F0 a F7), dal thread di lettura. */
    fun startReading(onSysex: (ByteArray) -> Unit) {
        val assembler = SysexAssembler(onSysex)
        val t = Thread({
            val buf = ByteArray(maxOf(64, epIn.maxPacketSize))
            while (!closed) {
                val n = conn.bulkTransfer(epIn, buf, buf.size, 250)
                if (n <= 0) continue
                var i = 0
                while (i + 4 <= n) {
                    val len = packetLength(buf[i].toInt() and 0x0f)
                    if (len > 0) assembler.feed(buf, i + 1, len)
                    i += 4
                }
            }
        }, "FM-1 USB MIDI")
        t.isDaemon = true
        t.start()
        reader = t
    }

    /** Invia messaggi MIDI interi (SysEx compresi). */
    @Synchronized
    @Throws(IOException::class)
    fun send(m: ByteArray) {
        if (closed) throw IOException("USB chiuso")
        val p = packets(m)
        val max = maxOf(4, epOut.maxPacketSize / 4 * 4)
        var i = 0
        while (i < p.size) {
            val n = minOf(max, p.size - i)
            val chunk = p.copyOfRange(i, i + n)
            if (conn.bulkTransfer(epOut, chunk, n, 1000) < 0) throw IOException("Scrittura USB fallita")
            i += n
        }
    }

    fun isPresent(um: UsbManager): Boolean =
        um.deviceList.values.any { it.deviceId == device.deviceId }

    fun close() {
        closed = true
        try {
            conn.releaseInterface(intf)
        } catch (_: RuntimeException) {
        }
        conn.close()
    }

    /** Ricompone i SysEx che arrivano a pezzi di 1-3 byte. */
    private class SysexAssembler(val sink: (ByteArray) -> Unit) {
        private val part = ByteArrayOutputStream()
        private var inside = false

        fun feed(data: ByteArray, offset: Int, count: Int) {
            for (i in offset until offset + count) {
                val b = data[i].toInt() and 0xff
                when {
                    b == 0xf0 -> {
                        part.reset(); part.write(b); inside = true
                    }
                    b >= 0xf8 -> {}
                    inside && b == 0xf7 -> {
                        part.write(b); inside = false; sink(part.toByteArray())
                    }
                    inside && b < 0x80 -> part.write(b)
                    else -> inside = false
                }
            }
        }
    }

    companion object {
        /** L'interfaccia MIDI del dispositivo, oppure null. */
        fun midiInterface(d: UsbDevice): UsbInterface? {
            for (i in 0 until d.interfaceCount) {
                val f = d.getInterface(i)
                if (f.interfaceClass == UsbConstants.USB_CLASS_AUDIO && f.interfaceSubclass == 3 && f.endpointCount > 0) return f
            }
            return null
        }

        /** I dispositivi USB-MIDI collegati (di solito solo l'FM-1). */
        fun findDevices(um: UsbManager): List<UsbDevice> =
            um.deviceList.values.filter { midiInterface(it) != null }

        /** Apre il dispositivo (permesso USB gia' concesso). */
        fun open(um: UsbManager, d: UsbDevice): UsbMidiLink? {
            val f = midiInterface(d) ?: return null
            if (!um.hasPermission(d)) return null
            var epIn: UsbEndpoint? = null
            var epOut: UsbEndpoint? = null
            for (e in 0 until f.endpointCount) {
                val ep = f.getEndpoint(e)
                if (ep.type != UsbConstants.USB_ENDPOINT_XFER_BULK) continue
                if (ep.direction == UsbConstants.USB_DIR_IN && epIn == null) epIn = ep
                if (ep.direction == UsbConstants.USB_DIR_OUT && epOut == null) epOut = ep
            }
            if (epIn == null || epOut == null) return null
            val c = um.openDevice(d) ?: return null
            if (!c.claimInterface(f, true)) {
                c.close()
                return null
            }
            return UsbMidiLink(d, c, f, epIn, epOut)
        }

        /** Quanti byte MIDI porta un pacchetto con questo Code Index Number. */
        fun packetLength(cin: Int): Int = when (cin) {
            0x5, 0xf -> 1
            0x2, 0x6, 0xc, 0xd -> 2
            0x3, 0x4, 0x7, 0x8, 0x9, 0xa, 0xb, 0xe -> 3
            else -> 0
        }

        /** Messaggi MIDI interi -> pacchetti USB-MIDI sul cavo 0. */
        fun packets(m: ByteArray): ByteArray {
            val out = ByteArrayOutputStream()
            var i = 0
            val end = m.size
            while (i < end) {
                val b = m[i].toInt() and 0xff
                if (b == 0xf0) {
                    var j = i
                    while (j < end && (m[j].toInt() and 0xff) != 0xf7) j++
                    val stop = minOf(end, j + 1)
                    while (i < stop) {
                        val left = stop - i
                        val take = minOf(3, left)
                        val last = left <= 3 && (m[stop - 1].toInt() and 0xff) == 0xf7
                        out.write(if (last) (if (take == 1) 0x5 else if (take == 2) 0x6 else 0x7) else 0x4)
                        for (k in 0 until 3) out.write(if (k < take) m[i + k].toInt() and 0xff else 0)
                        i += take
                    }
                } else if (b >= 0xf8) {
                    out.write(0xf); out.write(b); out.write(0); out.write(0)
                    i++
                } else if (b >= 0x80) {
                    var len = if ((b and 0xf0) == 0xc0 || (b and 0xf0) == 0xd0) 2 else 3
                    len = minOf(len, end - i)
                    out.write(b shr 4)
                    for (k in 0 until 3) out.write(if (k < len) m[i + k].toInt() and 0xff else 0)
                    i += len
                } else {
                    i++
                }
            }
            return out.toByteArray()
        }
    }
}
