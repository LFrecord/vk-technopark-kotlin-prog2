package com.example.myapplication

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class Photo(val url: String, val width: Int, val height: Int)

private const val PAGE_SIZE = 20
private const val IMAGE_WIDTH = 600
private const val TIMEOUT_MS = 15_000

/** Загружает страницу с сервера и кеширует её в файл. Если сети нет - берёт из кеша. */
class PhotosRepository(private val context: Context) {

    suspend fun getPage(page: Int): List<Photo> = withContext(Dispatchers.IO) {
        val cacheFile = File(context.cacheDir, "page_$page.json")
        val json = try {
            download(page).also { cacheFile.writeText(it) }
        } catch (e: Exception) {
            if (cacheFile.exists()) cacheFile.readText() else throw e
        }
        parse(json)
    }

    private fun download(page: Int): String {
        val url = URL(context.getString(R.string.api_url, page, PAGE_SIZE))
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            // Без User-Agent Cloudflare часто отвечает 403/404
            setRequestProperty("User-Agent", "MyApplication/1.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                throw IllegalStateException("HTTP $code")
            }
            return stream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(json: String): List<Photo> {
        val array = JSONArray(json)
        return List(array.length()) { i ->
            val item = array.getJSONObject(i)
            val width = item.getInt("width")
            val height = item.getInt("height")
            val url = context.getString(
                R.string.image_url,
                item.getString("id"),
                IMAGE_WIDTH,
                (IMAGE_WIDTH * height / width).coerceAtLeast(1)
            )
            Photo(url, width, height)
        }
    }
}
