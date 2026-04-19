package com.wordpress.swiateklukasz.gk2.domain.repository

import android.content.Context
import android.net.Uri
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.PointEntity
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.Locale
import java.util.UUID

class FileImportService(private val pointDao: PointDao) {

    /**
     * Importuje punkty z formatu GeoJSON.
     * x = latitude, y = longitude.
     */
    suspend fun importGeoJson(
        uri: Uri,
        context: Context,
        projectId: Long
    ): Int = withContext(Dispatchers.IO) {
        val pointsToInsert = mutableListOf<PointEntity>()
        try {
            val content = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader().use { it.readText() }
            } ?: return@withContext 0

            val jsonObject = JSONObject(content)
            val features = jsonObject.optJSONArray("features") ?: return@withContext 0

            for (i in 0 until features.length()) {
                val feature = features.getJSONObject(i)
                val geometry = feature.optJSONObject("geometry") ?: continue
                val type = geometry.optString("type")
                
                if (type == "Point") {
                    val coordinates = geometry.getJSONArray("coordinates")
                    // GeoJSON: [lon, lat] -> y = lon, x = lat
                    val lon = coordinates.getDouble(0)
                    val lat = coordinates.getDouble(1)
                    val alt = coordinates.optDouble(2, 0.0)

                    val properties = feature.optJSONObject("properties")
                    val name = properties?.optString("name") ?: "P_$i"

                    pointsToInsert.add(
                        PointEntity(
                            id = UUID.randomUUID().toString(),
                            projectId = projectId,
                            name = name,
                            x = lat, // x = lat
                            y = lon, // y = lon
                            z = alt
                        )
                    )
                }
            }

            if (pointsToInsert.isNotEmpty()) {
                pointDao.insertPoints(pointsToInsert)
            }
            pointsToInsert.size
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    /**
     * Importuje punkty z pliku tekstowego wybranego przez Uri.
     * Obsługuje format: Nazwa X Y [Z] rozdzielone spacją, tabulatorem, przecinkiem lub średnikiem.
     *
     * @return Liczba pomyślnie zaimportowanych punktów.
     */
    suspend fun importPointsFromText(
        uri: Uri,
        context: Context,
        projectId: Long
    ): Int = withContext(Dispatchers.IO) {
        val pointsToInsert = mutableListOf<PointEntity>()
        val regex = Regex("[,;\\s\\t]+")

        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val currentLine = line?.trim() ?: continue
                        if (currentLine.isEmpty()) continue

                        val tokens = currentLine.split(regex)
                        if (tokens.size < 3) continue

                        val name = tokens[0]
                        val x = tokens[1].toDoubleOrNull()
                        val y = tokens[2].toDoubleOrNull()
                        val z = tokens.getOrNull(3)?.toDoubleOrNull() ?: 0.0

                        if (x != null && y != null) {
                            pointsToInsert.add(
                                PointEntity(
                                    id = UUID.randomUUID().toString(),
                                    projectId = projectId,
                                    name = name,
                                    x = x,
                                    y = y,
                                    z = z
                                )
                            )
                        }
                    }
                }
            }

            if (pointsToInsert.isNotEmpty()) {
                pointDao.insertPoints(pointsToInsert)
            }
            pointsToInsert.size
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    /**
     * Eksportuje listę punktów do pliku tekstowego pod wskazanym Uri.
     * Format: Nazwa \t X \t Y \t Z (z Locale.US i precyzją 3 miejsc po przecinku).
     */
    suspend fun exportPointsToText(
        uri: Uri,
        context: Context,
        points: List<GeoPoint>
    ) = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                BufferedWriter(OutputStreamWriter(outputStream)).use { writer ->
                    points.forEach { point ->
                        val line = String.format(
                            Locale.US,
                            "%s\t%.3f\t%.3f\t%.3f",
                            point.name,
                            point.x,
                            point.y,
                            point.z
                        )
                        writer.write(line)
                        writer.newLine()
                    }
                    writer.flush()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
