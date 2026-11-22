package com.ST.Hearth.inputs

import android.content.ActivityNotFoundException
import android.content.Context
import android.app.ActivityOptions
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View

/**
 * HDMI inputs from the TV Input Framework (no permission needed), with live connect/disconnect updates.
 * Switching hands off to the TV's own TV app, exactly like the remote's Input button.
 */
class InputSource(private val context: Context, private val onChange: (List<HdmiInput>) -> Unit) {

    private val tvm: TvInputManager? = context.getSystemService(TvInputManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var logged = false

    private val callback = object : TvInputManager.TvInputCallback() {
        override fun onInputStateChanged(inputId: String, state: Int) = publish()
        override fun onInputAdded(inputId: String) = publish()
        override fun onInputRemoved(inputId: String) = publish()
        override fun onInputUpdated(inputId: String) = publish()
    }

    fun start() {
        tvm?.unregisterCallback(callback)
        tvm?.registerCallback(callback, main)
        publish()
    }

    fun stop() {
        tvm?.unregisterCallback(callback)
    }

    fun list(): List<HdmiInput> {
        val infos = try { tvm?.tvInputList.orEmpty() } catch (_: RuntimeException) { emptyList() }
        val raw = infos.map { info ->
            RawInput(
                id = info.id,
                hdmi = info.type == TvInputInfo.TYPE_HDMI,
                parentId = info.parentId,
                label = info.loadLabel(context)?.toString(),
                customLabel = info.loadCustomLabel(context)?.toString(),
                hidden = info.isHidden(context),
                connected = connected(info.id),
            )
        }
        if (!logged) {
            logged = true
            raw.forEach { Log.i(TAG, "input ${it.id} hdmi=${it.hdmi} parent=${it.parentId} label=${it.label} custom=${it.customLabel} hidden=${it.hidden} connected=${it.connected}") }
        }
        return InputRules.build(raw).ifEmpty { DevInputs.list() }
    }

    /** Shows [input] full screen in the TV's own TV app. Returns false when nothing on the device can. */
    fun switchTo(input: HdmiInput, from: View? = null): Boolean {
        if (input.fake) return DevInputs.open(context, input)
        val intent = Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input.id))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent, from?.let { ActivityOptions.makeScaleUpAnimation(it, 0, 0, it.width, it.height).toBundle() })
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun connected(id: String): Boolean {
        val state = try { tvm?.getInputState(id) } catch (_: RuntimeException) { null } ?: return false
        return state == TvInputManager.INPUT_STATE_CONNECTED || state == TvInputManager.INPUT_STATE_CONNECTED_STANDBY
    }

    private fun publish() {
        val l = list()
        main.post { onChange(l) }
    }

    companion object {
        const val TAG = "HearthInputs"
    }
}
