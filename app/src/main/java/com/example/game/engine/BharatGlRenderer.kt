package com.example.game.engine

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.BharatWorldData
import com.example.game.CharacterController
import com.example.game.CustomizationData
import com.example.game.EmoteType
import com.example.game.GameModeType
import com.example.game.GameplayHudSnapshot
import com.example.game.GraphicsSettings
import com.example.game.HeadgearId
import com.example.game.InputCommand
import com.example.game.MovementState
import com.example.game.WeatherMode
import com.example.game.WorldPreferences
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom OpenGL ES 2.0 renderer powering both:
 *  - Full playable 7-district Bharat open world & parkour training facility
 *  - Interactive 3D Character Turntable preview inside Customization screen
 */
class BharatGlRenderer(
    private val turntableMode: Boolean = false,
    private val controller: CharacterController? = null,
    private val onHudSnapshot: ((GameplayHudSnapshot) -> Unit)? = null,
) : GLSurfaceView.Renderer {

    @Volatile var customization: CustomizationData = CustomizationData()
    @Volatile var graphics: GraphicsSettings = GraphicsSettings()
    @Volatile var worldPrefs: WorldPreferences = WorldPreferences()
    @Volatile var paused: Boolean = false
    @Volatile var previewEmote: EmoteType? = null
    @Volatile var previewYawOffsetDeg: Float = 0f

    // Live input state updated from Compose / touch / keyboard
    @Volatile var inputMoveX: Float = 0f
    @Volatile var inputMoveY: Float = 0f
    @Volatile var inputSprint: Boolean = false
    @Volatile var inputCrouch: Boolean = false
    @Volatile private var queuedJump: Boolean = false
    @Volatile private var queuedVault: Boolean = false

    fun queueJump() { queuedJump = true }
    fun queueVault() { queuedVault = true }

    private var program = 0
    private var uMvpHandle = 0
    private var uModelHandle = 0
    private var uLightDirHandle = 0
    private var uFogColorHandle = 0
    private var uFogDensityHandle = 0
    private var uTintHandle = 0
    private var uTimeHandle = 0
    private var aPosHandle = 0
    private var aNormalHandle = 0
    private var aColorHandle = 0
    private var aEmissiveHandle = 0

    private lateinit var worldBuffer: FloatBuffer
    private var worldVertexCount = 0
    private lateinit var cubeBuffer: FloatBuffer
    private var cubeVertexCount = 0
    private lateinit var ringBuffer: FloatBuffer
    private var ringVertexCount = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = System.nanoTime()
    private var animTime = 0f
    private var fpsTimer = 0f
    private var fpsFrames = 0
    private var currentFps = 0
    private var hudEmitTimer = 0f
    private var aspect = 1f

    // Pre-allocated rain particle positions
    private val rainCount = 90
    private val rainX = FloatArray(rainCount) { (it * 37 % 40) - 20f }
    private val rainY = FloatArray(rainCount) { (it * 17 % 20).toFloat() }
    private val rainZ = FloatArray(rainCount) { (it * 29 % 40) - 20f }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpHandle = GLES20.glGetUniformLocation(program, "uMvp")
        uModelHandle = GLES20.glGetUniformLocation(program, "uModel")
        uLightDirHandle = GLES20.glGetUniformLocation(program, "uLightDir")
        uFogColorHandle = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensityHandle = GLES20.glGetUniformLocation(program, "uFogDensity")
        uTintHandle = GLES20.glGetUniformLocation(program, "uTint")
        uTimeHandle = GLES20.glGetUniformLocation(program, "uTime")
        aPosHandle = GLES20.glGetAttribLocation(program, "aPos")
        aNormalHandle = GLES20.glGetAttribLocation(program, "aNormal")
        aColorHandle = GLES20.glGetAttribLocation(program, "aColor")
        aEmissiveHandle = GLES20.glGetAttribLocation(program, "aEmissive")

        if (!turntableMode) {
            val (wb, wc) = GlMeshBuilder.buildStaticWorld()
            worldBuffer = wb
            worldVertexCount = wc
            val (rb, rc) = GlMeshBuilder.buildRing()
            ringBuffer = rb
            ringVertexCount = rc
        }
        val (cb, cc) = GlMeshBuilder.buildUnitCube()
        cubeBuffer = cb
        cubeVertexCount = cc
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = if (height > 0) width.toFloat() / height.toFloat() else 1f
        updateProjection(56f)
    }

    private fun updateProjection(fovDeg: Float) {
        val farPlane = graphics.viewDistance.coerceIn(70f, 280f) + 60f
        Matrix.perspectiveM(projMatrix, 0, fovDeg, aspect, 0.35f, farPlane)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs

        if (!paused) {
            animTime += dt
        }

        // FPS accounting
        fpsFrames++
        fpsTimer += dt
        if (fpsTimer >= 0.5f) {
            currentFps = (fpsFrames / fpsTimer).toInt()
            fpsFrames = 0
            fpsTimer = 0f
        }

        // Dynamic sky + lighting colors from time-of-day & weather
        val atm = computeAtmosphere()
        val skyR = atm[0]; val skyG = atm[1]; val skyB = atm[2]
        val sunX = atm[3]; val sunY = atm[4]; val sunZ = atm[5]
        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDirHandle, sunX, sunY, sunZ)
        GLES20.glUniform3f(uFogColorHandle, skyR, skyG, skyB)
        val fogBase = when (worldPrefs.weatherMode) {
            WeatherMode.CLEAR -> 0.0055f
            WeatherMode.DUSK -> 0.0075f
            WeatherMode.MIST -> 0.0155f
            WeatherMode.MONSOON -> 0.0135f
        }
        val viewFactor = 140f / graphics.viewDistance.coerceAtLeast(70f)
        GLES20.glUniform1f(uFogDensityHandle, if (turntableMode) 0.002f else fogBase * viewFactor)
        GLES20.glUniform1f(uTimeHandle, animTime)

        if (turntableMode) {
            renderTurntable()
            return
        }

        val ctrl = controller ?: return
        if (!paused) {
            val cmd = InputCommand(
                moveX = inputMoveX,
                moveY = inputMoveY,
                sprintHeld = inputSprint,
                jumpPressed = queuedJump,
                crouchHeld = inputCrouch,
                vaultPressed = queuedVault,
            )
            queuedJump = false
            queuedVault = false
            ctrl.step(dt, cmd)
        }

        // Dynamic FOV boost when sprinting/sliding for crisp speed feel
        val targetFov = when (ctrl.state) {
            MovementState.SPRINT -> 64f
            MovementState.SLIDE -> 68f
            else -> 56f
        }
        updateProjection(targetFov)

        val cam = ctrl.computeCameraPosition(desiredDistance = 7.4f, lookHeight = 1.65f)
        Matrix.setLookAtM(viewMatrix, 0, cam[0], cam[1], cam[2], cam[3], cam[4], cam[5], 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Single batched draw call for the entire 7-district Bharat world
        Matrix.setIdentityM(modelMatrix, 0)
        drawBatch(worldBuffer, worldVertexCount, 1f, 1f, 1f, 1f)

        // 2. Animated rippling Banaras river surface
        renderWaterSurface()

        // 3. Glowing Training Facility checkpoints & beacon
        if (ctrl.gameMode == GameModeType.TRAINING || ctrl.currentDistrict.name == "TRAINING") {
            renderCheckpoints(ctrl.activeCheckpointIndex)
        }

        // 4. Articulated 3D Third-Person Player Character + Drop Shadow
        renderCharacter(
            px = ctrl.x, py = ctrl.y, pz = ctrl.z,
            yawDeg = ctrl.yawDeg,
            moveState = ctrl.state,
            emote = ctrl.activeEmote,
            phase = ctrl.animTimeSec,
            showShadow = graphics.shadowQuality >= 1,
        )

        // 5. Weather particles (Monsoon Rain scaled by Effects quality)
        if (worldPrefs.weatherMode == WeatherMode.MONSOON && graphics.effectsQuality >= 1) {
            renderRain(ctrl.x, ctrl.z, dt)
        }

        // Emit HUD snapshot ~20Hz to keep Compose UI buttery & allocation-light
        hudEmitTimer += dt
        if (hudEmitTimer >= 0.05f) {
            hudEmitTimer = 0f
            onHudSnapshot?.invoke(ctrl.snapshot(currentFps))
        }
    }

    private fun renderTurntable() {
        Matrix.setLookAtM(viewMatrix, 0, 0f, 1.85f, 4.15f, 0f, 1.05f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Studio pedestal disk + glowing saffron trim ring
        drawCubeAt(0f, -0.14f, 0f, 2.3f, 0.28f, 2.3f, 0xFF142038.toInt())
        drawCubeAt(0f, 0.02f, 0f, 1.9f, 0.05f, 1.9f, customization.accentColor.argb)
        drawCubeAt(0f, -0.02f, -3.2f, 10f, 6f, 0.2f, 0xFF0C1526.toInt())

        val yaw = (animTime * 22f + previewYawOffsetDeg) % 360f
        renderCharacter(
            px = 0f, py = 0.05f, pz = 0f,
            yawDeg = yaw,
            moveState = if (previewEmote != null) MovementState.EMOTE else MovementState.IDLE,
            emote = previewEmote,
            phase = animTime,
            showShadow = true,
        )
    }

    private fun renderWaterSurface() {
        for (w in BharatWorldData.waterVolumes) {
            val waveY = w.surfaceY + sin(animTime * 2.2f) * 0.05f
            val cx = (w.minX + w.maxX) * 0.5f
            val cz = (w.minZ + w.maxZ) * 0.5f
            val sx = w.maxX - w.minX
            val sz = w.maxZ - w.minZ
            drawCubeAt(cx, waveY - 0.1f, cz, sx, 0.2f, sz, 0xFF0D8B99.toInt(), alpha = 0.80f)
        }
    }

    private fun renderCheckpoints(activeIdx: Int) {
        BharatWorldData.checkpoints.forEach { cp ->
            val isNext = cp.index == activeIdx
            val isCleared = cp.index < activeIdx
            if (!isNext && !isCleared) return@forEach

            val pulse = 1.0f + 0.08f * sin(animTime * 5.0f)
            val color = if (isNext) 0xFF00D1B2.toInt() else 0xFF2ED573.toInt()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, cp.x, cp.y + 1.0f, cp.z)
            Matrix.rotateM(modelMatrix, 0, animTime * if (isNext) 70f else 20f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, pulse, pulse, pulse)
            drawBatch(
                ringBuffer, ringVertexCount,
                Color.red(color) / 255f,
                Color.green(color) / 255f,
                Color.blue(color) / 255f,
                if (isNext) 0.92f else 0.45f,
            )

            // Sky beacon column for active checkpoint so navigation is crystal clear
            if (isNext) {
                drawCubeAt(cp.x, cp.y + 7.5f, cp.z, 0.45f, 14f, 0.45f, 0xFF00E5C4.toInt(), alpha = 0.28f)
            }
        }
    }

    private fun renderCharacter(
        px: Float, py: Float, pz: Float,
        yawDeg: Float,
        moveState: MovementState,
        emote: EmoteType?,
        phase: Float,
        showShadow: Boolean,
    ) {
        val outfit = customization.outfit
        val accent = customization.accentColor.argb
        val skin = 0xFFC6865A.toInt()
        val shoes = 0xFF1A1D24.toInt()

        // Drop shadow blob beneath player feet
        if (showShadow && moveState != MovementState.SWIM) {
            drawCubeAt(px, maxOf(0.04f, py + 0.03f), pz, 0.95f, 0.04f, 0.95f, 0xFF000000.toInt(), alpha = 0.32f)
        }

        val strideFreq = when (moveState) {
            MovementState.SPRINT -> 13f
            MovementState.RUN -> 9.5f
            MovementState.WALK -> 6.0f
            MovementState.SWIM -> 5.0f
            MovementState.CLIMB -> 8.0f
            else -> 2.0f
        }
        val strideAmp = when (moveState) {
            MovementState.SPRINT -> 42f
            MovementState.RUN -> 30f
            MovementState.WALK -> 18f
            MovementState.JUMP -> 26f
            MovementState.CLIMB -> 34f
            MovementState.SWIM -> 28f
            else -> 2f
        }
        val swing = sin(phase * strideFreq) * strideAmp
        val bob = when (moveState) {
            MovementState.SPRINT, MovementState.RUN -> abs(sin(phase * strideFreq)) * 0.09f
            MovementState.IDLE -> sin(phase * 2.4f) * 0.025f
            else -> 0f
        }

        val bodyPitch = when (moveState) {
            MovementState.SLIDE -> -55f
            MovementState.SPRINT -> 16f
            MovementState.RUN -> 8f
            MovementState.SWIM -> 72f
            MovementState.VAULT -> 28f
            else -> 0f
        }
        val verticalShift = when {
            moveState == MovementState.CROUCH -> -0.35f
            moveState == MovementState.SLIDE -> -0.48f
            emote == EmoteType.MEDITATE -> -0.42f
            emote == EmoteType.VICTORY -> abs(sin(phase * 7f)) * 0.28f
            else -> bob
        }

        val legLRot = if (moveState == MovementState.CROUCH || emote == EmoteType.MEDITATE) 45f else swing
        val legRRot = if (moveState == MovementState.CROUCH || emote == EmoteType.MEDITATE) -30f else -swing
        var armLRot = -swing
        var armRRot = swing
        var armLZ = 0f
        var armRZ = 0f

        when (emote) {
            EmoteType.WAVE -> {
                armRRot = -150f
                armRZ = sin(phase * 12f) * 18f - 18f
            }
            EmoteType.NAMASTE -> {
                armLRot = -70f; armRRot = -70f
                armLZ = -18f; armRZ = 18f
            }
            EmoteType.VICTORY -> {
                armLRot = -155f; armRRot = -155f
                armLZ = 20f; armRZ = -20f
            }
            EmoteType.FLEX -> {
                armLRot = -95f; armRRot = -95f
                armLZ = 40f; armRZ = -40f
            }
            EmoteType.MEDITATE -> {
                armLRot = -35f; armRRot = -35f
            }
            null -> {}
        }

        val rootMatrix = FloatArray(16)
        Matrix.setIdentityM(rootMatrix, 0)
        Matrix.translateM(rootMatrix, 0, px, py + verticalShift, pz)
        Matrix.rotateM(rootMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(rootMatrix, 0, bodyPitch, 1f, 0f, 0f)

        // Left & Right Legs + boots
        drawPart(rootMatrix, -0.17f, 0.72f, 0f, legLRot, 0f, 0f, -0.34f, 0.24f, 0.68f, 0.26f, outfit.pantsColor)
        drawPart(rootMatrix, -0.17f, 0.72f, 0f, legLRot, 0f, 0f, -0.68f, 0.26f, 0.16f, 0.34f, shoes)
        drawPart(rootMatrix, 0.17f, 0.72f, 0f, legRRot, 0f, 0f, -0.34f, 0.24f, 0.68f, 0.26f, outfit.pantsColor)
        drawPart(rootMatrix, 0.17f, 0.72f, 0f, legRRot, 0f, 0f, -0.68f, 0.26f, 0.16f, 0.34f, shoes)

        // Torso + tactical belt + diagonal scarf/trim
        drawPart(rootMatrix, 0f, 1.08f, 0f, 0f, 0f, 0f, 0f, 0.62f, 0.72f, 0.36f, outfit.torsoColor)
        drawPart(rootMatrix, 0f, 0.78f, 0f, 0f, 0f, 0f, 0f, 0.65f, 0.14f, 0.39f, outfit.trimColor)
        // Tactical backpack on back (+Z facing backward when forward is -Z)
        drawPart(rootMatrix, 0f, 1.12f, 0.25f, 0f, 0f, 0f, 0f, 0.44f, 0.50f, 0.20f, 0xFF1F2B3E.toInt())
        drawPart(rootMatrix, 0f, 1.24f, 0.36f, 0f, 0f, 0f, 0f, 0.28f, 0.10f, 0.05f, accent)

        // Left & Right Arms
        drawPart(rootMatrix, -0.43f, 1.38f, 0f, armLRot, armLZ, 0f, -0.26f, 0.21f, 0.62f, 0.22f, outfit.torsoColor)
        drawPart(rootMatrix, -0.43f, 1.38f, 0f, armLRot, armLZ, 0f, -0.58f, 0.17f, 0.18f, 0.18f, skin)
        drawPart(rootMatrix, 0.43f, 1.38f, 0f, armRRot, armRZ, 0f, -0.26f, 0.21f, 0.62f, 0.22f, outfit.torsoColor)
        drawPart(rootMatrix, 0.43f, 1.38f, 0f, armRRot, armRZ, 0f, -0.58f, 0.17f, 0.18f, 0.18f, skin)

        // Head + stylized hair/eyes
        drawPart(rootMatrix, 0f, 1.66f, 0f, 0f, 0f, 0f, 0f, 0.42f, 0.42f, 0.42f, skin)
        drawPart(rootMatrix, 0f, 1.84f, 0.02f, 0f, 0f, 0f, 0f, 0.44f, 0.15f, 0.44f, 0xFF1A1412.toInt())

        // Headgear options
        when (customization.headgear) {
            HeadgearId.VISOR -> {
                drawPart(rootMatrix, 0f, 1.69f, -0.22f, 0f, 0f, 0f, 0f, 0.38f, 0.12f, 0.08f, accent)
            }
            HeadgearId.TURBAN -> {
                drawPart(rootMatrix, 0f, 1.90f, 0f, 0f, 0f, 0f, 0f, 0.52f, 0.24f, 0.52f, accent)
                drawPart(rootMatrix, 0f, 1.98f, -0.20f, 0f, 0f, 0f, 0f, 0.18f, 0.14f, 0.12f, outfit.trimColor)
            }
            HeadgearId.CAP -> {
                drawPart(rootMatrix, 0f, 1.89f, 0f, 0f, 0f, 0f, 0f, 0.46f, 0.16f, 0.46f, accent)
                drawPart(rootMatrix, 0f, 1.83f, -0.28f, 0f, 0f, 0f, 0f, 0.38f, 0.05f, 0.20f, 0xFF121826.toInt())
            }
            HeadgearId.BANDANA -> {
                drawPart(rootMatrix, 0f, 1.77f, 0f, 0f, 0f, 0f, 0f, 0.45f, 0.10f, 0.45f, accent)
            }
            HeadgearId.NONE -> {
                drawPart(rootMatrix, 0f, 1.69f, -0.21f, 0f, 0f, 0f, 0f, 0.24f, 0.06f, 0.04f, 0xFF1B1B22.toInt())
            }
        }
    }

    private fun renderRain(px: Float, pz: Float, dt: Float) {
        val activeCount = if (graphics.effectsQuality >= 3) rainCount else 45
        for (i in 0 until activeCount) {
            rainY[i] -= dt * 26f
            if (rainY[i] < 0f) rainY[i] = 18f
            val rx = px + rainX[i]
            val rz = pz + rainZ[i]
            drawCubeAt(rx, rainY[i], rz, 0.05f, 1.3f, 0.05f, 0xFFB8E2FF.toInt(), alpha = 0.42f)
        }
    }

    private fun drawPart(
        parent: FloatArray,
        pivX: Float, pivY: Float, pivZ: Float,
        rotX: Float, rotZ: Float,
        offX: Float, offY: Float,
        sx: Float, sy: Float, sz: Float,
        argb: Int,
    ) {
        Matrix.translateM(modelMatrix, 0, parent, 0, pivX, pivY, pivZ)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.translateM(modelMatrix, 0, offX, offY, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawBatch(
            cubeBuffer, cubeVertexCount,
            Color.red(argb) / 255f,
            Color.green(argb) / 255f,
            Color.blue(argb) / 255f,
            1f,
        )
    }

    private fun drawCubeAt(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        argb: Int,
        alpha: Float = 1f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawBatch(
            cubeBuffer, cubeVertexCount,
            Color.red(argb) / 255f,
            Color.green(argb) / 255f,
            Color.blue(argb) / 255f,
            alpha,
        )
    }

    private fun drawBatch(buf: FloatBuffer, count: Int, r: Float, g: Float, b: Float, a: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(uTintHandle, r, g, b, a)

        val stride = VertexBatch.STRIDE_BYTES
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPosHandle)
        GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aNormalHandle)
        GLES20.glVertexAttribPointer(aNormalHandle, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(aColorHandle)
        GLES20.glVertexAttribPointer(aColorHandle, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(9)
        GLES20.glEnableVertexAttribArray(aEmissiveHandle)
        GLES20.glVertexAttribPointer(aEmissiveHandle, 1, GLES20.GL_FLOAT, false, stride, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
    }

    private fun computeAtmosphere(): FloatArray {
        val h = worldPrefs.timeOfDayHours
        val isNight = h < 5.5f || h > 19.5f
        val isDusk = worldPrefs.weatherMode == WeatherMode.DUSK || (h in 16.0f..19.5f) || (h in 5.5f..7.5f)
        val isMonsoon = worldPrefs.weatherMode == WeatherMode.MONSOON
        val isMist = worldPrefs.weatherMode == WeatherMode.MIST

        val sky = when {
            turntableMode -> floatArrayOf(0.05f, 0.09f, 0.17f)
            isMonsoon -> floatArrayOf(0.24f, 0.30f, 0.38f)
            isNight -> floatArrayOf(0.05f, 0.08f, 0.18f)
            isMist -> floatArrayOf(0.62f, 0.72f, 0.78f)
            isDusk -> floatArrayOf(0.82f, 0.50f, 0.34f) // Warm Bharat golden hour!
            else -> floatArrayOf(0.45f, 0.72f, 0.92f)
        }
        val sunAngle = ((h - 6f) / 12f) * Math.PI.toFloat()
        val sunX = cos(sunAngle) * 0.7f
        val sunY = maxOf(0.35f, sin(sunAngle) * 0.9f)
        val sunZ = 0.55f
        return floatArrayOf(sky[0], sky[1], sky[2], sunX, sunY, sunZ)
    }

    private fun createProgram(vsCode: String, fsCode: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsCode)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsCode)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute float aEmissive;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            varying float vEmissive;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize((uModel * vec4(aNormal, 0.0)).xyz);
                vColor = aColor;
                vEmissive = aEmissive;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec4 uTint;
            uniform float uTime;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            varying float vEmissive;
            void main() {
                vec3 baseColor = vColor * uTint.rgb;
                // Subtle architectural world-space checker variation to avoid flat greybox look
                float tile = mod(floor(vWorldPos.x * 0.5) + floor(vWorldPos.z * 0.5) + floor(vWorldPos.y * 0.5), 2.0);
                baseColor *= mix(0.95, 1.04, tile);

                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                float ndl = max(dot(n, l), 0.0);
                float hemi = 0.5 + 0.5 * n.y;
                vec3 ambient = mix(vec3(0.28, 0.24, 0.30), vec3(0.55, 0.60, 0.68), hemi);
                vec3 lit = baseColor * (ambient + vec3(0.85, 0.78, 0.68) * ndl * 0.72);
                vec3 color = mix(lit, baseColor * 1.15, vEmissive);

                // Smooth exponential fog into horizon sky color
                float dist = length(vWorldPos);
                float f = dist * uFogDensity * 0.52;
                float fog = 1.0 - exp(-(f * f));
                vec3 finalColor = mix(color, uFogColor, clamp(fog, 0.0, 0.92));
                gl_FragColor = vec4(finalColor, uTint.a);
            }
        """
    }
}
