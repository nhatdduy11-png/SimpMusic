// Adapted for Dino Music from realidkroo/Mochy-Music 483fca24, GPL-3.0.
package com.maxrave.simpmusic.expect.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi

// agsl shader plumbing kept behind any, the runtime shader class is api 33 and naming it in a parameter, return type or field made android 8 throw a missing class error at launch even though every call is behind an sdk check, so shaders travel as any and only these helpers, each annotated and invoked only inside a version check, ever name the real type

@RequiresApi(33)
internal fun createAgslShader(source: String): Any = RuntimeShader(source)

@RequiresApi(33)
internal fun Any.setAgslUniform(name: String, value: Float) {
    (this as RuntimeShader).setFloatUniform(name, value)
}

@RequiresApi(33)
internal fun Any.setAgslUniform(name: String, first: Float, second: Float) {
    (this as RuntimeShader).setFloatUniform(name, first, second)
}

@RequiresApi(33)
internal fun agslRenderEffect(shader: Any, inputName: String): RenderEffect =
    RenderEffect.createRuntimeShaderEffect(shader as RuntimeShader, inputName)
