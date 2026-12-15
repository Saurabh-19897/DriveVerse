package com.driveverse.app.core.data.vehicle

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.Build
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.CRC32
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** All file operations run under one lock with metadata and lifecycle operations on the IO dispatcher. */
@Singleton
class VehicleDocumentFiles @Inject constructor(@ApplicationContext private val context: Context) {
    private val mutex = Mutex()
    suspend fun <T> locked(block: suspend () -> T): T = mutex.withLock { block() }

    private fun ownerDirectory(uid: String): File {
        require(uid.isNotBlank())
        val hash = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        return safeChild(safeChild(context.filesDir, "vehicle_documents"), hash)
    }

    private fun uuid(value: String): String {
        require(runCatching { UUID.fromString(value).toString() }.getOrNull() == value)
        return value
    }

    private fun safeChild(parent: File, name: String): File {
        require(name.isNotEmpty() && name != "." && name != ".." && '/' !in name && '\\' !in name)
        val base = parent.canonicalFile
        val child = File(base, name)
        require(child.canonicalFile.parentFile == base && !Files.isSymbolicLink(child.toPath()))
        return child
    }

    private fun vehicleDirectory(uid: String, vehicleId: String) = safeChild(ownerDirectory(uid), uuid(vehicleId))
    private fun file(uid: String, vehicleId: String, id: String) =
        safeChild(vehicleDirectory(uid, vehicleId), "${uuid(id)}.bin")

    data class Imported(val name: String, val mime: String, val size: Long)

    fun import(uid: String, vehicleId: String, id: String, uri: Uri): Imported {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.lowercase() ?: throw InvalidDocument()
        if (mime !in SUPPORTED) throw InvalidDocument()
        val name = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()?.filter { !it.isISOControl() && it != '/' && it != '\\' }?.trim()?.take(120)
            ?.takeIf { it.isNotBlank() } ?: "Vehicle document"
        val dir = vehicleDirectory(uid, vehicleId)
        if (!dir.mkdirs() && !dir.isDirectory) throw IOException("Storage unavailable")
        val target = file(uid, vehicleId, id)
        val temp = safeChild(dir, "$id.tmp")
        try {
            var size = 0L
            val input = resolver.openInputStream(uri) ?: throw InvalidDocument()
            input.use { source ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        if (count == 0) continue
                        size += count
                        if (size > MAX_BYTES) throw InvalidDocument()
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            if (size == 0L || !validate(temp, mime)) throw InvalidDocument()
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
            return Imported(name, mime, size)
        } finally {
            if (temp.exists() && !temp.delete()) throw IOException("Temporary cleanup pending")
        }
    }

    private fun validate(file: File, mime: String): Boolean = try {
        val header = file.inputStream().use { input -> ByteArray(8).also { if (input.read(it) != 8) throw InvalidDocument() } }
        when (mime) {
            "application/pdf" -> {
                if (!header.copyOfRange(0, 5).contentEquals("%PDF-".toByteArray())) false
                else {
                    val tail = RandomAccessFile(file, "r").use { f ->
                        val bytes = ByteArray(minOf(f.length(), 1024).toInt())
                        f.seek(f.length() - bytes.size); f.readFully(bytes); String(bytes, Charsets.US_ASCII)
                    }
                    tail.contains("%%EOF") && ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                        PdfRenderer(fd).use { it.pageCount > 0 }
                    }
                }
            }
            "image/jpeg" -> {
                val end = RandomAccessFile(file, "r").use { f ->
                    if (f.length() < 4) false else { f.seek(f.length() - 2); f.readUnsignedByte() == 255 && f.readUnsignedByte() == 217 }
                }
                header[0] == 0xff.toByte() && header[1] == 0xd8.toByte() && header[2] == 0xff.toByte() &&
                    end && decodeImage(file)?.also { it.recycle() } != null
            }
            "image/png" -> header.contentEquals(PNG_SIGNATURE) && validPngChunks(file) && decodeImage(file)?.also { it.recycle() } != null
            else -> false
        }
    } catch (_: Exception) { false }

