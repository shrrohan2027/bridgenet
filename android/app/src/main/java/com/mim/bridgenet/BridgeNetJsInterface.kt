package com.mim.bridgenet

import android.webkit.JavascriptInterface
import org.json.JSONObject

/**
 * JavaScript bridge exposed to the WebView as `window.BridgeNetNative`.
 * Note: Kotlin uses `Boolean` (capital B), not Java's `boolean`.
 */
class BridgeNetJsInterface(private val engine: OfflineVoiceEngine) {

    /**
     * @param json JSON string, e.g.
     * `{"peerIp":"192.168.49.1","port":50005,"lowBitrate":true}`
     * (`lowBitrateMode` is also accepted.) Missing/blank peerIp defaults to
     * the Wi-Fi Direct group owner 192.168.49.1, port defaults to 50005.
     * @return JSON string: `{"aecEnabled":true,"nsEnabled":true}`
     */
    @JavascriptInterface
    fun startCall(json: String?): String {
        var peerIp = "192.168.49.1"
        var port = 50005
        var lowBitrate = false
        try {
            val obj = JSONObject(json ?: "{}")
            peerIp = obj.optString("peerIp", peerIp).ifBlank { "192.168.49.1" }
            port = obj.optInt("port", 50005)
            lowBitrate = obj.optBoolean("lowBitrate", obj.optBoolean("lowBitrateMode", false))
        } catch (e: Exception) {
            // Keep defaults on malformed JSON.
        }
        engine.peerIp = peerIp
        engine.port = port
        engine.lowBitrate = lowBitrate
        engine.startCall()
        return JSONObject()
            .put("aecEnabled", engine.aecEnabled)
            .put("nsEnabled", engine.nsEnabled)
            .toString()
    }

    @JavascriptInterface
    fun stopCall() {
        engine.endCall()
    }

    @JavascriptInterface
    fun setMuted(muted: Boolean) {
        engine.muted = muted
    }

    @JavascriptInterface
    fun setLowPowerMode(enabled: Boolean) {
        engine.lowPowerMode = enabled
    }

    @JavascriptInterface
    fun setAecEnabled(enabled: Boolean) {
        engine.aecEnabled = enabled
    }

    @JavascriptInterface
    fun setNsEnabled(enabled: Boolean) {
        engine.nsEnabled = enabled
    }

    @JavascriptInterface
    fun getAecEnabled(): Boolean = engine.aecEnabled

    @JavascriptInterface
    fun getNsEnabled(): Boolean = engine.nsEnabled

    @JavascriptInterface
    fun discover() {
        engine.discover()
    }
}
