package com.example.youtube

import java.net.URI

/**
 * Official YouTube IFrame embed only (youtube-nocookie.com/embed/ID) driven through the documented IFrame Player API.
 * No download, no stream extraction. Embedding can be disabled per video by the uploader; the player then reports error
 * 101 or 150 and the UI falls back to "Auf YouTube öffnen".
 */
object YouTubeEmbed {
    private val ID = Regex("[A-Za-z0-9_-]{11}")

    fun isValidId(id: String?): Boolean = id != null && ID.matches(id)

    fun embedUrl(videoId: String): String = "https://www.youtube-nocookie.com/embed/$videoId"
    fun watchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

    /** Video id from a youtube.com watch/shorts/embed or youtu.be URL, or null. */
    fun videoIdOf(raw: String?): String? {
        val uri = runCatching { URI((raw ?: return null).trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", true)) return null
        val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
        val path = uri.path.orEmpty()
        val id = when (host) {
            "youtu.be" -> path.removePrefix("/")
            "youtube.com", "youtube-nocookie.com" -> when {
                path == "/watch" -> uri.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("v=") }?.removePrefix("v=")
                path.startsWith("/embed/") -> path.removePrefix("/embed/")
                path.startsWith("/shorts/") -> path.removePrefix("/shorts/")
                else -> null
            }
            else -> null
        }
        return id?.takeIf(::isValidId)
    }

    /** What the IFrame API's onError code means for the learner. */
    enum class PlayerError(val reasonDe: String) {
        EMBEDDING_DISABLED("Der Kanal erlaubt dieses Video nicht in fremden Apps, oder YouTube verlangt hier eine Anmeldung."),
        UNAVAILABLE("Das Video ist nicht mehr verfügbar."),
        PLAYER_FAILED("Der YouTube-Player meldet einen Fehler.");

        /** True when only "Auf YouTube öffnen" remains. */
        val opensOnYouTube: Boolean get() = this != PLAYER_FAILED
    }

    fun errorFor(code: Int): PlayerError = when (code) {
        101, 150 -> PlayerError.EMBEDDING_DISABLED
        100 -> PlayerError.UNAVAILABLE
        else -> PlayerError.PLAYER_FAILED
    }

    /** Page for WebView.loadDataWithBaseURL(BASE_URL, ...). The bridge object is named `SonareYT`. */
    const val BASE_URL = "https://www.youtube-nocookie.com"

    fun playerHtml(videoId: String): String {
        require(isValidId(videoId)) { "invalid video id" }
        return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;background:#000}#w{position:relative;width:100%;padding-top:56.25%}#p{position:absolute;top:0;left:0;width:100%;height:100%;border:0}</style></head>
<body><div id="w"><div id="p"></div></div><script src="https://www.youtube.com/iframe_api"></script><script>
var player,timer;
function onYouTubeIframeAPIReady(){player=new YT.Player('p',{width:'100%',height:'100%',host:'https://www.youtube-nocookie.com',videoId:'$videoId',
playerVars:{playsinline:1,rel:0,fs:0,modestbranding:1,cc_load_policy:0,origin:'$BASE_URL'},
events:{onReady:function(){SonareYT.onReady();timer=setInterval(function(){try{SonareYT.onTime(player.getCurrentTime())}catch(e){}},250)},
onStateChange:function(e){SonareYT.onState(e.data)},onError:function(e){SonareYT.onError(e.data)}}})}
function diag(){try{var f=document.querySelector('iframe');var r=f?f.getBoundingClientRect():null;var vd=player.getVideoData()||{};SonareYT.onDiag(JSON.stringify({st:player.getPlayerState(),dur:player.getDuration(),t:player.getCurrentTime(),buf:player.getVideoLoadedFraction(),vid:vd.video_id,err:vd.errorCode,iframe:f?(Math.round(r.width)+'x'+Math.round(r.height)):'none'}))}catch(e){try{SonareYT.onDiag('diag-exception '+e)}catch(e2){}}}
setInterval(diag,3000);
function seekTo(s){if(player)player.seekTo(s,true)}
function setRate(r){if(player)player.setPlaybackRate(r)}
</script></body></html>"""
    }
}
