package com.shilapi.xcertplay.kitkat

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.graphics.Color
import android.net.VpnService
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import com.shilapi.xcertplay.airplay.AirPlayConfig
import com.shilapi.xcertplay.airplay.AirPlayDisplayConfig
import com.shilapi.xcertplay.airplay.AirPlayIdentity
import com.shilapi.xcertplay.airplay.AirPlaySession
import com.shilapi.xcertplay.airplay.AirPlaySessionListener
import com.shilapi.xcertplay.airplay.CarPlayMediaEngine
import com.shilapi.xcertplay.airplay.PairingStore
import com.shilapi.xcertplay.media.AndroidMediaSink
import com.shilapi.xcertplay.media.CarPlayTouchMapper
import com.shilapi.xcertplay.orchestration.CarPlayController
import com.shilapi.xcertplay.orchestration.CarPlayRuntimeConfig
import com.shilapi.xcertplay.orchestration.CarPlayStatus
import com.shilapi.xcertplay.orchestration.CarPlayTransport
import com.shilapi.xcertplay.orchestration.ManualHotspotBand
import com.shilapi.xcertplay.orchestration.MfiTarget
import com.shilapi.xcertplay.orchestration.WirelessHotspotMode
import com.shilapi.xcertplay.transport.Iap2IdentificationConfig
import java.io.File
import java.io.IOException

/**
 * Wireless CarPlay host for Android 4.4.2. The car's own hotspot and a paired iPhone's
 * Bluetooth carry the session. This screen uses the stream-type audio path and the APIs
 * that exist on API 19.
 */
class KitKatCarPlayActivity : Activity() {
    private lateinit var statusView: TextView
    private var sink: AndroidMediaSink? = null
    private var controller: CarPlayController? = null
    private var prepareThread: Thread? = null
    private var vpnGranted = false
    private var surfaceReady = false

