package ir.radindev.videolinkwatcher

import android.net.Uri
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import java.util.Locale

enum class LinkType(@StringRes val labelRes: Int, @ColorRes val colorRes: Int) {
    DIRECT(R.string.type_direct, R.color.vlw_type_direct),
    HLS(R.string.type_hls, R.color.vlw_type_stream),
    DASH(R.string.type_dash, R.color.vlw_type_stream),
    BLOB(R.string.type_blob, R.color.vlw_type_blob)
}

data class VideoLink(
    val url: String,
    val type: LinkType,
    val source: String,
    val time: String
) {
    val host: String
        get() = Uri.parse(url).host ?: ""

    val fileName: String
        get() {
            val last = Uri.parse(url).lastPathSegment
            return if (last.isNullOrBlank()) url else last
        }
}

object LinkClassifier {
    fun classify(url: String): LinkType {
        val u = url.lowercase(Locale.ROOT)
        return when {
            u.startsWith("blob:") -> LinkType.BLOB
            u.contains(".m3u8") -> LinkType.HLS
            u.contains(".mpd") -> LinkType.DASH
            else -> LinkType.DIRECT
        }
    }
}
