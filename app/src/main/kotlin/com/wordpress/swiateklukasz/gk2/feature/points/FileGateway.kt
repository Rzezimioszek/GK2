package com.wordpress.swiateklukasz.gk2.feature.points

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import javax.inject.Inject
import javax.inject.Singleton

/** Odczyt i zapis plików wskazanych przez użytkownika (Storage Access Framework) oraz pliki do udostępnienia. */
@Singleton
class FileGateway @Inject constructor(@ApplicationContext private val context: Context) {

    suspend fun readText(uri: Uri): String = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Nie można otworzyć pliku")
        decode(bytes)
    }

    suspend fun writeText(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            ?: error("Nie można zapisać pliku")
    }

    suspend fun writeBytes(uri: Uri, bytes: ByteArray) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
            ?: error("Nie można zapisać pliku")
    }

    /** Zapisuje tekst w pamięci podręcznej i zwraca adres content:// do udostępnienia innym aplikacjom. */
    suspend fun shareableFile(fileName: String, text: String): Uri = shareableFile(fileName, text.toByteArray(Charsets.UTF_8))

    suspend fun shareableFile(fileName: String, bytes: ByteArray): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // tylko ostatni eksport
        val file = File(dir, fileName).apply { writeBytes(bytes) }
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }

    companion object {
        private val windows1250: Charset = Charset.forName("windows-1250")

        /** UTF-8, a gdy bajty nie są poprawnym UTF-8 — Windows-1250 (polskie programy geodezyjne). */
        fun decode(bytes: ByteArray): String = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: CharacterCodingException) {
            String(bytes, windows1250)
        }
    }
}
