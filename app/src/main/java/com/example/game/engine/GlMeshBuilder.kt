package com.example.game.engine

import android.graphics.Color
import com.example.game.BharatWorldData
import com.example.game.BlockShape
import com.example.game.WorldBlock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interleaved vertex layout: x, y, z, nx, ny, nz, r, g, b, emissive (10 floats = 40 bytes).
 */
class VertexBatch(initialFloats: Int = 65536) {
    private var data = FloatArray(initialFloats)
    var floatCount = 0
        private set
    val vertexCount: Int get() = floatCount / FLOATS_PER_VERTEX

    fun ensureCapacity(addFloats: Int) {
        if (floatCount + addFloats <= data.size) return
        val nextSize = maxOf(data.size * 2, floatCount + addFloats + 4096)
        data = data.copyOf(nextSize)
    }

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float,
    ) {
        ensureCapacity(FLOATS_PER_VERTEX)
        var i = floatCount
        data[i++] = x; data[i++] = y; data[i++] = z
        data[i++] = nx; data[i++] = ny; data[i++] = nz
        data[i++] = r; data[i++] = g; data[i++] = b
        data[i++] = emissive
        floatCount = i
    }

    fun addTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float,
    ) {
        addVertex(ax, ay, az, nx, ny, nz, r, g, b, emissive)
        addVertex(bx, by, bz, nx, ny, nz, r, g, b, emissive)
        addVertex(cx, cy, cz, nx, ny, nz, r, g, b, emissive)
    }

    fun addQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float,
    ) {
        addTri(ax, ay, az, bx, by, bz, cx, cy, cz, nx, ny, nz, r, g, b, emissive)
        addTri(ax, ay, az, cx, cy, cz, dx, dy, dz, nx, ny, nz, r, g, b, emissive)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        argb: Int,
        emissive: Boolean = false,
    ) {
        val r = Color.red(argb) / 255f
        val g = Color.green(argb) / 255f
        val b = Color.blue(argb) / 255f
        val em = if (emissive) 1f else 0f
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz

        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, r, g, b, em)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, r, g, b, em)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, r, g, b, em)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, r, g, b, em)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, r, g, b, em)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, r, g, b, em)
    }

    fun addPyramid(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        argb: Int,
        emissive: Boolean = false,
    ) {
        val r = Color.red(argb) / 255f
        val g = Color.green(argb) / 255f
        val b = Color.blue(argb) / 255f
        val em = if (emissive) 1f else 0f
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val y0 = cy - hy; val y1 = cy + hy
        val x0 = cx - hx; val x1 = cx + hx
        val z0 = cz - hz; val z1 = cz + hz

        addTri(x0, y0, z1, x1, y0, z1, cx, y1, cz, 0f, 0.5f, 0.86f, r, g, b, em)
        addTri(x1, y0, z1, x1, y0, z0, cx, y1, cz, 0.86f, 0.5f, 0f, r, g, b, em)
        addTri(x1, y0, z0, x0, y0, z0, cx, y1, cz, 0f, 0.5f, -0.86f, r, g, b, em)
        addTri(x0, y0, z0, x0, y0, z1, cx, y1, cz, -0.86f, 0.5f, 0f, r, g, b, em)
    }

    fun addCylinder(
        cx: Float, cy: Float, cz: Float,
        radiusX: Float, height: Float, radiusZ: Float,
        argb: Int,
        segments: Int = 10,
        emissive: Boolean = false,
    ) {
        val r = Color.red(argb) / 255f
        val g = Color.green(argb) / 255f
        val b = Color.blue(argb) / 255f
        val em = if (emissive) 1f else 0f
        val y0 = cy - height * 0.5f
        val y1 = cy + height * 0.5f

        for (i in 0 until segments) {
            val a0 = (i.toDouble() / segments) * 2.0 * PI
            val a1 = ((i + 1).toDouble() / segments) * 2.0 * PI
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            val x0 = cx + c0 * radiusX; val z0 = cz + s0 * radiusZ
            val x1 = cx + c1 * radiusX; val z1 = cz + s1 * radiusZ
            val nx = ((c0 + c1) * 0.5f)
            val nz = ((s0 + s1) * 0.5f)

            addQuad(x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0, nx, 0f, nz, r, g, b, em)
            addTri(cx, y1, cz, x0, y1, z0, x1, y1, z1, 0f, 1f, 0f, r, g, b, em)
        }
    }

    fun toFloatBuffer(): FloatBuffer {
        val bb = ByteBuffer.allocateDirect(floatCount * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data, 0, floatCount)
        fb.position(0)
        return fb
    }

    companion object {
        const val FLOATS_PER_VERTEX = 10
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

object GlMeshBuilder {

    fun buildStaticWorld(): Pair<FloatBuffer, Int> {
        val batch = VertexBatch(120000)

        // Expansive warm sunlit Indian ground plane with carved cutout feeling via elevation
        batch.addQuad(
            -130f, -0.02f, -130f,
            -130f, -0.02f, 130f,
            130f, -0.02f, 130f,
            130f, -0.02f, -130f,
            0f, 1f, 0f,
            0.34f, 0.39f, 0.28f,
            0f,
        )

        // Roads & district plazas slightly above ground to prevent z-fighting
        for (road in BharatWorldData.roads) {
            val r = Color.red(road.color) / 255f
            val g = Color.green(road.color) / 255f
            val b = Color.blue(road.color) / 255f
            val hx = road.sx * 0.5f; val hz = road.sz * 0.5f
            batch.addQuad(
                road.cx - hx, 0.02f, road.cz + hz,
                road.cx + hx, 0.02f, road.cz + hz,
                road.cx + hx, 0.02f, road.cz - hz,
                road.cx - hx, 0.02f, road.cz - hz,
                0f, 1f, 0f,
                r, g, b,
                0f,
            )
        }

        // All architectural & district blocks
        for (block in BharatWorldData.blocks) {
            appendWorldBlock(batch, block)
        }

        return batch.toFloatBuffer() to batch.vertexCount
    }

    private fun appendWorldBlock(batch: VertexBatch, b: WorldBlock) {
        when (b.shape) {
            BlockShape.BOX -> batch.addBox(b.cx, b.cy, b.cz, b.sx, b.sy, b.sz, b.color, b.emissive)
            BlockShape.PYRAMID -> batch.addPyramid(b.cx, b.cy, b.cz, b.sx, b.sy, b.sz, b.color, b.emissive)
            BlockShape.CYLINDER -> batch.addCylinder(b.cx, b.cy, b.cz, b.sx * 0.5f, b.sy, b.sz * 0.5f, b.color, 10, b.emissive)
        }
    }

    fun buildUnitCube(): Pair<FloatBuffer, Int> {
        val batch = VertexBatch(600)
        batch.addBox(0f, 0f, 0f, 1f, 1f, 1f, Color.WHITE, false)
        return batch.toFloatBuffer() to batch.vertexCount
    }

    fun buildRing(radius: Float = 1.9f, tubeWidth: Float = 0.2f, segments: Int = 24): Pair<FloatBuffer, Int> {
        val batch = VertexBatch(segments * 60)
        val inner = radius - tubeWidth
        val outer = radius + tubeWidth
        for (i in 0 until segments) {
            val a0 = (i.toDouble() / segments) * 2.0 * PI
            val a1 = ((i + 1).toDouble() / segments) * 2.0 * PI
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            batch.addQuad(
                c0 * inner, s0 * inner, 0f,
                c0 * outer, s0 * outer, 0f,
                c1 * outer, s1 * outer, 0f,
                c1 * inner, s1 * inner, 0f,
                0f, 0f, 1f,
                1f, 1f, 1f,
                1f,
            )
            batch.addQuad(
                c1 * inner, s1 * inner, 0f,
                c1 * outer, s1 * outer, 0f,
                c0 * outer, s0 * outer, 0f,
                c0 * inner, s0 * inner, 0f,
                0f, 0f, -1f,
                1f, 1f, 1f,
                1f,
            )
        }
        return batch.toFloatBuffer() to batch.vertexCount
    }
}