    private fun validPngChunks(file: File): Boolean = DataInputStream(file.inputStream().buffered()).use { input ->
        input.readLong()
        var first = true
        var data = false
        while (true) {
            val length = input.readInt()
            if (length < 0 || length > MAX_BYTES) return false
            val type = ByteArray(4).also(input::readFully)
            val label = String(type, Charsets.US_ASCII)
            if (first && (label != "IHDR" || length != 13)) return false
            first = false
            if (label == "IDAT") data = true
            val crc = CRC32().apply { update(type) }
            val buffer = ByteArray(8192)
            var remaining = length
            while (remaining > 0) {
                val n = minOf(remaining, buffer.size)
                input.readFully(buffer, 0, n); crc.update(buffer, 0, n); remaining -= n
            }
            if (crc.value != (input.readInt().toLong() and 0xffffffffL)) return false
            if (label == "IEND") return data && length == 0 && input.read() == -1
        }
        @Suppress("UNREACHABLE_CODE")
        false
    }

    private fun decodeImage(file: File): Bitmap? {
        if (Build.VERSION.SDK_INT < 28) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
            return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val size = info.size
            val longest = maxOf(size.width, size.height)
            if (longest > 2048) {
                val ratio = 2048.0 / longest
                decoder.setTargetSize(maxOf(1, (size.width * ratio).toInt()), maxOf(1, (size.height * ratio).toInt()))
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setOnPartialImageListener { false }
        }
    }

    fun render(uid: String, vehicleId: String, id: String, mime: String, page: Int): Pair<Bitmap, Int>? {
        val source = file(uid, vehicleId, id)
        if (!source.isFile) return null
        if (mime != "application/pdf") return decodeImage(source)?.let { it to 1 }
        return ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { pdf ->
                if (page !in 0 until pdf.pageCount) return null
                pdf.openPage(page).use { p ->
                    val scale = minOf(2.0, 2048.0 / maxOf(p.width, p.height))
                    val bitmap = Bitmap.createBitmap(maxOf(1, (p.width * scale).toInt()), maxOf(1, (p.height * scale).toInt()), Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    p.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap to pdf.pageCount
                }
            }
        }
    }

    fun delete(uid: String, vehicleId: String, id: String) = remove(file(uid, vehicleId, id))
    fun deleteVehicle(uid: String, vehicleId: String) = removeTree(vehicleDirectory(uid, vehicleId))
    fun deleteOwner(uid: String) = removeTree(ownerDirectory(uid))

    fun reconcile(uid: String, retained: Set<Pair<String, String>>) {
        val root = ownerDirectory(uid)
        if (!root.exists()) return
        val dirs = root.listFiles() ?: throw IOException("Storage unavailable")
        for (dir in dirs) {
            if (Files.isSymbolicLink(dir.toPath()) || runCatching { uuid(dir.name) }.isFailure || !dir.isDirectory) {
                remove(dir); continue
            }
            val safeDir = vehicleDirectory(uid, dir.name)
            val children = safeDir.listFiles() ?: throw IOException("Storage unavailable")
            for (child in children) {
                val id = child.name.removeSuffix(".bin")
                if (child.name != "$id.bin" || (dir.name to id) !in retained || Files.isSymbolicLink(child.toPath())) remove(child)
            }
        }
    }

    private fun remove(file: File) {
        if (file.exists() && !file.delete()) throw IOException("File cleanup pending")
    }
    private fun removeTree(dir: File) {
        if (!dir.exists()) return
        if (Files.isSymbolicLink(dir.toPath())) throw IOException("Unsafe storage")
        if (dir.isDirectory) (dir.listFiles() ?: throw IOException("Storage unavailable")).forEach(::removeTree)
        remove(dir)
    }

    class InvalidDocument : IOException("Unsupported or invalid document")
    companion object {
        const val MAX_BYTES = 10_000_000L
        private val SUPPORTED = setOf("application/pdf", "image/jpeg", "image/png")
        private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
    }
}
