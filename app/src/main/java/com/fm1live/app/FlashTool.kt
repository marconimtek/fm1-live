package com.fm1live.app

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * Backup e ripristino dell'intera flash da 1 MB dell'FM-1, con la stessa logica di fm1-backup-restore (MIT):
 * l'FM-1 in modalita' bootloader si presenta come memoria USB (Mass Storage, Bulk-Only Transport) e risponde
 * ai comandi JieLi dentro i blocchi SCSI. I primi 16 KB (il bootloader) non vengono mai scritti.
 */
class FlashTool(private val um: UsbManager, private val device: UsbDevice) {

    class FlashException(msg: String) : IOException(msg)

    private val intf: UsbInterface
    private val epIn: UsbEndpoint
    private val epOut: UsbEndpoint
    private val conn: UsbDeviceConnection
    private var tag = 1
    private var failed = false

    init {
        intf = massStorageInterface(device) ?: throw FlashException("Interfaccia del bootloader non trovata")
        var i: UsbEndpoint? = null
        var o: UsbEndpoint? = null
        for (e in 0 until intf.endpointCount) {
            val ep = intf.getEndpoint(e)
            if (ep.type != UsbConstants.USB_ENDPOINT_XFER_BULK) continue
            if (ep.direction == UsbConstants.USB_DIR_IN) i = ep else o = ep
        }
        epIn = i ?: throw FlashException("Endpoint USB mancante")
        epOut = o ?: throw FlashException("Endpoint USB mancante")
        conn = um.openDevice(device) ?: throw FlashException("Impossibile aprire l'FM-1")
        if (!conn.claimInterface(intf, true)) {
            conn.close()
            throw FlashException("L'FM-1 e' usato da un'altra app")
        }
    }

    fun close() {
        try {
            conn.releaseInterface(intf)
        } catch (_: RuntimeException) {
        }
        conn.close()
    }

    // ------------------------------------------------------------ trasporto BOT (BotTransport.kt)

