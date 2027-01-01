package com.smartearedfox.speech

private const val LIMIT = SAMPLE_RATE
private const val TIME_TO_CATCH_UP = 10 * SAMPLE_RATE

/** Tells when the phone is too slow: the text is more than a second behind the voice. */
internal class Lag {
    private var hasCaughtUp = false

    /** Gets the numbers of samples since the start. The sound that came while the model was loading does not count. */
    fun isTooLong(heard: Int, recognized: Int): Boolean {
        val isBehind = heard - recognized > LIMIT
        if (!isBehind) hasCaughtUp = true
        return isBehind && (hasCaughtUp || recognized > TIME_TO_CATCH_UP)
    }
}
