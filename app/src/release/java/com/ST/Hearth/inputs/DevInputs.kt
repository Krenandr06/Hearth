package com.ST.Hearth.inputs

import android.content.Context

/** Release builds never show stand-in inputs. */
object DevInputs {
    fun list(): List<HdmiInput> = emptyList()

    @Suppress("UNUSED_PARAMETER")
    fun open(context: Context, input: HdmiInput): Boolean = false
}
