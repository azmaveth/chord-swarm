package dev.chordswarm

import android.hardware.input.InputManager
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import dev.chordswarm.core.Keys
import dev.chordswarm.ui.App

class MainActivity : ComponentActivity(), InputManager.InputDeviceListener {
    private val model: GameModel by viewModels()
    private val input by lazy { getSystemService(InputManager::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        // The screen keyboard also sees hardware keys and may act on them. This window never takes text, so leave it out.
        window.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        input.registerInputDeviceListener(this, null)
        findKeyboard()
        setContent { App(model) }
        addContentView(anchor, ViewGroup.LayoutParams(1, 1))
        anchor.requestFocus()
    }

    /**
     * Holds the focus. Without it, Android spends the first space, enter, tab or arrow after a touch on moving focus to
     * some button, and the game never sees that key.
     */
    private val anchor by lazy {
        View(this).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            defaultFocusHighlightEnabled = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val used = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP) anchor.requestFocus()
        return used
    }

    override fun onDestroy() {
        input.unregisterInputDeviceListener(this)
        super.onDestroy()
    }

    override fun onPause() {
        super.onPause()
        model.pause()
    }

    override fun onInputDeviceAdded(id: Int) = findKeyboard()
    override fun onInputDeviceChanged(id: Int) = findKeyboard()
    override fun onInputDeviceRemoved(id: Int) = findKeyboard()

    private fun findKeyboard() {
        val keyboards = InputDevice.getDeviceIds().toList().mapNotNull(InputDevice::getDevice).filter {
            it.isExternal && !it.isVirtual && it.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
        }
        model.keyboardChanged((keyboards.firstOrNull { it.name.contains("twiddler", true) } ?: keyboards.firstOrNull())?.name)
    }

    /** Keys are read here, ahead of the views, so that Tab, Enter, Space and the arrows reach the game instead of moving focus. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val c = char(event) ?: return super.dispatchKeyEvent(event)
        val used = when {
            event.action == KeyEvent.ACTION_UP -> taken.remove(event.keyCode)
            event.repeatCount > 0 -> event.keyCode in taken
            else -> model.key(c, event.eventTime).also { if (it) taken += event.keyCode }
        }
        return used || super.dispatchKeyEvent(event)
    }

    /** Keys the game used on the way down, so that the way up goes to the same place. */
    private val taken = mutableSetOf<Int>()

    private fun char(event: KeyEvent): Char? {
        // Shortcuts belong to the system.
        if (event.isCtrlPressed || event.isMetaPressed || event.isAltPressed) return null
        return SPECIAL[event.keyCode] ?: event.unicodeChar.let { u ->
            // Some keyboard languages send ^ ~ and ` as accents waiting for a letter.
            val plain = if (u and KeyCharacterMap.COMBINING_ACCENT != 0) ACCENTS[u and KeyCharacterMap.COMBINING_ACCENT_MASK]?.code ?: 0 else u
            plain.toChar().takeIf { plain in 32..126 }
        }
    }

    private companion object {
        val SPECIAL = mapOf(
            KeyEvent.KEYCODE_DEL to Keys.BACKSPACE, KeyEvent.KEYCODE_TAB to Keys.TAB, KeyEvent.KEYCODE_ENTER to Keys.ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER to Keys.ENTER, KeyEvent.KEYCODE_ESCAPE to Keys.ESC, KeyEvent.KEYCODE_FORWARD_DEL to Keys.DELETE,
            KeyEvent.KEYCODE_DPAD_LEFT to Keys.LEFT, KeyEvent.KEYCODE_DPAD_UP to Keys.UP, KeyEvent.KEYCODE_DPAD_RIGHT to Keys.RIGHT,
            KeyEvent.KEYCODE_DPAD_DOWN to Keys.DOWN, KeyEvent.KEYCODE_MOVE_HOME to Keys.HOME, KeyEvent.KEYCODE_MOVE_END to Keys.END,
            KeyEvent.KEYCODE_PAGE_UP to Keys.PAGE_UP, KeyEvent.KEYCODE_PAGE_DOWN to Keys.PAGE_DOWN,
        )
        val ACCENTS = mapOf(0x02C6 to '^', 0x5E to '^', 0x02DC to '~', 0x7E to '~', 0x60 to '`', 0x02CB to '`', 0xB4 to '\'', 0xA8 to '"')
    }
}