    private fun execute(cdb: ByteArray, inputLength: Int = 0, output: ByteArray = ByteArray(0)): ByteArray {
        if (failed) throw FlashException("Sessione USB non valida: scollega e ricollega l'FM-1")
        val t = tag
        tag = if (tag == -1) 1 else tag + 1
        val transferLength = if (output.isNotEmpty()) output.size else inputLength
        val cbw = ByteBuffer.allocate(31).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x43425355).putInt(t).putInt(transferLength)
            .put(if (inputLength > 0) 0x80.toByte() else 0).put(0).put(cdb.size.toByte()).put(cdb).array()
        try {
            exact(conn.bulkTransfer(epOut, cbw, cbw.size, 5000), cbw.size)
            if (output.isNotEmpty()) exact(conn.bulkTransfer(epOut, output, output.size, 5000), output.size)
            val input = ByteArray(inputLength)
            if (inputLength > 0) exact(conn.bulkTransfer(epIn, input, inputLength, 5000), inputLength)
            val csw = ByteArray(13)
            exact(conn.bulkTransfer(epIn, csw, 13, 5000), 13)
            val s = ByteBuffer.wrap(csw).order(ByteOrder.LITTLE_ENDIAN)
            if (s.int != 0x53425355 || s.int != t) throw FlashException("Risposta USB non valida")
            val residue = s.int
            val result = s.get().toInt() and 0xff
            if (residue != 0 || result != 0) throw FlashException("Comando rifiutato dall'FM-1")
            return input
        } catch (e: Exception) {
            failed = true
            conn.controlTransfer(0x21, 0xff, 0, intf.id, null, 0, 1000)
            conn.controlTransfer(0x02, 0x01, 0, epIn.address, null, 0, 1000)
            conn.controlTransfer(0x02, 0x01, 0, epOut.address, null, 0, 1000)
            throw if (e is IOException) e else FlashException(e.message ?: "Errore USB")
        }
    }

    private fun exact(actual: Int, expected: Int) {
        if (actual != expected) throw FlashException("Trasferimento USB interrotto ($actual/$expected)")
    }

    // ------------------------------------------------------------ comandi JieLi (Fm1Protocol.kt)

    /** Il prodotto riportato dal bootloader ("UBOOT1.00" = serve caricare il loader). */
    fun identify(): String {
        val d = execute(byteArrayOf(0x12, 0, 0, 0, 36, 0), 36)
        val family = String(d, 8, 8, Charsets.US_ASCII).trim()
        val product = String(d, 16, 16, Charsets.US_ASCII).trim()
        if (!family.equals("WL82", ignoreCase = true)) throw FlashException("Chip non supportato: $family")
        if (!product.startsWith("UBOOT") && !product.startsWith("UDISK") && !product.startsWith("DEVICE"))
            throw FlashException("L'FM-1 non e' in modalita' bootloader ($product)")
        return product
    }

    private fun descriptor(command: Int, args: ByteArray): ByteArray {
        val d = ByteArray(16) { 0xff.toByte() }
        d[0] = (command shr 8).toByte()
        d[1] = command.toByte()
        System.arraycopy(args, 0, d, 2, args.size)
        return d
    }

    private fun response(command: Int, args: ByteArray = ByteArray(0)): ByteArray {
        val d = execute(descriptor(command, args), 16)
        if ((d[0].toInt() and 0xff) != (command shr 8) || (d[1].toInt() and 0xff) != (command and 0xff))
            throw FlashException("Risposta inattesa dal bootloader")
        return d.copyOfRange(2, 16)
    }

    private fun addressLength(address: Long, length: Int): ByteArray =
        ByteBuffer.allocate(6).putInt(address.toInt()).putShort(length.toShort()).array()

    /** Controlla che la flash sia una NOR SPI da esattamente 1 MB (FlashInfo.requireFm1Nor). */
    fun checkFlash() {
        val d = response(0xfc0a)
        val type = d[0].toInt() and 0xff
        val id = ByteBuffer.wrap(d, 2, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xffffffffL
        val manufacturer = ((id shr 16) and 0xff).toInt()
        val memoryType = ((id shr 8) and 0xff).toInt()
        val density = (id and 0xff).toInt()
        val nor = type == 0x03 || type == 0x16
        if (!nor || id !in 1..0xffffff || manufacturer == 0 || manufacturer == 0xff ||
            memoryType == 0 || memoryType == 0xff || density != 20
        ) throw FlashException("Flash non riconosciuta: non procedo")
    }

    fun readFlash(address: Long, length: Int): ByteArray =
        execute(descriptor(0xfd05, addressLength(address, length)), length)

    private fun eraseSector(address: Long) {
        require(address >= PROTECTED_SIZE && address <= FLASH_SIZE - SECTOR_SIZE && address % SECTOR_SIZE == 0L)
        response(0xfb01, ByteBuffer.allocate(4).putInt(address.toInt()).array())
    }

    private fun writePage(address: Long, bytes: ByteArray) {
        require(bytes.size == PAGE_SIZE && address >= PROTECTED_SIZE && address <= FLASH_SIZE - PAGE_SIZE)
        val crc = crc16(bytes)
        val args = addressLength(address, bytes.size) + byteArrayOf(0, crc.toByte(), (crc shr 8).toByte())
        execute(descriptor(0xfb04, args), output = bytes)
    }

    /** Carica nella RAM il loader WL82 (wl82loader.bin, gia' codificato) a blocchi da 512 byte. */
    fun uploadLoader(bytes: ByteArray) {
        var offset = 0
        while (offset < bytes.size) {
            val block = bytes.copyOfRange(offset, minOf(offset + 512, bytes.size))
            val crc = crc16(block)
            val args = addressLength(LOADER_ADDRESS + offset, block.size) + byteArrayOf(0, crc.toByte(), (crc shr 8).toByte())
            execute(descriptor(0xfb06, args), output = block)
            offset += block.size
        }
    }

    /** Avvia il loader: l'FM-1 si scollega e si ricollega via USB. */
    fun startLoader() {
        try {
            response(0xfb08, ByteBuffer.allocate(6).putInt(LOADER_ADDRESS.toInt()).putShort(1).array())
        } catch (_: IOException) {
            // il salto puo' staccare l'USB prima della risposta (come nell'app originale)
        }
    }

    /** Esce dal bootloader e riavvia il firmware. */
    fun runApp() {
        try {
            response(0xfc0c, byteArrayOf(0, 0, 0, 1))
        } catch (_: IOException) {
        }
    }

    // ------------------------------------------------------------ backup e ripristino

    /** Legge tutta la flash due volte e restituisce i dati solo se le due letture coincidono. */
    fun backup(progress: (Int) -> Unit): ByteArray {
        val first = ByteArray(FLASH_SIZE)
        val h1 = MessageDigest.getInstance("SHA-256")
        val h2 = MessageDigest.getInstance("SHA-256")
        var a = 0
        while (a < FLASH_SIZE) {
            val b = readFlash(a.toLong(), 256)
            System.arraycopy(b, 0, first, a, 256)
            h1.update(b)
            a += 256
            progress(a * 50 / FLASH_SIZE)
        }
        a = 0
        while (a < FLASH_SIZE) {
            h2.update(readFlash(a.toLong(), 256))
            a += 256
            progress(50 + a * 50 / FLASH_SIZE)
        }
        if (!MessageDigest.isEqual(h1.digest(), h2.digest())) throw FlashException("Le due letture non coincidono: riprova")
        return first
    }

    /** Riscrive la flash (tranne i primi 16 KB), solo i settori diversi, poi rilegge e verifica tutto. */
    fun restore(image: ByteArray, progress: (Int) -> Unit) {
        if (image.size != FLASH_SIZE) throw FlashException("Il file deve essere di esattamente 1 MB")
        var sector = PROTECTED_SIZE
        while (sector < FLASH_SIZE) {
            var same = true
            var p = sector
            while (p < sector + SECTOR_SIZE) {
                if (!pageMatches(readFlash(p.toLong(), PAGE_SIZE), image, p)) {
                    same = false; break
                }
                p += PAGE_SIZE
            }
            if (!same) {
                eraseSector(sector.toLong())
                p = sector
                while (p < sector + SECTOR_SIZE) {
                    if (!isErased(image, p)) writePage(p.toLong(), image.copyOfRange(p, p + PAGE_SIZE))
                    p += PAGE_SIZE
                }
            }
            sector += SECTOR_SIZE
            progress((sector - PROTECTED_SIZE) * 70 / WRITABLE)
        }
        var a = PROTECTED_SIZE
        while (a < FLASH_SIZE) {
            if (!pageMatches(readFlash(a.toLong(), PAGE_SIZE), image, a))
                throw FlashException("Verifica fallita a 0x%06X: ripeti il ripristino".format(a))
            a += PAGE_SIZE
            progress(70 + (a - PROTECTED_SIZE) * 30 / WRITABLE)
        }
    }

    private fun pageMatches(actual: ByteArray, expected: ByteArray, at: Int): Boolean {
        if (actual.size != PAGE_SIZE) return false
        for (i in 0 until PAGE_SIZE) if (actual[i] != expected[at + i]) return false
        return true
    }

    private fun isErased(image: ByteArray, at: Int): Boolean {
        for (i in 0 until PAGE_SIZE) if (image[at + i] != 0xff.toByte()) return false
        return true
    }

    companion object {
        const val FLASH_SIZE = 0x100000
        const val PROTECTED_SIZE = 0x4000
        const val SECTOR_SIZE = 4096
        const val PAGE_SIZE = 256
        const val WRITABLE = FLASH_SIZE - PROTECTED_SIZE
        private const val LOADER_ADDRESS = 0x1c02000L
        const val LOADER_ASSET = "wl82loader.bin"

        /** L'FM-1 in modalita' bootloader: vendor JieLi 0x4C4A con un'interfaccia Mass Storage (SCSI, BOT). */
        fun massStorageInterface(d: UsbDevice): UsbInterface? {
            if (d.vendorId != 0x4c4a) return null
            for (i in 0 until d.interfaceCount) {
                val f = d.getInterface(i)
                if (f.interfaceClass == 0x08 && f.interfaceSubclass == 0x06 && f.interfaceProtocol == 0x50) return f
            }
            return null
        }

        fun findBootloader(um: UsbManager): UsbDevice? =
            um.deviceList.values.firstOrNull { massStorageInterface(it) != null }

        /** CRC-16/XMODEM (polinomio 0x1021). */
        fun crc16(bytes: ByteArray): Int {
            var crc = 0
            for (b in bytes) {
                crc = crc xor ((b.toInt() and 0xff) shl 8)
                repeat(8) {
                    crc = ((crc shl 1) xor (if (crc and 0x8000 != 0) 0x1021 else 0)) and 0xffff
                }
            }
            return crc
        }
    }
}
