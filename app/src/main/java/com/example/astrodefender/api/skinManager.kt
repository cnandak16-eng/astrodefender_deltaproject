package com.example.astrodefender.api

import android.graphics.Picture
import com.caverock.androidsvg.SVG
import java.net.URL

object SkinManager {
    suspend fun downloadSkin(url: String): Picture? {
        return try {

            android.util.Log.d(
                "SVG_DOWNLOAD",
                "Downloading $url"
            )

            val svgText = URL(url).readText()

            android.util.Log.d(
                "SVG_DOWNLOAD",
                svgText.take(200)
            )

            val svg = SVG.getFromString(svgText)

            svg.renderToPicture()

        } catch (e: Exception) {

            android.util.Log.e(
                "SVG_DOWNLOAD",
                "FAILED",
                e
            )

            null
        }
    }
}