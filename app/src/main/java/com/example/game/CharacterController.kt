package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class InputCommand(
    val moveX: Float = 0f,     // -1 left .. +1 right (camera relative)
    val moveY: Float = 0f,     // -1 back .. +1 forward (camera relative)
    val sprintHeld: Boolean = false,
    val jumpPressed: Boolean = false,
    val crouchHeld: Boolean = false,
    val vaultPressed: Boolean = false,
)

/**
 * Real third-person character physics and movement state machine.
 * Handles walk, run, sprint, jump (with coyote time + jump buffer), crouch, slide,
 * vault, climb, swimming buoyancy, camera orbit smoothing, district tracking,
 * and parkour checkpoint course timing.
 */
class CharacterController(
    val gameMode: GameModeType,
    initialDistrict: DistrictId = DistrictId.TRAINING,
) {
    var x: Float = initialDistrict.spawnX
        private set
    var y: Float = initialDistrict.spawnY
        private set
    var z: Float = initialDistrict.spawnZ
        private set

    var vx: Float = 0f
        private set
    var vy: Float = 0f
        private set
    var vz: Float = 0f
        private set

    var yawDeg: Float = initialDistrict.spawnYawDeg
        private set
    var cameraYawDeg: Float = initialDistrict.spawnYawDeg
        private set
    var cameraPitchDeg: Float = 20f
        private set

    var stamina: Float = 1f
        private set
    var grounded: Boolean = true
        private set
    var inWater: Boolean = false
        private set

    var state: MovementState = MovementState.IDLE
        private set
    var activeEmote: EmoteType? = null
        private set
    var animTimeSec: Float = 0f
        private set

    var currentDistrict: DistrictId = initialDistrict
        private set
    var activeCheckpointIndex: Int = 0
        private set
    var courseTimerSec: Float = 0f
        private set
    var courseStarted: Boolean = false
        private set
    var courseCompleted: Boolean = false
        private set
    var totalDistanceMeters: Float = 0f
        private set
    var peakSprintSpeed: Float = 0f
        private set
    var contextualAction: String? = null
        private set

    private var coyoteTimer: Float = 0f
    private var jumpBufferTimer: Float = 0f
    private var slideTimer: Float = 0f
    private var vaultTimer: Float = 0f
    private var vaultTargetX: Float = 0f
    private var vaultTargetY: Float = 0f
    private var vaultTargetZ: Float = 0f
    private var emoteTimer: Float = 0f
    private var prevSprintIntent: Boolean = false

    val playerRadius = 0.52f
    val standingHeight = 1.85f
    val crouchedHeight = 0.95f

    var onCheckpointCleared: ((Int) -> Unit)? = null
    var onCourseCompleted: ((TrainingResults) -> Unit)? = null
    var onDistrictEntered: ((DistrictId) -> Unit)? = null
    var onMovementAction: ((MovementState) -> Unit)? = null

    fun teleportToDistrict(district: DistrictId) {
        x = district.spawnX
        y = district.spawnY
        z = district.spawnZ
        vx = 0f; vy = 0f; vz = 0f
        yawDeg = district.spawnYawDeg
        cameraYawDeg = district.spawnYawDeg
        state = MovementState.IDLE
        grounded = true
        inWater = false
        activeEmote = null
        slideTimer = 0f
        vaultTimer = 0f
        currentDistrict = district
        onDistrictEntered?.invoke(district)
    }

    fun restartCourse() {
        teleportToDistrict(DistrictId.TRAINING)
        activeCheckpointIndex = 0
        courseTimerSec = 0f
        courseStarted = false
        courseCompleted = false
        stamina = 1f
    }

    fun orbitCamera(deltaYawDeg: Float, deltaPitchDeg: Float, sensitivity: Float, invertY: Boolean) {
        cameraYawDeg = (cameraYawDeg + deltaYawDeg * sensitivity) % 360f
        val pitchSign = if (invertY) -1f else 1f
        cameraPitchDeg = (cameraPitchDeg + deltaPitchDeg * sensitivity * pitchSign).coerceIn(-10f, 58f)
    }

    fun triggerEmote(emote: EmoteType) {
        if (!grounded || inWater) return
        activeEmote = emote
        emoteTimer = emote.durationSec
        state = MovementState.EMOTE
        vx = 0f; vz = 0f
        onMovementAction?.invoke(MovementState.EMOTE)
    }

    fun step(dtRaw: Float, input: InputCommand) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        animTimeSec += dt

        val prevX = x
        val prevZ = z

        // Check active emote interruption on movement/jump
        if (activeEmote != null) {
            emoteTimer -= dt
            if (emoteTimer <= 0f || hypot(input.moveX, input.moveY) > 0.2f || input.jumpPressed) {
                activeEmote = null
                emoteTimer = 0f
            } else {
                state = MovementState.EMOTE
                return
            }
        }

        // Update timers
        if (input.jumpPressed) jumpBufferTimer = 0.14f else jumpBufferTimer = max(0f, jumpBufferTimer - dt)
        if (grounded) coyoteTimer = 0.14f else coyoteTimer = max(0f, coyoteTimer - dt)

        // Vault smooth interpolation phase
        if (vaultTimer > 0f) {
            vaultTimer -= dt
            val blend = (dt * 10f).coerceAtMost(1f)
            x += (vaultTargetX - x) * blend
            y += (vaultTargetY - y) * blend
            z += (vaultTargetZ - z) * blend
            vy = 0f
            state = MovementState.VAULT
            if (vaultTimer <= 0f) {
                grounded = false
            }
            updateDistrictAndCourse(dt, prevX, prevZ)
            return
        }

        // Determine water volume
        val water = BharatWorldData.isPointInWater(x, z)
        inWater = water != null && y <= water.surfaceY + 0.15f

        // Compute camera-relative horizontal input vector
        val yawRad = Math.toRadians(cameraYawDeg.toDouble())
        val fwdX = -sin(yawRad).toFloat()
        val fwdZ = -cos(yawRad).toFloat()
        val rightX = cos(yawRad).toFloat()
        val rightZ = -sin(yawRad).toFloat()

        val rawMag = hypot(input.moveX, input.moveY).coerceAtMost(1f)
        val wishX = (rightX * input.moveX + fwdX * input.moveY)
        val wishZ = (rightZ * input.moveX + fwdZ * input.moveY)
        val wishLen = hypot(wishX, wishZ)
        val dirX = if (wishLen > 0.001f) wishX / wishLen else 0f
        val dirZ = if (wishLen > 0.001f) wishZ / wishLen else 0f

        // Start course timer on first move in training mode
        if (gameMode == GameModeType.TRAINING && !courseStarted && !courseCompleted && rawMag > 0.2f) {
            courseStarted = true
        }

        // Detect contextual nearby obstacle for Vault / Climb prompt
        val nearbyObstacle = findNearbyActionObstacle(dirX, dirZ)
        contextualAction = when {
            nearbyObstacle?.kind == ObstacleKind.VAULTABLE -> "VAULT"
            nearbyObstacle?.kind == ObstacleKind.CLIMBABLE -> "CLIMB"
            inWater -> "SWIM UP"
            else -> null
        }

        // Handle explicit Vault / Climb trigger
        if (input.vaultPressed && nearbyObstacle != null) {
            val topY = nearbyObstacle.maxY
            if (nearbyObstacle.kind == ObstacleKind.VAULTABLE) {
                vaultTimer = 0.26f
                vaultTargetX = x + dirX * (playerRadius * 2f + 1.8f)
                vaultTargetY = topY + 0.35f
                vaultTargetZ = z + dirZ * (playerRadius * 2f + 1.8f)
                state = MovementState.VAULT
                onMovementAction?.invoke(MovementState.VAULT)
                return
            } else if (nearbyObstacle.kind == ObstacleKind.CLIMBABLE) {
                vy = 7.4f
                y = min(topY + 0.25f, y + 0.9f)
                grounded = false
                state = MovementState.CLIMB
                onMovementAction?.invoke(MovementState.CLIMB)
            }
        }

        // Slide initiation: moving fast + tapping crouch
        val horizSpeed = hypot(vx, vz)
        val canSlide = grounded && !inWater && input.crouchHeld && slideTimer <= 0f && horizSpeed > 5.8f
        if (canSlide) {
            slideTimer = 0.58f
            stamina = (stamina - 0.14f).coerceAtLeast(0f)
            onMovementAction?.invoke(MovementState.SLIDE)
        }
        if (slideTimer > 0f) {
            slideTimer -= dt
            if (!input.crouchHeld && slideTimer < 0.25f) slideTimer = 0f
        }

        // Sprint & stamina logic
        val wantsSprint = input.sprintHeld && rawMag > 0.35f && !input.crouchHeld && !inWater && stamina > 0.05f
        val targetSpeed = when {
            inWater -> 4.6f * rawMag
            slideTimer > 0f -> 10.6f
            input.crouchHeld -> 3.6f * rawMag
            wantsSprint -> 10.8f * rawMag
            rawMag > 0.65f -> 7.1f * rawMag
            else -> 3.8f * rawMag
        }
        if (wantsSprint && slideTimer <= 0f) {
            stamina = (stamina - dt * 0.18f).coerceAtLeast(0f)
        } else {
            stamina = (stamina + dt * 0.24f).coerceAtMost(1f)
        }
        prevSprintIntent = wantsSprint

        // Smooth acceleration & deceleration
        val accel = when {
            slideTimer > 0f -> 3.0f
            inWater -> 5.0f
            grounded -> 14.0f
            else -> 5.5f
        }
        val targetVx = if (slideTimer > 0f) {
            val slideSpeed = max(horizSpeed, 9.2f) * 0.99f
            val fLen = max(0.001f, hypot(vx, vz))
            (vx / fLen) * slideSpeed
        } else dirX * targetSpeed
        val targetVz = if (slideTimer > 0f) {
            val slideSpeed = max(horizSpeed, 9.2f) * 0.99f
            val fLen = max(0.001f, hypot(vx, vz))
            (vz / fLen) * slideSpeed
        } else dirZ * targetSpeed

        vx += (targetVx - vx) * min(1f, accel * dt)
        vz += (targetVz - vz) * min(1f, accel * dt)

        // Smooth character facing toward movement vector
        val newHorizSpeed = hypot(vx, vz)
        if (newHorizSpeed > 0.45f) {
            val targetYaw = Math.toDegrees(atan2(-vx.toDouble(), -vz.toDouble())).toFloat()
            val delta = wrapAngleDeg(targetYaw - yawDeg)
            yawDeg += delta * min(1f, dt * 12f)
        }

        // Jump & buoyancy
        if (inWater && water != null) {
            val buoyancyTargetY = water.surfaceY - 0.55f
            val diff = buoyancyTargetY - y
            vy += (diff * 9f - vy * 4f) * dt
            if (input.jumpPressed) vy = 4.2f
            grounded = false
        } else {
            if (jumpBufferTimer > 0f && coyoteTimer > 0f) {
                vy = 8.9f
                grounded = false
                coyoteTimer = 0f
                jumpBufferTimer = 0f
                slideTimer = 0f
                onMovementAction?.invoke(MovementState.JUMP)
            }
            // Gravity
            vy -= 21.5f * dt
        }

        // Integrate horizontal with AABB collision
        val activeHeight = if (input.crouchHeld || slideTimer > 0f) crouchedHeight else standingHeight
        moveHorizontalWithCollision(vx * dt, 0f, activeHeight)
        moveHorizontalWithCollision(0f, vz * dt, activeHeight)

        // Integrate vertical with floor & rooftop landing
        val prevY = y
        y += vy * dt
        val groundLevel = resolveGroundSupport(x, y, z, prevY)
        if (y <= groundLevel) {
            y = groundLevel
            vy = 0f
            grounded = true
        } else {
            grounded = false
        }

        // World boundary clamp
        val bound = BharatWorldData.WORLD_HALF_EXTENT - 4f
        x = x.coerceIn(-bound, bound)
        z = z.coerceIn(-bound, bound)

        // Track peak sprint speed
        val currentSpeed = hypot(vx, vz)
        if (currentSpeed > peakSprintSpeed) peakSprintSpeed = currentSpeed

        // Resolve animation movement state
        state = when {
            activeEmote != null -> MovementState.EMOTE
            inWater -> MovementState.SWIM
            vaultTimer > 0f -> MovementState.VAULT
            state == MovementState.CLIMB && !grounded && vy > 1.2f -> MovementState.CLIMB
            slideTimer > 0f -> MovementState.SLIDE
            !grounded -> MovementState.JUMP
            input.crouchHeld -> MovementState.CROUCH
            currentSpeed > 8.6f -> MovementState.SPRINT
            currentSpeed > 5.0f -> MovementState.RUN
            currentSpeed > 0.6f -> MovementState.WALK
            else -> MovementState.IDLE
        }

        updateDistrictAndCourse(dt, prevX, prevZ)
    }

    private fun moveHorizontalWithCollision(dx: Float, dz: Float, activeHeight: Float) {
        if (abs(dx) < 0.0001f && abs(dz) < 0.0001f) return
        val nextX = x + dx
        val nextZ = z + dz
        val feetY = y + 0.35f // Allows slight step-up onto low ghats / curbs
        val headY = y + activeHeight

        var blocked = false
        for (b in BharatWorldData.solidBlocks) {
            if (headY <= b.minY + 0.05f || feetY >= b.maxY) continue
            if (nextX + playerRadius > b.minX && nextX - playerRadius < b.maxX &&
                nextZ + playerRadius > b.minZ && nextZ - playerRadius < b.maxZ
            ) {
                // Auto step-up onto low stairs/ghat steps (<= 0.72m)
                if (b.maxY - y <= 0.72f && grounded) {
                    y = b.maxY
                    continue
                }
                // Auto-climb gently when pressing forward against CLIMBABLE blocks
                if (b.kind == ObstacleKind.CLIMBABLE && abs(b.maxY - y) <= 4.4f && !grounded) {
                    vy = max(vy, 5.2f)
                }
                blocked = true
                break
            }
        }
        if (!blocked) {
            x = nextX
            z = nextZ
        } else {
            if (dx != 0f) vx = 0f
            if (dz != 0f) vz = 0f
        }
    }

    private fun resolveGroundSupport(px: Float, py: Float, pz: Float, prevY: Float): Float {
        var bestFloor = 0f
        val water = BharatWorldData.isPointInWater(px, pz)
        if (water != null) bestFloor = water.floorY

        for (b in BharatWorldData.solidBlocks) {
            if (b.kind == ObstacleKind.LOW_SLIDE) continue
            if (px + playerRadius * 0.7f > b.minX && px - playerRadius * 0.7f < b.maxX &&
                pz + playerRadius * 0.7f > b.minZ && pz - playerRadius * 0.7f < b.maxZ
            ) {
                if (prevY >= b.maxY - 0.85f && b.maxY > bestFloor && b.maxY <= py + 0.85f) {
                    bestFloor = b.maxY
                }
            }
        }
        return bestFloor
    }

    private fun findNearbyActionObstacle(dirX: Float, dirZ: Float): WorldBlock? {
        val probeX = x + dirX * 1.4f
        val probeZ = z + dirZ * 1.4f
        var best: WorldBlock? = null
        var bestDist = 2.6f
        for (b in BharatWorldData.solidBlocks) {
            if (b.kind != ObstacleKind.VAULTABLE && b.kind != ObstacleKind.CLIMBABLE) continue
            if (y > b.maxY + 0.3f || y + 2.0f < b.minY) continue
            val cx = probeX.coerceIn(b.minX, b.maxX)
            val cz = probeZ.coerceIn(b.minZ, b.maxZ)
            val dist = hypot(probeX - cx, probeZ - cz)
            if (dist < bestDist) {
                bestDist = dist
                best = b
            }
        }
        return best
    }

    private fun updateDistrictAndCourse(dt: Float, prevX: Float, prevZ: Float) {
        val stepDist = hypot(x - prevX, z - prevZ)
        totalDistanceMeters += stepDist

        val detected = BharatWorldData.detectDistrict(x, z)
        if (detected != currentDistrict) {
            currentDistrict = detected
            onDistrictEntered?.invoke(detected)
        }

        if (gameMode == GameModeType.TRAINING && courseStarted && !courseCompleted) {
            courseTimerSec += dt
            val targetCp = BharatWorldData.checkpoints.getOrNull(activeCheckpointIndex)
            if (targetCp != null) {
                val distXZ = hypot(x - targetCp.x, z - targetCp.z)
                val distY = abs(y - (targetCp.y - 0.8f))
                if (distXZ <= targetCp.radius && distY <= 3.0f) {
                    onCheckpointCleared?.invoke(activeCheckpointIndex)
                    activeCheckpointIndex++
                    if (activeCheckpointIndex >= BharatWorldData.checkpoints.size) {
                        courseCompleted = true
                        val avgSpeed = if (courseTimerSec > 0.1f) totalDistanceMeters / courseTimerSec else 0f
                        onCourseCompleted?.invoke(
                            TrainingResults(
                                completionTimeSec = courseTimerSec,
                                checkpointsCleared = BharatWorldData.checkpoints.size,
                                totalCheckpoints = BharatWorldData.checkpoints.size,
                                isNewPersonalBest = false, // ViewModel computes & saves authoritative PB
                                previousBestSec = null,
                                averageSpeed = avgSpeed,
                            )
                        )
                    }
                }
            }
        }
    }

    fun snapshot(fps: Int): GameplayHudSnapshot {
        val cp = BharatWorldData.checkpoints.getOrNull(activeCheckpointIndex)
        val tutorial = when {
            gameMode == GameModeType.TRAINING && courseCompleted ->
                "Course complete! Tap Restart to beat your personal best."
            gameMode == GameModeType.TRAINING && cp != null ->
                "CP ${cp.index + 1}/${BharatWorldData.checkpoints.size} — ${cp.title}: ${cp.tip}"
            inWater -> "Swimming in Banaras river • Hold Jump to surface"
            contextualAction == "VAULT" -> "Obstacle ahead! Tap VAULT to clear cleanly"
            contextualAction == "CLIMB" -> "Climbable wall ahead! Tap CLIMB to scale up"
            else -> "Exploring ${currentDistrict.displayName} • ${currentDistrict.tagline}"
        }
        return GameplayHudSnapshot(
            x = x,
            y = y,
            z = z,
            yawDeg = yawDeg,
            speed = hypot(vx, vz),
            stamina = stamina,
            movementState = state,
            activeEmote = activeEmote,
            currentDistrict = currentDistrict,
            activeCheckpointIndex = activeCheckpointIndex,
            totalCheckpoints = BharatWorldData.checkpoints.size,
            courseTimerSec = courseTimerSec,
            courseStarted = courseStarted,
            courseCompleted = courseCompleted,
            contextualAction = contextualAction,
            tutorialPrompt = tutorial,
            fps = fps,
            inWater = inWater,
            grounded = grounded,
        )
    }

    private fun wrapAngleDeg(deg: Float): Float {
        var d = deg % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }

    /** Computes collision-clamped camera world position behind the player. */
    fun computeCameraPosition(desiredDistance: Float = 7.4f, lookHeight: Float = 1.65f): FloatArray {
        val yawRad = Math.toRadians(cameraYawDeg.toDouble())
        val pitchRad = Math.toRadians(cameraPitchDeg.toDouble())
        val targetX = x
        val targetY = y + lookHeight
        val targetZ = z

        val dirX = (sin(yawRad) * cos(pitchRad)).toFloat()
        val dirY = sin(pitchRad).toFloat()
        val dirZ = (cos(yawRad) * cos(pitchRad)).toFloat()

        // Step along camera ray to avoid clipping inside buildings
        var safeDist = desiredDistance
        val steps = 8
        for (i in 1..steps) {
            val d = desiredDistance * i / steps
            val cx = targetX + dirX * d
            val cy = targetY + dirY * d
            val cz = targetZ + dirZ * d
            if (cy < 0.6f) {
                safeDist = min(safeDist, d - 0.4f)
                break
            }
            val hit = BharatWorldData.solidBlocks.any {
                it.kind == ObstacleKind.SOLID &&
                    cx in it.minX..it.maxX &&
                    cy in it.minY..it.maxY &&
                    cz in it.minZ..it.maxZ
            }
            if (hit) {
                safeDist = max(2.2f, d - 0.6f)
                break
            }
        }
        return floatArrayOf(
            targetX + dirX * safeDist,
            max(0.75f, targetY + dirY * safeDist),
            targetZ + dirZ * safeDist,
            targetX,
            targetY,
            targetZ,
        )
    }
}
