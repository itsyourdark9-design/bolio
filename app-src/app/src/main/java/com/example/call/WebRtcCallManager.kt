package com.example.call

import android.content.Context
import android.media.AudioManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

class WebRtcCallManager(private val context: Context) {

    private var eglBase: EglBase? = null
    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var localAudioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var localVideoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null
    private var remoteVideoTrack: VideoTrack? = null
    private var controlDataChannel: DataChannel? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerState: Boolean = false

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _hasRemoteVideo = MutableStateFlow(false)
    val hasRemoteVideo: StateFlow<Boolean> = _hasRemoteVideo.asStateFlow()

    private val _isRemoteCameraEnabled = MutableStateFlow(true)
    val isRemoteCameraEnabled: StateFlow<Boolean> = _isRemoteCameraEnabled.asStateFlow()

    private var localCameraState: Boolean = true

    private var remoteDescriptionSet = false
    private val pendingRemoteIceCandidates = mutableListOf<IceCandidate>()
    private val addedRemoteIceKeys = mutableSetOf<String>()

    fun getEglContext(): EglBase.Context? = ensureEglBase().eglBaseContext

    private fun ensureEglBase(): EglBase {
        return eglBase ?: EglBase.create().also { eglBase = it }
    }

    fun startSession(
        isVideo: Boolean,
        onLocalIceCandidate: (IceCandidate) -> Unit,
        onConnected: () -> Unit,
        onDisconnected: () -> Unit
    ) {
        if (peerConnection != null) return

        localCameraState = isVideo
        _isRemoteCameraEnabled.value = isVideo

        val appCtx = context.applicationContext
        val egl = ensureEglBase()

        configureAudioRouting(speakerOn = isVideo)

        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(appCtx)
                .createInitializationOptions()
        )

        val encoderFactory = DefaultVideoEncoderFactory(egl.eglBaseContext, true, true)
        val decoderFactory = DefaultVideoDecoderFactory(egl.eglBaseContext)