    @Volatile
    private var closed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val root = FrameLayout(this)
        val video = SurfaceView(this)
        statusView = TextView(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(0x99000000.toInt())
            textSize = 18f
            setPadding(24, 24, 24, 24)
            text = "正在准备无线 CarPlay"
        }
        root.addView(video, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        ))
        root.addView(statusView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP,
        ))
        video.setOnTouchListener { view, event ->
            onTouch(view, event)
            true
        }
        video.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                surfaceReady = true
                sink?.setSurface(MAIN_SCREEN, holder.surface)
                maybeStart(video)
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                sink?.setSurface(MAIN_SCREEN, holder.surface)
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                surfaceReady = false
            }
        })
        val prepare = VpnService.prepare(this)
        if (prepare == null) {
            vpnGranted = true
        } else {
            statusView.text = "需要允许 VPN，车机才能和 iPhone 建立网络"
        }
        setContentView(root)
        if (prepare != null) startActivityForResult(prepare, VPN_REQUEST)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != VPN_REQUEST) return
        vpnGranted = resultCode == RESULT_OK
        if (!vpnGranted) {
            statusView.text = "没有允许 VPN，无线连接停在这里"
            return
        }
        val video = (statusView.parent as FrameLayout).getChildAt(0) as SurfaceView
        maybeStart(video)
    }

    override fun onDestroy() {
        closed = true
        prepareThread?.interrupt()
        prepareThread = null
        controller?.close()
        controller = null
        sink?.close()
        sink = null
        super.onDestroy()
    }

    private fun maybeStart(video: SurfaceView) {
        if (!vpnGranted || !surfaceReady || prepareThread != null || controller != null) return
        val width = video.width.coerceAtLeast(800)
        val height = video.height.coerceAtLeast(480)
        statusView.text = "正在准备无线 CarPlay"
        val thread = Thread({
            try {
                val credentials = KitKatCarHotspot.prepare(applicationContext, ::postStatus)
                if (!prepareAlive()) return@Thread
                ensureBluetooth()
                if (!prepareAlive()) return@Thread
                runOnUiThread {
                    if (closed || controller != null) return@runOnUiThread
                    try {
                        startSession(video, width, height, credentials)
                    } catch (error: Exception) {
                        statusView.text = friendlyFailure(error.message ?: "无线连接没有启动")
                    }
                }
            } catch (_: InterruptedException) {
                // The screen closed while the hotspot or Bluetooth was coming up.
            } catch (error: Exception) {
                if (!prepareAlive()) return@Thread
                postStatus(friendlyFailure(error.message ?: "无线准备失败"))
            }
        }, "kitkat-wireless-prepare")
        thread.isDaemon = true
        prepareThread = thread
        thread.start()
    }

    private fun startSession(
        video: SurfaceView,
        width: Int,
        height: Int,
        credentials: KitKatCarHotspot.Credentials,
    ) {
        val identity = KitKatIdentity.load(this)
        val mac = identity.publicKey.copyOfRange(0, 6)
        mac[0] = (mac[0].toInt() and 0xfe).toByte()
        val macText = mac.joinToString(":") { "%02x".format(it.toInt() and 0xff) }
        val sink = AndroidMediaSink(
            surface = video.holder.surface,
            videoWidth = width,
            videoHeight = height,
            context = this,
            onAudioDiagnostic = { line -> runOnUiThread { statusView.text = line } },
        )
        this.sink = sink
        val media = CarPlayMediaEngine(sink = sink, microphoneEnabled = false)
        val config = CarPlayRuntimeConfig(
            mfiTarget = MfiTarget.LOCAL,
            identification = Iap2IdentificationConfig(
                name = "DiPlay",
                modelIdentifier = "EmgrandGL",
                manufacturer = "DiPlay",
                serialNumber = "DIPLAY-" + macText.replace(":", ""),
                firmwareVersion = VERSION,
                hardwareVersion = "4.4.2",
                carPlayUsbInterfaceNumber = 3,
            ),
            label = "DiPlay",
            hostName = "diplay-" + macText.replace(":", ""),
            hostMac = mac,
            transport = CarPlayTransport.WIRELESS,
            wirelessHotspotMode = WirelessHotspotMode.MANUAL,
            manualHotspotSsid = credentials.ssid,
            manualHotspotPassphrase = credentials.passphrase,
            manualHotspotBand = ManualHotspotBand.AUTO,
            manualHotspotChannel = 0,
            manualHotspotSecurity = credentials.security,
            locationReportingEnabled = false,
        )
        val airPlay = AirPlayConfig(
            deviceName = "DiPlay",
            deviceId = macText,
            btMac = macText,
            sourceVersion = VERSION,
            main = AirPlayDisplayConfig(
                widthPixels = width,
                heightPixels = height,
                widthPhysicalMm = 217,
                heightPhysicalMm = 136,
                fps = 30,
            ),
            hevc = false,
            microphone = false,
        )
        val next = CarPlayController(
            context = this,
            config = config,
            airPlayConfig = airPlay,
            identity = identity,
            pairings = PairingStore(),
            listener = object : AirPlaySessionListener {
                override fun onSessionActive(session: AirPlaySession) {
                    runOnUiThread { statusView.text = "CarPlay 已连接" }
                }

                override fun onSessionEnded(session: AirPlaySession) {
                    runOnUiThread { statusView.text = "CarPlay 已断开" }
                }

                override fun onTransportError(message: String) {
                    runOnUiThread { statusView.text = friendlyFailure(message) }
                }

                override fun onDebugLog(message: String) = Unit
            },
            media = media,
            reportStatus = { status -> runOnUiThread { statusView.text = statusText(status) } },
        )
        controller = next
        next.start()
    }

    private fun ensureBluetooth() {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: throw IOException("这台车机没有蓝牙")
        if (adapter.isEnabled) return
        postStatus("正在打开蓝牙")
        if (!adapter.enable()) throw IOException("车机没有允许打开蓝牙，请在系统设置里打开")
        val deadline = System.nanoTime() + BLUETOOTH_TIMEOUT_NANOS
        while (System.nanoTime() < deadline) {
            if (Thread.interrupted()) throw InterruptedException()
            if (adapter.isEnabled) return
            Thread.sleep(250)
        }
        throw IOException("蓝牙打开超时，请在系统设置里打开蓝牙并配对 iPhone")
    }

    private fun prepareAlive(): Boolean = !closed && !Thread.currentThread().isInterrupted

    private fun postStatus(text: String) {
        runOnUiThread {
            if (!closed) statusView.text = text
        }
    }

    private fun onTouch(view: View, event: MotionEvent) {
        if (view.width <= 0 || view.height <= 0) return
        controller?.sendTouch(CarPlayTouchMapper.contacts(event, view.width, view.height))
    }

    private fun statusText(status: CarPlayStatus): String = when (status) {
        CarPlayStatus.DiscoveringMfi, CarPlayStatus.WaitingForMfi, CarPlayStatus.RequestingMfiPermission ->
            "正在读取配件身份"
        CarPlayStatus.MfiReady -> "配件身份已就绪，开始无线连接"
        CarPlayStatus.StartingHotspot -> "正在确认车机热点"
        is CarPlayStatus.HotspotReady -> "车机热点已就绪：" + status.ssid
        CarPlayStatus.WaitingForPairedIphone -> "请让已配对的 iPhone 保持蓝牙连接"
        CarPlayStatus.ConnectingBluetooth -> "正在通过蓝牙连接 iPhone"
        CarPlayStatus.RunningWireless -> "正在把热点信息发给 iPhone"
        CarPlayStatus.WirelessActive -> "iPhone 已连上车机热点"
        CarPlayStatus.DiscoveringIphone, CarPlayStatus.WaitingForIphone ->
            "用数据线把 iPhone 接到车机的 USB 口"
        CarPlayStatus.RequestingIphonePermission -> "请在屏幕上允许 USB"
        CarPlayStatus.WaitingForReenumeration -> "iPhone 正在重新枚举 USB"
        CarPlayStatus.SelectingConfiguration, CarPlayStatus.OpeningDataPaths -> "正在打开 USB 数据通道"
        CarPlayStatus.Pairing -> "正在和 iPhone 配对"
        CarPlayStatus.ConnectingControl, CarPlayStatus.AttachingNetwork, CarPlayStatus.RunningControl ->
            "正在建立 CarPlay"
        CarPlayStatus.ControlEnded -> "控制通道已结束"
        is CarPlayStatus.Failed -> friendlyFailure(status.message)
    }

    private fun friendlyFailure(message: String): String = when {
        message.contains("Offline MFi directory") ||
            message.contains("MFi coprocessor client is unavailable") ->
            "缺少配件身份，无线认证停在这一步"
        message.contains("car hotspot is off", ignoreCase = true) -> "车机热点没打开"
        message.contains("Bluetooth is not enabled") ||
            message.contains("Bluetooth adapter is unavailable") ->
            "蓝牙没打开，请先在系统设置里打开并配对 iPhone"
        message.contains("No unambiguous bonded") ||
            message.contains("Multiple bonded") ||
            message.contains("Multiple connected") ||
            message.contains("no longer paired") ->
            "请只配对并连接一台 iPhone 后再试"
        else -> message
    }

    private companion object {
        const val VERSION = "0.2.12-kitkat"
        const val VPN_REQUEST = 44
        const val MAIN_SCREEN = 110
        const val BLUETOOTH_TIMEOUT_NANOS = 8_000_000_000L
    }
}

private object KitKatIdentity {
    fun load(activity: Activity): AirPlayIdentity {
        val directory = activity.filesDir
        val privateKey = File(directory, "airplay-private-key")
        val publicKey = File(directory, "airplay-public-key")
        val pairingId = File(directory, "airplay-pairing-id")
        if (privateKey.isFile && publicKey.isFile && pairingId.isFile) {
            return AirPlayIdentity(privateKey.readBytes(), publicKey.readBytes(), pairingId.readText())
        }
        val created = AirPlayIdentity.generate()
        privateKey.writeBytes(created.privateKey)
        publicKey.writeBytes(created.publicKey)
        pairingId.writeText(created.pairingId)
        return created
    }
}
