package com.ST.Hearth.inputs

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Handler
import android.os.Looper

/** One HDMI input as shown in the rail. */
data class HdmiInput(val id: String, val label: String, val connected: Boolean)

/** Connected and standby-connected sources count as active; disconnected inputs are inactive. */
fun isActiveState(state: Int): Boolean =
    state == TvInputManager.INPUT_STATE_CONNECTED || state == TvInputManager.INPUT_STATE_CONNECTED_STANDBY

/** Lists HDMI inputs and reports connect/disconnect changes live. */
class InputsRepository(private val context: Context, private val onChange: (List<HdmiInput>) -> Unit) {
    private val tvm: TvInputManager? = context.getSystemService(TvInputManager::class.java)
    private val main = Handler(Looper.getMainLooper())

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

    fun hasTuner(): Boolean = tvm?.tvInputList.orEmpty().any { it.type == TvInputInfo.TYPE_TUNER }

    fun tunerInputIds(): List<String> =
        tvm?.tvInputList.orEmpty().filter { it.type == TvInputInfo.TYPE_TUNER }.map { it.id }

    fun list(): List<HdmiInput> {
        val m = tvm ?: return emptyList()
        return m.tvInputList
            .filter { it.type == TvInputInfo.TYPE_HDMI }
            .sortedBy { it.id }
            .map { info ->
                val label = info.loadCustomLabel(context)?.toString()?.takeIf { it.isNotBlank() }
                    ?: info.loadLabel(context)?.toString().orEmpty().ifBlank { "HDMI" }
                HdmiInput(info.id, label, isActiveState(m.getInputState(info.id)))
            }
    }

    private fun publish() {
        val l = list()
        main.post { onChange(l) }
    }
}
