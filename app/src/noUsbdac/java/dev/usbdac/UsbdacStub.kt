/*
 * Copyright (C) 2026 JJMusikOn
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 *
 * Stands in for the `dev.usbdac` driver when its AAR is not at hand: the project's
 * GitHub page is gone, so a fresh checkout has nowhere to download it from.
 *
 * Only the names and shapes the app compiles against, and no driver. The native
 * library is absent, so `UsbdacNativeGuard.available` is false and the app never offers
 * or opens Direct USB; every other output works as usual. Anything that still got here
 * is told the device is unsupported. Put `usbdac-0.2.6.aar` in `app/libs/` to build
 * with the real driver instead: see `usbdacAar` in app/build.gradle.kts.
 */
@file:Suppress("unused", "UNUSED_PARAMETER")

package dev.usbdac

import android.content.Context
import android.hardware.usb.UsbDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.nio.ByteBuffer

private fun missing(): Nothing = throw DacException(DacErrorCode.UNSUPPORTED, "usbdac driver not bundled")

enum class AltFormat { PCM, PCM_U8, PCM_FLOAT32, DOP, DSD_NATIVE }
enum class AsyncFallbackPolicy { FORBID, FULL_SPEED_UAC1 }
enum class BitPerfectBlocker {
    NO_STREAM, LOST_FRAMES, FORMAT_CHANGED, CLOCK_UNVERIFIED, SOFTWARE_GAIN,
    UNSYNCHRONIZED_ASYNC, FEEDBACK_UNLOCKED, PAYLOAD_UNVERIFIED, UNKNOWN,
}
enum class ClockReadbackPolicy { REQUIRE_VERIFIED, ALLOW_UNUSABLE_AFTER_SUCCESSFUL_SET }
enum class ClockResolution { RESOLVED, FALLBACK_FIRST_SOURCE }
enum class DacErrorCode {
    UNSUPPORTED, IMPLICIT_FEEDBACK_UNSUPPORTED, INVALID_ARGUMENT, CONFIGURATION_UNAVAILABLE,
    CONFIGURATION_SELECTION_FAILED, PLATFORM_UNSUPPORTED, DEVICE_LOST, PERMISSION_DENIED,
    RECONFIGURE_DRAIN_TIMEOUT, BUSY, EXCLUSIVE_UNAVAILABLE, VOLUME_UNAVAILABLE, OPEN_FAILED,
    CLAIM, TRANSFER, CONTROL, CLOCK_UNVERIFIED, UNKNOWN,
}
enum class DacState { OPEN, LOST, CLOSED }
enum class HandBack { RESTORE_ORIGINAL, KEEP }
enum class LinkSpeed { FULL, HIGH, SUPER, UNKNOWN }
enum class PlaybackConfigurationFallback { LEGACY_FIRST_IF_DESCRIPTOR_INCOMPATIBLE }
enum class QuirkPolicy { VERIFIED_ONLY, SOURCE_BACKED }
enum class RatePolicy { EXACT, NEAREST_SUPPORTED }
enum class StreamEncoding { PCM, PCM_U8, PCM_FLOAT32, DOP, DSD_NATIVE }
enum class StreamState { BUFFERING, PLAYING, PAUSED, DRAINING, DRAINED, CLOSED, FAILED }
enum class SyncType { ASYNCHRONOUS, ADAPTIVE, SYNCHRONOUS, UNKNOWN }
enum class UacVersion { V1, V2, V3, UNKNOWN }
enum class UsbQueueProfile { BALANCED, LOW_LATENCY, LOW_CPU }
enum class CompatibilityTier(val wireName: String) { UNKNOWN("unknown") }

open class DacException(val code: DacErrorCode, val detail: String = "", cause: Throwable? = null) :
    Exception(detail, cause)

class DacPlaybackOpenException(
    val failure: Throwable,
    val pendingCleanup: PendingUsbConfigurationRestore,
) : Exception(failure)

class PendingUsbConfigurationRestore internal constructor() {
    val isReady: Boolean get() = true
    fun finish(): Boolean = true
}

data class RateRange(val minHz: Int, val maxHz: Int, val stepHz: Int)
data class VolumeRange(val minDb: Double, val maxDb: Double, val resDb: Double)

data class AltSetting(
    val interfaceNumber: Int,
    val altSetting: Int,
    val format: AltFormat,
    val channels: Int,
    val subslotBytes: Int,
    val validBits: Int,
    val sampleRates: List<Int>,
    val rateRanges: List<RateRange>,
    val syncType: SyncType,
    val feedbackEndpoint: Int?,
    val maxPacketBytes: Int,
    val serviceIntervalUs: Int,
)

