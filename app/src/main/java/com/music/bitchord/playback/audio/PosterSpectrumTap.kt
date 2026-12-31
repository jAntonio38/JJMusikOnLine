package com.music.bitchord.playback.audio

/**
 * What the player visualizers (Poster's rim, the Speaker's cone) and Lyrics Auto-Sync hear.
 *
 * Every audio output keeps its own [HeardSpectrum]; the one the listener can hear names itself here. Outputs only
 * analyse while [observing], and never change a sample, preserving byte-exact DSP bypass and Bit-Perfect output.
 */
object PosterSpectrumTap {
    @Volatile
    var active: Boolean = false

    /** False while the UI activity is stopped (e.g. screen off), pausing FFTs on the audio thread. */
    @Volatile
    var uiForeground: Boolean = true

    @Volatile
    var autoSyncActive: Boolean = false

    /** Whether the fine bands are wanted as well — see [HeardSpectrum.readFine]. */
    @Volatile
    var detailed: Boolean = false
        set(value) {
            field = value
            audible?.detailed = value
        }

    /** The readings of the output the listener can hear. */
    @Volatile
    var audible: HeardSpectrum? = null
        set(value) {
            field = value
            value?.detailed = detailed
        }

    val observing: Boolean get() = (active && uiForeground) || autoSyncActive

    private val heard: HeardSpectrum? get() = if (observing) audible else null

    /** Copies the spectrum being heard into [out], returning false if it is unknown or nobody is observing. */
    fun read(out: FloatArray): Boolean = heard?.read(out) ?: false

    /** The bass being heard in 0..1, or -1f if unknown. */
    fun readBass(): Float = heard?.readBass() ?: -1f

    /** Copies the fine bands being heard into [out], returning false if they are unknown. */
    fun readFine(out: FloatArray): Boolean = heard?.readFine(out) ?: false

    /** The peak of the sub-bass being heard in 0..1, or -1f if unknown. */
    fun readSub(): Float = heard?.readSub() ?: -1f

    /** The vocal-band energy being heard (~300 Hz – 3.4 kHz, bands 5..16) in 0..1, or -1f if unknown. */
    fun readVocalEnergy(): Float = heard?.readMean(5, 16) ?: -1f
}
