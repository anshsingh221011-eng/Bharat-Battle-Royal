package com.example.game.engine

import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

/**
 * Lifecycle-aware AndroidView wrapper around GLSurfaceView hosting [BharatGlRenderer].
 * Supports resolution scaling, touch-drag camera orbit, and graceful EGL pause/resume.
 */
@Composable
fun BharatGlView(
    renderer: BharatGlRenderer,
    modifier: Modifier = Modifier,
    resolutionScale: Float = 1.0f,
    enableOrbitDrag: Boolean = false,
    onOrbitDrag: ((dx: Float, dy: Float) -> Unit)? = null,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var glViewRef = remember { arrayOfNulls<GLSurfaceView>(1) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef[0]?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef[0]?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewRef[0]?.onPause()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            var lastX = 0f
            var lastY = 0f
            object : GLSurfaceView(context) {
                override fun onTouchEvent(event: MotionEvent): Boolean {
                    if (!enableOrbitDrag || onOrbitDrag == null) return false
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            lastX = event.x
                            lastY = event.y
                            return true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = event.x - lastX
                            val dy = event.y - lastY
                            lastX = event.x
                            lastY = event.y
                            onOrbitDrag(dx, dy)
                            return true
                        }
                    }
                    return super.onTouchEvent(event)
                }
            }.apply {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                glViewRef[0] = this
            }
        },
        update = { view ->
            val clamped = resolutionScale.coerceIn(0.6f, 1.0f)
            if (view.width > 0 && view.height > 0 && clamped < 0.99f) {
                // Safe dynamic resolution scaling via holder surface size
                val targetW = (view.width * clamped).toInt().coerceAtLeast(320)
                val targetH = (view.height * clamped).toInt().coerceAtLeast(240)
                view.holder.setFixedSize(targetW, targetH)
            } else if (view.width > 0 && view.height > 0 && clamped >= 0.99f) {
                view.holder.setSizeFromLayout()
            }
        },
    )
}
