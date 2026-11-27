package com.originb.inkwisenote2.config

import android.util.Log
import com.fasterxml.jackson.databind.ObjectMapper
import com.originb.inkwisenote2.BuildConfig
import java.io.InputStream
import java.io.InputStreamReader

class AppSecrets(var visionApi: VisionApi? = null) {

    class VisionApi(
        var visionApiKey: String? = null,
        var visionApiEndpoint: String? = null
    )

    val isAzureOcrEnabled: Boolean
        get() = !visionApi?.visionApiEndpoint.isNullOrBlank() &&
                !visionApi?.visionApiKey.isNullOrBlank()

    override fun toString(): String {
        return visionApi!!.visionApiKey + " | " + visionApi!!.visionApiEndpoint
    }

    companion object {
        private val om = ObjectMapper()

        fun loadFromEnv(): AppSecrets {
            val visionApi = VisionApi(BuildConfig.VISION_API_KEY, BuildConfig.VISION_API_ENDPOINT)
            return AppSecrets(visionApi)
        }

        fun loadFromInputStream(inputStream: InputStream): AppSecrets {
            try {
                val reader = InputStreamReader(inputStream, "UTF-8")
                val appSecrets: AppSecrets = om.readValue<AppSecrets>(reader, AppSecrets::class.java)
                reader.close()
                return appSecrets
            } catch (ex: Exception) {
                Log.e("AppSecrets", "Failed to load from the input stream", ex)
            }

            return AppSecrets(VisionApi())
        }
    }
}
