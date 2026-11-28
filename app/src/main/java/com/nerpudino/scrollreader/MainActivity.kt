package com.nerpudino.scrollreader

import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** Setup screen: turn the service on, tweak the floating button and speed. */
class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var enableButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
    }

    override fun onResume() {
        super.onResume()
        val on = ReaderService.instance != null
        status.text = if (on) "✅  Scroll Reader is on" else "⚠️  Scroll Reader is off"
        enableButton.text = if (on) "Turn Scroll Reader off" else "Turn on Scroll Reader"
    }

    private fun buildUi(): View {
        val pad = dp(20)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        col.addView(title("Scroll Reader", 26f))
        col.addView(body("Version ${BuildConfig.VERSION_NAME}").also { it.alpha = 0.6f })
        col.addView(body("Reads the app you're in out loud, then keeps scrolling down and reading until the end. It skips the status bar (time, battery, signal)."))

        status = title("", 18f).also { it.setPadding(0, dp(16), 0, dp(4)) }
        col.addView(status)

        enableButton = Button(this).apply {
            setOnClickListener { SettingsLinks.openServiceToggle(this@MainActivity) }
        }
        col.addView(enableButton)

        col.addView(body("This opens Scroll Reader's on/off switch directly. Shortcut: long-press the Scroll Reader icon on your home screen → \"Turn on / off\"."))

        col.addView(heading("Switch greyed out?"))
        col.addView(body("Android blocks accessibility for apps installed outside the Play Store until you allow it once. Tap below, then the ⋮ menu (top right) → \"Allow restricted settings\", then try again."))
        col.addView(Button(this).apply {
            text = "Open app info"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.parse("package:$packageName"))
                )
            }
        })

        col.addView(heading("How to use"))
        col.addView(body("1. Open any app.\n2. Tap the round ▶ button to read from the top of the screen, or long-press it and tap the line you want to start from.\n3. While reading, the control bar gives you:\n   ⏮ Back: restart this part, or tap again for the previous part\n   ⏯ Pause / Resume: carries on from the same word\n   ⏭ Skip: jump to the next part\n   − / + Speed: slower or faster, applies straight away\n   ■ Stop\n4. Drag the dotted handle to move the bar.\n\nOr pull down Quick Settings and tap the \"Read screen\" tile."))

        col.addView(heading("Settings"))
        col.addView(Button(this).apply {
            text = "Reset button position"
            setOnClickListener {
                Prefs.resetControlsPosition(this@MainActivity)
                ReaderService.instance?.resetControlsPosition()
                Toast.makeText(this@MainActivity, "Button moved back to the right edge", Toast.LENGTH_SHORT).show()
            }
        })
        col.addView(body("Drag the ▶ button near the left or right edge and it tucks in as a slim tab. Drop it anywhere else and it floats there.").also { it.alpha = 0.7f })

        col.addView(Switch(this).apply {
            text = "Show floating controls"
            isChecked = Prefs.showBubble(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setShowBubble(this@MainActivity, checked)
                ReaderService.instance?.setBubbleVisible(checked)
            }
        })

        col.addView(Switch(this).apply {
            text = "Skip buttons and icons"
            isChecked = Prefs.skipControls(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Prefs.setSkipControls(this@MainActivity, checked) }
        })
        col.addView(body("Doesn't read app buttons and tabs like Reply, Forward, Archive, Unsubscribe or Chat. In email bodies and web pages, links are still read so sentences stay whole.").also { it.alpha = 0.7f })

        col.addView(Switch(this).apply {
            text = "Read image descriptions"
            isChecked = Prefs.readImages(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Prefs.setReadImages(this@MainActivity, checked) }
        })
        col.addView(body("Image names that are just file names or codes (like IMG_8823) are never read. Turn this off to skip images completely.").also { it.alpha = 0.7f })

        col.addView(Switch(this).apply {
            text = "Keep screen on while reading"
            isChecked = Prefs.keepScreenOn(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Prefs.setKeepScreenOn(this@MainActivity, checked) }
        })
        col.addView(body("Scrolling only works while the screen is on. If the screen goes off anyway, reading pauses and carries on when you unlock.").also { it.alpha = 0.7f })

        col.addView(body("Voice output channel").also { it.setTypeface(it.typeface, Typeface.BOLD) })
        val channels = listOf(
            Prefs.CHANNEL_MEDIA to "Media (recommended: works in your car, pauses music while reading)",
            Prefs.CHANNEL_NAVIGATION to "Navigation voice (like Maps: lowers music instead of pausing)",
            Prefs.CHANNEL_ACCESSIBILITY to "Accessibility (did not reach your car in tests)",
        )
        val ids = channels.map { View.generateViewId() }
        col.addView(RadioGroup(this).apply {
            channels.forEachIndexed { i, (_, label) ->
                addView(RadioButton(this@MainActivity).apply {
                    id = ids[i]
                    text = label
                })
            }
            val current = channels.indexOfFirst { it.first == Prefs.voiceChannel(this@MainActivity) }
            check(ids[current.coerceAtLeast(0)])
            setOnCheckedChangeListener { _, checked ->
                Prefs.setVoiceChannel(this@MainActivity, channels[ids.indexOf(checked)].first)
            }
        })
        col.addView(body("Applies the next time you start reading.").also { it.alpha = 0.7f })

        val speedLabel = body("")
        col.addView(speedLabel)
        // SeekBar 0..10 -> speed 0.5x..3.0x in 0.25 steps (same steps as the − / + buttons)
        val current = Prefs.speechRate(this)
        fun label(rate: Float) {
            speedLabel.text = "Reading speed: %.2fx".format(rate)
        }
        label(current)
        col.addView(SeekBar(this).apply {
            max = 10
            progress = ((current - 0.5f) / 0.25f).toInt().coerceIn(0, 10)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val rate = 0.5f + p * 0.25f
                    label(rate)
                    if (fromUser) Prefs.setSpeechRate(this@MainActivity, rate)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        col.addView(heading("Troubleshooting"))
        col.addView(Button(this).apply {
            text = "Audio diagnostics (car / Bluetooth)"
            setOnClickListener { startActivity(Intent(this@MainActivity, DiagnosticsActivity::class.java)) }
        })

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            col.addView(Button(this).apply {
                text = "Add \"Read screen\" to Quick Settings"
                setOnClickListener { requestTile() }
            })
        }

        return ScrollView(this).apply { addView(col) }
    }

    private fun requestTile() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val sbm = getSystemService(StatusBarManager::class.java) ?: return
        sbm.requestAddTileService(
            ComponentName(this, ReadTileService::class.java),
            getString(R.string.tile_label),
            Icon.createWithResource(this, R.drawable.ic_tile),
            mainExecutor,
        ) { result ->
            val msg = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Tile added"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Tile is already there"
                else -> "Tile not added"
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun title(text: String, size: Float) = TextView(this).apply {
        this.text = text
        textSize = size
        setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.START
    }

    private fun heading(text: String) = title(text, 18f).also { it.setPadding(0, dp(24), 0, dp(4)) }

    private fun body(text: String) = TextView(this).apply {
        this.text = text
        textSize = 15f
        setPadding(0, dp(4), 0, dp(4))
        setLineSpacing(0f, 1.15f)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