data class DacCapabilities(
    val uacVersion: UacVersion,
    val linkSpeed: LinkSpeed,
    val altSettings: List<AltSetting>,
    val channelCounts: List<Int>,
    val pcmBitDepths: List<Int>,
    val supportsPcm: Boolean,
    val supportsDop: Boolean,
    val dopMaxDsdBitRate: Int?,
    val supportsNativeDsd: Boolean,
    val nativeDsdBitRates: List<Int>,
    val volume: VolumeRange?,
    val hasMute: Boolean,
) {
    val hasHardwareVolume: Boolean get() = volume != null
}

sealed interface BitPerfectState {
    val isVerified: Boolean get() = this is Verified

    data class Verified(val detail: String = "") : BitPerfectState
    data class NotVerified(val blocker: BitPerfectBlocker, val detail: String = "") : BitPerfectState
    data object Unknown : BitPerfectState
}

data class ClockChoice(
    val interfaceNumber: Int,
    val sourceId: Int,
    val path: List<Int>,
    val resolution: ClockResolution,
) {
    val description: String get() = "source $sourceId"
}

sealed interface Pacing {
    val description: String get() = toString()

    data class ExplicitFeedback(val endpointAddress: Int) : Pacing
    data class ImplicitFeedback(val endpointAddress: Int) : Pacing
    data object Adaptive : Pacing
    data object Synchronous : Pacing
    data object Unsynchronized : Pacing
    data object Unknown : Pacing
}

data class StreamFormat(
    val encoding: StreamEncoding,
    val sampleRate: Int,
    val channels: Int,
    val validBits: Int,
    val subslotBytes: Int,
    val altSetting: Int,
    val endpointAddress: Int,
    val pacing: Pacing,
    val clock: ClockChoice?,
    val dsdBitRate: Int?,
    val bytesPerFrame: Int,
    val counterRateHz: Int,
)

class StreamRequest private constructor() {
    companion object {
        fun pcm(sampleRate: Int, channels: Int, bits: Int, ratePolicy: RatePolicy): StreamRequest = StreamRequest()
        fun dop(dsdBitRate: Int, channels: Int): StreamRequest = StreamRequest()
        fun dsdNative(dsdBitRate: Int, channels: Int): StreamRequest = StreamRequest()
    }
}

sealed interface DacQuirk {
    data class InterfaceDelayMs(val value: Long) : DacQuirk
    data class ControlMessageDelayUs(val value: Long) : DacQuirk
}

data class QuirkOverride(val vendorId: Int, val productId: Int, val quirks: List<DacQuirk>)

sealed interface StartupVolume {
    data object Keep : StartupVolume
    data class Attenuate(val limitDb: Double) : StartupVolume
}

data class DacConfig(
    val bufferTargetMs: Int = 500,
    val bufferCapacityMs: Int = 1_000,
    val startThresholdMs: Int = 100,
    val requireVerifiedRate: Boolean = true,
    val allowUnsynchronizedAsync: Boolean = false,
    val asyncFallbackPolicy: AsyncFallbackPolicy = AsyncFallbackPolicy.FORBID,
    val clockReadbackPolicy: ClockReadbackPolicy = ClockReadbackPolicy.REQUIRE_VERIFIED,
    val quirkPolicy: QuirkPolicy = QuirkPolicy.VERIFIED_ONLY,
    val quirks: List<QuirkOverride> = emptyList(),
    val realtimePriority: Boolean = true,
    val startupVolume: StartupVolume = StartupVolume.Keep,
    val requireHardwareVolume: Boolean = false,
    val captureFeedbackTrace: Boolean = false,
    val handBack: HandBack = HandBack.RESTORE_ORIGINAL,
    val cancelInFlightOnFlush: Boolean = false,
    val adaptiveQueue: Boolean = false,
    val busQueueMs: Int = 16,
    val transfersInFlight: Int = 8,
    val transferPeriodUs: Int? = null,
) {
    fun withUsbQueueProfile(profile: UsbQueueProfile): DacConfig = this
}

data class DacDeviceInfo(val productName: String = "")

data class VolumeState(val db: Double, val muted: Boolean?)
data class VolumeStartup(val limitDb: Double)

interface DacVolume {
    val available: Boolean
    val range: VolumeRange
    val state: StateFlow<VolumeState>
    val knownState: StateFlow<VolumeState?>
    val startup: VolumeStartup
    val hasMute: Boolean
    fun setDb(db: Double)
    fun setMute(muted: Boolean)
    fun refresh(): VolumeState
    fun applyInitialHandoff(db: Double, muted: Boolean)
    fun handBack(): Boolean
}

