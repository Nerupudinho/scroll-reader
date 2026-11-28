package com.nerpudino.scrollreader

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val FILE = "settings"
    private const val KEY_BUBBLE = "show_bubble"
    private const val KEY_RATE = "speech_rate"
    private const val KEY_BUBBLE_X = "bubble_x"
    private const val KEY_BUBBLE_Y = "bubble_y"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    private const val KEY_VOICE_CHANNEL = "voice_channel"
    private const val KEY_SKIP_CONTROLS = "skip_controls"
    private const val KEY_DOCK = "dock_side"
    private const val KEY_READ_IMAGES = "read_images"

    const val DOCK_NONE = "none"
    const val DOCK_LEFT = "left"
    const val DOCK_RIGHT = "right"

    const val CHANNEL_ACCESSIBILITY = "accessibility"
    const val CHANNEL_MEDIA = "media"
    const val CHANNEL_NAVIGATION = "navigation"

    const val MIN_RATE = 0.5f
    const val MAX_RATE = 3.0f

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun showBubble(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_BUBBLE, true)
    fun setShowBubble(ctx: Context, value: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_BUBBLE, value).apply()

    /** 1.0 = normal speed. */
    fun speechRate(ctx: Context): Float =
        prefs(ctx).getFloat(KEY_RATE, 1.0f).coerceIn(MIN_RATE, MAX_RATE)

    fun setSpeechRate(ctx: Context, value: Float) =
        prefs(ctx).edit().putFloat(KEY_RATE, value.coerceIn(MIN_RATE, MAX_RATE)).apply()

    /** Keep the screen awake while reading, so scrolling keeps working. */
    fun keepScreenOn(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_KEEP_SCREEN_ON, true)
    fun setKeepScreenOn(ctx: Context, value: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()

    /**
     * Audio channel the voice plays on. Media is the default: the car tests on
     * 2026-10-28 (vivo V2548 + i20) showed media, navigation and call audio all reach
     * the car (via the phone's car-connection route), while accessibility did not.
     */
    fun voiceChannel(ctx: Context): String =
        prefs(ctx).getString(KEY_VOICE_CHANNEL, CHANNEL_MEDIA) ?: CHANNEL_MEDIA

    fun setVoiceChannel(ctx: Context, value: String) =
        prefs(ctx).edit().putString(KEY_VOICE_CHANNEL, value).apply()

    /** Skip buttons and icons (Reply, Forward, Archive, Delete...). */
    fun skipControls(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SKIP_CONTROLS, true)
    fun setSkipControls(ctx: Context, value: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_SKIP_CONTROLS, value).apply()

    /** Read meaningful image descriptions (file-name/code labels are never read). */
    fun readImages(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_READ_IMAGES, true)
    fun setReadImages(ctx: Context, value: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_READ_IMAGES, value).apply()

    fun bubbleX(ctx: Context, default: Int): Int = prefs(ctx).getInt(KEY_BUBBLE_X, default)
    fun bubbleY(ctx: Context, default: Int): Int = prefs(ctx).getInt(KEY_BUBBLE_Y, default)
    fun setBubblePos(ctx: Context, x: Int, y: Int) =
        prefs(ctx).edit().putInt(KEY_BUBBLE_X, x).putInt(KEY_BUBBLE_Y, y).apply()

    /** Which screen edge the ▶ button is tucked into, or none when floating. Default: right. */
    fun dockSide(ctx: Context): String = prefs(ctx).getString(KEY_DOCK, DOCK_RIGHT) ?: DOCK_RIGHT
    fun setDockSide(ctx: Context, side: String) = prefs(ctx).edit().putString(KEY_DOCK, side).apply()

    /** Back to the default spot: tucked into the right edge, a third of the way down. */
    fun resetControlsPosition(ctx: Context) =
        prefs(ctx).edit().remove(KEY_BUBBLE_X).remove(KEY_BUBBLE_Y).remove(KEY_DOCK).apply()
}