        val factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(encoderFactory)
            .setVideoDecoderFactory(decoderFactory)
            .createPeerConnectionFactory()
        peerConnectionFactory = factory

        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val pc = factory.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(newState: PeerConnection.SignalingState?) = Unit

            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                when (newState) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> {
                        _isConnected.value = true
                        onConnected()
                    }
                    PeerConnection.IceConnectionState.DISCONNECTED,
                    PeerConnection.IceConnectionState.FAILED,
                    PeerConnection.IceConnectionState.CLOSED -> {
                        if (_isConnected.value) {
                            _isConnected.value = false
                            onDisconnected()
                        }
                    }
                    else -> Unit
                }
            }

            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) = Unit

            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate != null) {
                    onLocalIceCandidate(candidate)
                }
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit

            override fun onAddStream(stream: MediaStream?) {
                val track = stream?.videoTracks?.firstOrNull() ?: return
                attachRemoteVideoTrack(track)
            }

            override fun onRemoveStream(stream: MediaStream?) = Unit
            override fun onDataChannel(dc: DataChannel?) {
                if (dc != null) {
                    setupControlDataChannel(dc)
                }
            }
            override fun onRenegotiationNeeded() = Unit

            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                val track = receiver?.track() as? VideoTrack ?: return
                attachRemoteVideoTrack(track)
            }

            override fun onTrack(transceiver: RtpTransceiver?) {
                val track = transceiver?.receiver?.track() as? VideoTrack ?: return
                attachRemoteVideoTrack(track)
            }
        }) ?: return

        peerConnection = pc

        val audioConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
        }
        val audioSrc = factory.createAudioSource(audioConstraints)
        val audioTrk = factory.createAudioTrack("PINGCHAT_AUDIO", audioSrc).apply {
            setEnabled(true)
        }
        localAudioSource = audioSrc
        localAudioTrack = audioTrk
        pc.addTrack(audioTrk, listOf("PINGCHAT_STREAM"))

        if (isVideo) {
            setupLocalVideo(factory, pc, egl)
        }
    }

    private fun setupLocalVideo(
        factory: PeerConnectionFactory,
        pc: PeerConnection,
        egl: EglBase
    ) {
        val capturer = createCameraCapturer() ?: return
        val textureHelper = SurfaceTextureHelper.create("CaptureThread", egl.eglBaseContext)
        val videoSrc = factory.createVideoSource(capturer.isScreencast)
        capturer.initialize(textureHelper, context.applicationContext, videoSrc.capturerObserver)
        try {
            capturer.startCapture(640, 480, 24)
        } catch (_: Exception) {
        }
        val videoTrk = factory.createVideoTrack("PINGCHAT_VIDEO", videoSrc).apply {
            setEnabled(true)
        }
        videoCapturer = capturer
        surfaceTextureHelper = textureHelper
        localVideoSource = videoSrc
        localVideoTrack = videoTrk
        pc.addTrack(videoTrk, listOf("PINGCHAT_STREAM"))
        localRenderer?.let { renderer ->
            videoTrk.addSink(renderer)
        }
    }

    private fun attachRemoteVideoTrack(track: VideoTrack) {
        remoteVideoTrack = track
        _hasRemoteVideo.value = true
        remoteRenderer?.let { renderer ->
            track.addSink(renderer)
        }
    }

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        localRenderer = renderer
        localVideoTrack?.addSink(renderer)
    }

    fun detachLocalRenderer(renderer: SurfaceViewRenderer) {
        localVideoTrack?.removeSink(renderer)
        if (localRenderer == renderer) localRenderer = null
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer) {
        remoteRenderer = renderer
        remoteVideoTrack?.addSink(renderer)
    }

    fun detachRemoteRenderer(renderer: SurfaceViewRenderer) {
        remoteVideoTrack?.removeSink(renderer)
        if (remoteRenderer == renderer) remoteRenderer = null
    }

    fun createOffer(onOfferSdp: (String) -> Unit) {
        val pc = peerConnection ?: return
        if (controlDataChannel == null) {
            runCatching {
                pc.createDataChannel("bolio_ctrl", DataChannel.Init())
            }.getOrNull()?.let { dc ->
                setupControlDataChannel(dc)
            }
        }
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                val sdp = desc ?: return
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        onOfferSdp(sdp.description)
                    }
                }, sdp)
            }
        }, constraints)
    }

    fun setRemoteOfferAndCreateAnswer(offerSdp: String, onAnswerSdp: (String) -> Unit) {
        val pc = peerConnection ?: return
        val offer = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescriptionSet = true
                flushPendingIceCandidates()
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
                }
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(desc: SessionDescription?) {
                        val answer = desc ?: return
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() {
                                onAnswerSdp(answer.description)
                            }
                        }, answer)
                    }
                }, constraints)
            }
        }, offer)
    }

    fun setRemoteAnswer(answerSdp: String) {
        val pc = peerConnection ?: return
        if (remoteDescriptionSet) return
        val answer = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescriptionSet = true
                flushPendingIceCandidates()
            }
        }, answer)
    }

    fun addRemoteIceCandidate(sdp: String, sdpMid: String, sdpMLineIndex: Int) {
        val key = "$sdpMid:$sdpMLineIndex:$sdp"
        if (!addedRemoteIceKeys.add(key)) return
        val candidate = IceCandidate(sdpMid, sdpMLineIndex, sdp)
        if (remoteDescriptionSet) {
            peerConnection?.addIceCandidate(candidate)
        } else {
            pendingRemoteIceCandidates.add(candidate)
        }
    }

    private fun flushPendingIceCandidates() {
        val pc = peerConnection ?: return
        pendingRemoteIceCandidates.forEach { pc.addIceCandidate(it) }
        pendingRemoteIceCandidates.clear()
    }

    fun setMicMuted(muted: Boolean) {
        localAudioTrack?.setEnabled(!muted)
    }

    fun setCameraEnabled(enabled: Boolean) {
        localCameraState = enabled
        localVideoTrack?.setEnabled(enabled)
        sendCameraStateOverDataChannel(enabled)
    }

    private fun setupControlDataChannel(dc: DataChannel) {
        controlDataChannel = dc
        dc.registerObserver(object : DataChannel.Observer {
            override fun onBufferedAmountChange(previousAmount: Long) = Unit

            override fun onStateChange() {
                if (dc.state() == DataChannel.State.OPEN) {
                    sendCameraStateOverDataChannel(localCameraState)
                }
            }

            override fun onMessage(buffer: DataChannel.Buffer?) {
                val byteBuffer = buffer?.data ?: return
                val bytes = ByteArray(byteBuffer.remaining())
                byteBuffer.get(bytes)
                val msg = String(bytes, StandardCharsets.UTF_8)
                when (msg) {
                    "CAM:1" -> _isRemoteCameraEnabled.value = true
                    "CAM:0" -> _isRemoteCameraEnabled.value = false
                }
            }
        })
        if (dc.state() == DataChannel.State.OPEN) {
            sendCameraStateOverDataChannel(localCameraState)
        }
    }

    private fun sendCameraStateOverDataChannel(enabled: Boolean) {
        val dc = controlDataChannel ?: return
        if (dc.state() != DataChannel.State.OPEN) return
        val payload = if (enabled) "CAM:1" else "CAM:0"
        val buffer = DataChannel.Buffer(
            ByteBuffer.wrap(payload.toByteArray(StandardCharsets.UTF_8)),
            false
        )
        runCatching { dc.send(buffer) }
    }

    fun switchCamera() {
        videoCapturer?.switchCamera(null)
    }

    fun setSpeakerphoneOn(enabled: Boolean) {
        audioManager?.let { am ->
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = enabled
        }
    }

    private fun configureAudioRouting(speakerOn: Boolean) {
        audioManager?.let { am ->
            previousAudioMode = am.mode
            @Suppress("DEPRECATION")
            previousSpeakerState = am.isSpeakerphoneOn
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = speakerOn
        }
    }

    private fun restoreAudioRouting() {
        audioManager?.let { am ->
            am.mode = previousAudioMode
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = previousSpeakerState
        }
    }

    private fun createCameraCapturer(): CameraVideoCapturer? {
        val enumerator = Camera2Enumerator(context.applicationContext)
        val deviceNames = enumerator.deviceNames
        for (name in deviceNames) {
            if (enumerator.isFrontFacing(name)) {
                return enumerator.createCapturer(name, null)
            }
        }
        for (name in deviceNames) {
            return enumerator.createCapturer(name, null)
        }
        return null
    }

    fun release() {
        restoreAudioRouting()
        _isConnected.value = false
        _hasRemoteVideo.value = false
        _isRemoteCameraEnabled.value = true
        localCameraState = true
        remoteDescriptionSet = false
        pendingRemoteIceCandidates.clear()
        addedRemoteIceKeys.clear()

        runCatching {
            controlDataChannel?.unregisterObserver()
            controlDataChannel?.close()
            controlDataChannel?.dispose()
        }
        controlDataChannel = null

        try {
            localRenderer?.let { localVideoTrack?.removeSink(it) }
            remoteRenderer?.let { remoteVideoTrack?.removeSink(it) }
        } catch (_: Exception) {
        }
        localRenderer = null
        remoteRenderer = null
        remoteVideoTrack = null

        try {
            videoCapturer?.stopCapture()
        } catch (_: Exception) {
        }
        videoCapturer?.dispose()
        videoCapturer = null

        surfaceTextureHelper?.dispose()
        surfaceTextureHelper = null

        localVideoTrack?.dispose()
        localVideoTrack = null
        localVideoSource?.dispose()
        localVideoSource = null

        localAudioTrack?.dispose()
        localAudioTrack = null
        localAudioSource?.dispose()
        localAudioSource = null

        peerConnection?.close()
        peerConnection?.dispose()
        peerConnection = null

        peerConnectionFactory?.dispose()
        peerConnectionFactory = null

        eglBase?.release()
        eglBase = null
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String?) = Unit
        override fun onSetFailure(error: String?) = Unit
    }
}
