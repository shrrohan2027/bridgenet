package com.mim.bridgenet
import android.content.Context
import android.media.*
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.net.wifi.p2p.WifiP2pManager
import android.util.Log
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import java.net.*
import kotlin.concurrent.thread
/** Offline Wi-Fi Direct voice: WifiP2pManager + UDP 16kHz PCM + AEC/NS. */
class OfflineVoiceEngine(private val ctx: Context) {
    @Volatile var aecEnabled = true
    @Volatile var nsEnabled = true
    @Volatile var muted = false
    @Volatile var lowPowerMode = false
    @Volatile var lowBitrate = false
    @Volatile var port = 50005
    @Volatile private var running = false
    private var socket: DatagramSocket? = null
    @Volatile var peerIp: String? = null
    val p2p: WifiP2pManager? = ctx.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private val channel by lazy { p2p?.initialize(ctx, ctx.mainLooper, null) }
    fun discover() {
        val perm = if (android.os.Build.VERSION.SDK_INT >= 33) Manifest.permission.NEARBY_WIFI_DEVICES else Manifest.permission.ACCESS_FINE_LOCATION
        if (ContextCompat.checkSelfPermission(ctx, perm) != PackageManager.PERMISSION_GRANTED) {
            Log.w("BridgeNet", "discover: permission missing"); return
        }
        try { p2p?.discoverPeers(channel, null) } catch (e: SecurityException) { Log.w("BridgeNet", "discover denied", e) }
    }
    fun startCall() {
        if (running) return
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Log.w("BridgeNet", "startCall: mic permission missing"); return
        }
        running = true
        thread {
          try {
            val rate = 16000
            val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val rec = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 640))
            val aec = if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(rec.audioSessionId) else null
            val ns = if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(rec.audioSessionId) else null
            aec?.enabled = aecEnabled; ns?.enabled = nsEnabled
            Log.i("BridgeNet", "aecEnabled=$aecEnabled aecAvailable=${aec != null} nsEnabled=$nsEnabled nsAvailable=${ns != null}")
            val track = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(maxOf(min, 640)).build()
            socket = DatagramSocket(port).apply { broadcast = true; soTimeout = 500 }
            rec.startRecording(); track.play()
            thread { val buf = ByteArray(640); while (running) { try { val pkt = DatagramPacket(buf, buf.size); socket?.receive(pkt); if (pkt.address.isLoopbackAddress) continue; peerIp = pkt.address.hostAddress; if (pkt.length > 4) track.write(buf, 0, pkt.length) } catch (e: Exception) {} } }
            val buf = ByteArray(640)
            while (running) {
                val n = rec.read(buf, 0, buf.size)
                if (n <= 0) { Thread.sleep(20); continue }
                if (n > 0 && !muted) {
                    val dest = peerIp ?: "192.168.49.255"
                    try { socket?.send(DatagramPacket(buf, n, InetAddress.getByName(dest), port)) } catch (e: Exception) {}
                }
                if (lowPowerMode || lowBitrate) Thread.sleep(20)
            }
            rec.stop(); rec.release(); track.stop(); track.release(); aec?.release(); ns?.release(); socket?.close()
          } catch (e: Exception) { Log.e("BridgeNet", "call failed", e) }
          finally { running = false; try { socket?.close() } catch (e: Exception) {}; socket = null }
        }
    }
    fun endCall() { running = false; try { socket?.close() } catch (e: Exception) {} }
}