data class DacStreamStats(
    val state: StreamState? = null,
    val bitPerfect: Boolean = false,
    val bitPerfectBlocker: BitPerfectBlocker? = null,
    val feedbackLocked: Boolean = false,
    val feedbackRateHz: Double? = null,
    val feedbackStale: Boolean = false,
    val feedbackTimeouts: Long = 0,
    val feedbackErrors: Long = 0,
    val feedbackRejected: Long = 0,
    val feedbackEmpty: Long = 0,
    val feedbackAgeMs: Long? = null,
    val framesCompleted: Long = 0,
    val lostFrames: Long = 0,
    val underruns: Long = 0,
    val bufferMs: Long = 0,
    val bufferTargetMs: Long = 0,
    val bufferCapacityMs: Long = 0,
    val queuedFrames: Long = 0,
    val latencyMs: Double = 0.0,
    val effectiveRateHz: Double = 0.0,
    val shortPackets: Long = 0,
    val zeroPackets: Long = 0,
    val urbTimeouts: Long = 0,
    val workerGapOver10ms: Long = 0,
    val workerGapOver50ms: Long = 0,
    val maxWorkerGapUs: Long = 0,
    val maxWorkerLoopGapUs: Long = 0,
    val maxSubmitGapUs: Long = 0,
    val lastTurnaroundUs: Long = 0,
    val maxTurnaroundUs: Long = 0,
    val maxEventPumpElapsedUs: Long = 0,
    val maxEventPumpTimeoutOverrunUs: Long = 0,
    val maxCallbackRetirementUs: Long = 0,
    val callbackRetirementOver10ms: Long = 0,
    val callbackRetirementLossOver10ms: Long = 0,
    val adaptiveQueueSlots: Long = 0,
    val adaptiveQueueUs: Long = 0,
    val adaptiveQueueChanges: Long = 0,
    val implicitInTransfers: Long = 0,
    val implicitFifoDepth: Long = 0,
    val implicitFifoHighWater: Long = 0,
    val implicitWaits: Long = 0,
    val implicitEmptyBus: Long = 0,
    val implicitOverruns: Long = 0,
    val implicitOutOfOrder: Long = 0,
    val implicitInvalidPackets: Long = 0,
)

sealed interface DacEvent {
    data object DeviceLost : DacEvent
    data class StreamFailed(val error: DacException) : DacEvent
    data class LostFrames(val frames: Long) : DacEvent
    data class FeedbackStale(val ageMs: Long) : DacEvent
    data class CompatibilityFallback(val tier: CompatibilityTier, val reason: String) : DacEvent
    data class VolumeChanged(val state: VolumeState) : DacEvent
    data class VolumeWriteFailed(val error: DacException) : DacEvent
    data class Unknown(val description: String) : DacEvent
    data class BitPerfectChanged(val state: BitPerfectState) : DacEvent
}

sealed interface UsbHostHandBack {
    data object Pending : UsbHostHandBack
    data object Done : UsbHostHandBack
}

interface PcmOutput {
    val writableBytes: Int
    val bitPerfect: StateFlow<BitPerfectState>
    val isDrained: Boolean
    val latencyFrames: Long
    val playedFrames: Long
    fun write(buffer: ByteBuffer): Int
    fun play()
    fun pause()
    fun flush()
    fun drain()
    fun close()
}

interface DacStream : PcmOutput {
    val format: StreamFormat
    val state: StateFlow<StreamState>
    fun stats(): DacStreamStats
    fun setSoftwareGain(gain: Float)
}

class DsdDopOutput(target: DacStream, channels: Int, slotBytes: Int, confirmedDop: Boolean) : PcmOutput by target

interface DacSession {
    val info: DacDeviceInfo
    val capabilities: DacCapabilities
    val state: StateFlow<DacState>
    val events: Flow<DacEvent>
    val volume: DacVolume?
    val usbHandBack: StateFlow<UsbHostHandBack>
    fun negotiate(request: StreamRequest): StreamFormat
    fun openStream(format: StreamFormat): DacStream
    fun feedbackTraceJson(): String?
    fun close(handBack: HandBack)
}

interface DacPlaybackPreparation {
    val session: DacSession
    val format: StreamFormat
}

object UsbDac {
    val nativeVersion: String get() = ""
    fun setLogLevel(level: Int) = Unit
    fun describe(device: UsbDevice): DacDeviceInfo? = null
    fun open(context: Context, device: DacDeviceInfo, config: DacConfig): DacSession = missing()
    fun openPlaybackForRequest(
        context: Context,
        device: DacDeviceInfo,
        request: StreamRequest,
        config: DacConfig,
        configurationId: Int?,
        fallback: PlaybackConfigurationFallback,
    ): DacPlaybackPreparation = missing()
}
