package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Holy Saturday night and Easter dawn at the garden tomb. [draw]'s progress drives the
 * dawn intro (-1 = sealed night, 0..4.2 s = earthquake, stone rolls, light, lilies;
 * [SETTLED_PROGRESS] = risen day). GARDEN is this scene built with day textures only.
 */
internal class TombScene(env: SceneEnv) : SceneRenderer {
    private val n = SceneNoise(31)
    private val r = SceneRng(77)
    private val stars = makeStars(r, 90, 200f)
    private val nightCl: Bitmap? = if (env.needNight) cloudTexture(SceneNoise(4), cloudSpec(rgb(0xA4A6CC), rgb(0x2A2A46), -3f, 0.5f), CLOUD_RES) else null
    private val dawnCl: Bitmap? = if (env.needDay) cloudTexture(SceneNoise(4), cloudSpec(rgb(0xFFF2DC), rgb(0xE2868C), 5f, 0.9f), CLOUD_RES) else null
    private val farR = ridgePoints(n, HY, 18f, 0.012f, 50f)
    private val top = TombGeo.rockTop(n)
    private val rockN: Bitmap?
    private val rockD: Bitmap?
    private val stoneN: Bitmap?
    private val stoneD: Bitmap?
    private val treeN: Bitmap?
    private val treeD: Bitmap?
    private val grain = grainTexture()
    private val finishN = SceneFinish(grain, 0.6f, 0.065f, rgb(0x06040E))
    private val finishD = SceneFinish(grain, 0.28f, 0.065f, rgb(0x3C1E0A))
    private val petals = makePetals(r, 30)
    private val grassD = Array(90) { floatArrayOf(r.next() * SCENE_W, 4 + r.next() * 10, r.next() * 6) }
    private val motes = Array(30) { floatArrayOf(178 + r.next() * 24, 8 + r.next() * 14, r.next() * 6, r.next() * 60) }
    private val dustTop = FloatArray(DUST) { di -> yAt(top, clampTo(dustX(di), TombGeo.TOP_X0, TombGeo.TOP_X1)) }

    private val skyN = vGradient(0f, HY, intArrayOf(rgb(0x05040E), rgb(0x111128), rgb(0x211E3C), rgb(0x2F2A4A)), SKY_STOPS)
    private val skyD = vGradient(0f, HY, intArrayOf(rgb(0x7EA8D6), rgb(0xE6C2B6), rgb(0xFFCF8E), rgb(0xFFE2A8)), SKY_STOPS)
    private val groundN = vGradient(286f, SCENE_H, intArrayOf(rgb(0x1C1828), rgb(0x0A0810)), floatArrayOf(0f, 1f))
    private val groundD = vGradient(286f, SCENE_H, intArrayOf(rgb(0x93AE6C), rgb(0x5E8044)), floatArrayOf(0f, 1f))
    private val doorFill = vGradient(DY0, DY1, intArrayOf(rgb(0x020104), rgb(0x0A0810)), floatArrayOf(0f, 1f))
    private val doorLight = RadialGradient(190f, 265f, 40f, intArrayOf(rgb(0xFFFFFA), withAlpha(0xFFF0C4, 0.95f), withAlpha(0xFFCD82, 0.8f)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
    private val rayShader = RadialGradient(0f, 0f, 1f, rgb(0xFFECBE), withAlpha(0xFFECBE, 0f), Shader.TileMode.CLAMP)
    private val stoneShadeDay = stoneShade(withAlpha(0xFFF0D2, 0.22f))
    private val stoneShadeNight = stoneShade(withAlpha(0xC8D2FF, 0.14f))
    private val stoneDoorLight = LinearGradient(-SR, 0f, -8f, 0f, withAlpha(0xFFECB4, 0.55f), withAlpha(0xFFECB4, 0f), Shader.TileMode.CLAMP)
    private val beamShader = vGradient(272f, SCENE_H, intArrayOf(rgb(0xFFF6D6), withAlpha(0xFFF6D6, 0f)), floatArrayOf(0f, 1f))
    private val doorPath = Path()
    private val groundPath = Path()
    private val stoneClip = Path()
    private val guards = TombGuards()

    init {
        val s = env.texScale
        val rockPalettes = listOfNotNull(ROCK_NIGHT.takeIf { env.needNight }, ROCK_DAY.takeIf { env.needDay })
        val rocks = rockTextures(n, top, s, rockPalettes)
        rockN = if (env.needNight) rocks[0] else null
        rockD = if (env.needDay) rocks.last() else null
        val stonePalettes = listOfNotNull((rgb(0x1C1828) to rgb(0x5E5672)).takeIf { env.needNight }, (rgb(0x7E6A50) to rgb(0xF2E4C8)).takeIf { env.needDay })
        val stones = stoneTextures(n, s, stonePalettes)
        stoneN = if (env.needNight) stones[0] else null
        stoneD = if (env.needDay) stones.last() else null
        val tree = OliveTree(n)
        treeN = if (env.needNight) tree.paint(TREE_NIGHT, s) else null
        treeD = if (env.needDay) tree.paint(TREE_DAY, s, under = TREE_NIGHT) else null
        doorPath.moveTo(DX0, DY1); doorPath.lineTo(DX0, DY0 + DOOR_R); doorPath.quadTo(DX0, DY0, DX0 + DOOR_R, DY0)
        doorPath.lineTo(DX1 - DOOR_R, DY0); doorPath.quadTo(DX1, DY0, DX1, DY0 + DOOR_R); doorPath.lineTo(DX1, DY1); doorPath.close()
        groundPath.moveTo(0f, 291f); groundPath.cubicTo(70f, 286f, 140f, 291f, 300f, 289f)
        groundPath.lineTo(300f, SCENE_H); groundPath.lineTo(0f, SCENE_H); groundPath.close()
        stoneClip.addCircle(0f, 0f, SR, Path.Direction.CW)
    }

    override fun textures(): List<Bitmap> = listOfNotNull(nightCl, dawnCl, rockN, rockD, stoneN, stoneD, treeN, treeD, grain)

    /** The top of the night moon. The garden (day only) has no moon to protect. */
    override val keepClearTop: Float? get() = if (rockN == null) null else 50f

    override fun draw(p: ScenePainter, t: Float, progress: Float) {
        val pr = progress
        val k = if (rockN == null) 1f else if (rockD == null) 0f else sm(seg(pr, 1.0f, 3.0f))
        val light = if (pr < 1f) 0f else min(1f, seg(pr, 1.0f, 1.35f) * 1.15f) * (0.85f + 0.15f * bell(pr, 1.3f, 0.25f))
        val torchI = 1 - seg(pr, 0.7f, 1.25f)
        val quake = if (pr >= 0 && pr < 0.95f) (1 - pr / 0.95f).pow(1.3f) else 0f
        val c = p.canvas
        c.save()
        if (quake > 0) c.translate((sin(pr * 92) * 3.2f + sin(pr * 57) * 2) * quake, cos(pr * 71) * 2.2f * quake)
        drawSky(p, t, pr, k)
        drawTreeAndRock(p, t, k, torchI)
        drawDoor(p, pr, light, k)
        drawStone(p, pr, light, k)
        drawCord(p, pr, k)
        drawGround(p, t, light, k)
        val fall = ei(seg(pr, 0.45f, 1.25f)) * 1.5f
        val ga = 1 - seg(pr, 1.1f, 1.7f)
        guards.draw(p, 118f, 293f, -fall, ga, false, 0f, t)
        guards.draw(p, 144f, 293f, -fall * 0.92f, ga, true, torchI, t)
        drawDustAndPuffs(p, pr, k)
        drawBloom(p, t, pr, light, k)
        val fA = 0.5f * bell(pr, 1.12f, 0.1f)
        if (fA > 0.01f) p.rect(-10f, -10f, SCENE_W + 20, SCENE_H + 20, withAlpha(0xFFFAEC, fA))
        c.restore()
        if (k < 1f) finishN.draw(c, t, 1 - k)
        if (k > 0f) finishD.draw(c, t, k)
    }

    private fun drawSky(p: ScenePainter, t: Float, pr: Float, k: Float) {
        val c = p.canvas
        if (k < 1f) c.drawRect(-10f, -10f, SCENE_W + 10, SCENE_H + 10, p.fillShader(skyN))
        if (k > 0f) c.drawRect(-10f, -10f, SCENE_W + 10, SCENE_H + 10, p.fillShader(skyD, k))
        if (k < 1f) drawMoon(p, t, k)
        val sunK = eo(seg(pr, 1.1f, 3.6f))
        val sx = 58f
        val sy = 300 - 128 * sunK
        if (k > 0f) {
            drawRays(p, t, sx, sy, k)
            p.glow(sx, sy, 210f, rgb(0xFFC07A), 0.55f * k)
            p.glow(sx, sy, 60f, rgb(0xFFF4D4), 0.9f * k)
            p.circle(sx, sy, 15f, withAlpha(0xFFFAE8, k))
        }
        nightCl?.let { p.scrollTex(it, 600f, t * 2.5f, 30f, 130f, 1 - k) }
        dawnCl?.let { p.scrollTex(it, 600f, t * 2.5f, 30f, 130f, k) }
        p.fillUnder(farR, SCENE_H, p.fill(mixColor(rgb(0x1C1A2E), rgb(0xC9A39C), k)))
        val town = mixColor(rgb(0x16142A), rgb(0xB89088), k)
        p.rect(236f, HY - 22, 44f, 9f, town)
        p.rect(246f, HY - 30, 12f, 9f, town)
    }

    private fun drawMoon(p: ScenePainter, t: Float, k: Float) {
        p.drawStars(stars, t, 1 - k, 200f)
        val my = 64 + k * 26
        val ma = 1 - k
        p.glow(66f, my, 70f, rgb(0xDFE4FF), 0.22f * ma)
        p.glow(66f, my, 26f, rgb(0xF4F0E2), 0.35f * ma)
        p.alpha = ma
        p.circle(66f, my, 14f, rgb(0xF2ECDA))
        val crater = withAlpha(0xB0A692, 0.55f)
        p.circle(62f, my - 3, 3.4f, crater)
        p.circle(70f, my + 4, 2.4f, crater)
        p.circle(64f, my + 6, 1.6f, crater)
        p.alpha = 1f
    }

    private fun drawRays(p: ScenePainter, t: Float, sx: Float, sy: Float, k: Float) {
        val c = p.canvas
        p.additive = true
        val paint = p.fillShader(rayShader, 0.16f * k)
        c.save()
        c.translate(sx, sy)
        c.scale(RAY_R, RAY_R)
        p.rect.set(-1f, -1f, 1f, 1f)
        for (ri in 0 until 10) {
            val an = ri * 0.63f + t * 0.035f
            val wd = 0.07f + 0.03f * sin(ri * 3.1f)
            p.path.reset()
            p.path.moveTo(0f, 0f)
            p.path.arcTo(p.rect, (an - wd) * ScenePainter.RAD_TO_DEG, 2 * wd * ScenePainter.RAD_TO_DEG)
            p.path.close()
            c.drawPath(p.path, paint)
        }
        c.restore()
        p.additive = false
    }

    private fun drawTreeAndRock(p: ScenePainter, t: Float, k: Float, torchI: Float) {
        val c = p.canvas
        if (k > 0f) {
            c.save(); c.translate(62f, 297f); c.scale(1f, 0.14f)
            p.glow(0f, 0f, 46f, rgb(0x141E0A), 0.45f * k, additiveGlow = false)
            c.restore()
        }
        c.save()
        c.translate(36f, 296f); p.rotate(sin(t * 0.6f) * 0.006f); c.translate(-36f, -296f)
        if (k < 1f) treeN?.let { p.bitmap(it, TreeBox.OX, TreeBox.OY, TreeBox.W, TreeBox.H) }
        if (k > 0f) treeD?.let { p.bitmap(it, TreeBox.OX, TreeBox.OY, TreeBox.W, TreeBox.H, k) }
        c.restore()
        val rw = TombGeo.ROCK_X1 - TombGeo.ROCK_X0
        val rh = TombGeo.ROCK_Y1 - TombGeo.ROCK_Y0
        if (k < 1f) rockN?.let { p.bitmap(it, TombGeo.ROCK_X0, TombGeo.ROCK_Y0, rw, rh) }
        if (k > 0f) rockD?.let { p.bitmap(it, TombGeo.ROCK_X0, TombGeo.ROCK_Y0, rw, rh, k) }
        if (torchI > 0.01f) {
            val fl = 0.85f + 0.15f * sin(t * 14) + 0.07f * sin(t * 29)
            p.glow(144f, 254f, 95 * fl, rgb(0xFF9440), 0.3f * torchI)
        }
    }

    private fun drawDoor(p: ScenePainter, pr: Float, light: Float, k: Float) {
        val c = p.canvas
        c.drawPath(doorPath, p.fillShader(doorFill))
        p.rect(DX1 - 3.5f, DY0 + 6, 3.5f, DY1 - DY0 - 6, mixAlpha(rgb(0x1A1726), rgb(0x9A8466), k, 0.85f))
        p.rect(DX0, DY1 - 3, DX1 - DX0, 3f, mixColor(rgb(0x151220), rgb(0xA08A6A), k))
        if (light <= 0f) return
        c.save()
        c.clipPath(doorPath)
        c.drawRect(160f, 220f, 220f, 292f, p.fillShader(doorLight, light))
        val la = seg(pr, 1.9f, 2.6f)
        if (la > 0f) {
            p.alpha = la
            p.rect(179f, 277f, 16f, 5f, rgb(0xEFE5D0))
            p.rect(179f, 279.5f, 16f, 0.8f, rgb(0xE2D6BC))
            p.rect(196f, 275f, 6f, 4f, rgb(0xF6EFE0))
            p.alpha = 1f
        }
        c.restore()
        p.glow(190f, 260f, 70f, rgb(0xFFF2C8), 0.55f * light)
    }

    private fun drawStone(p: ScenePainter, pr: Float, light: Float, k: Float) {
        val c = p.canvas
        val stx = 190 + 60 * eio(seg(pr, 0.6f, 2.3f))
        p.circle(stx + 9, SY + 3, SR, withAlpha(0, 0.22f + 0.15f * k))
        p.circle(stx + 4.5f, SY + 0.5f, SR - 0.5f, mixColor(rgb(0x0B0912), rgb(0x5E4C3A), k))
        c.save()
        c.translate(stx, SY)
        p.rotate((stx - 190) / SR)
        if (k < 1f) stoneN?.let { p.bitmap(it, -SR - 1, -SR - 1, SR * 2 + 2, SR * 2 + 2) }
        if (k > 0f) stoneD?.let { p.bitmap(it, -SR - 1, -SR - 1, SR * 2 + 2, SR * 2 + 2, k) }
        val sealA = 1 - seg(pr, 0.42f, 0.8f)
        if (sealA > 0f) {
            p.alpha = sealA
            p.circle(0f, 0f, 4.4f, SEAL)
            p.circle(-1.2f, -1.2f, 1.5f, withAlpha(0xFFBEA0, 0.35f))
            p.alpha = 1f
        }
        c.restore()
        c.save()
        c.translate(stx, SY)
        c.clipPath(stoneClip)
        c.drawRect(-SR, -SR, SR, SR, p.fillShader(if (k > 0.5f) stoneShadeDay else stoneShadeNight))
        if (light > 0f) {
            p.additive = true
            c.drawRect(-SR, -SR, 0f, SR, p.fillShader(stoneDoorLight, light))
            p.additive = false
        }
        c.restore()
        p.rect.set(stx - SR + 1.2f, SY - SR + 1.2f, stx + SR - 1.2f, SY + SR - 1.2f)
        c.drawArc(p.rect, 183.6f, 108f, false, p.stroke(mixAlpha(rgb(0x8088B0), rgb(0xFFF4DC), k, 0.45f), 1.2f))
        c.drawArc(p.rect, 9f, 99f, false, p.stroke(withAlpha(0, 0.35f), 1.2f))
    }

    private fun drawCord(p: ScenePainter, pr: Float, k: Float) {
        val cordA = 1 - seg(pr, 1.0f, 1.4f)
        if (cordA <= 0f) return
        val c = p.canvas
        val snap = seg(pr, 0.42f, 1.3f)
        val angL = if (pr < 0.42f) 0f else min(1.35f, ei(snap) * 3 + snap * 0.6f)
        p.alpha = cordA
        val paint = p.stroke(mixColor(rgb(0xBBA57E), rgb(0xC9B088), k), 1.3f)
        c.drawLine(150f, 252f, 150 + cos(angL) * 38, 252 + sin(angL) * 38, paint)
        c.drawLine(230f, 252f, 230 - cos(angL) * 38, 252 + sin(angL) * 38, paint)
        p.circle(150f, 252f, 3.4f, SEAL)
        p.circle(230f, 252f, 3.4f, SEAL)
        p.alpha = 1f
    }

    private fun drawGround(p: ScenePainter, t: Float, light: Float, k: Float) {
        val c = p.canvas
        if (k < 1f) c.drawPath(groundPath, p.fillShader(groundN))
        if (k > 0f) c.drawPath(groundPath, p.fillShader(groundD, k))
        if (light > 0f) {
            p.additive = true
            for (b in 0 until 6) {
                val spread = (b - 2.5f) * 34 + sin(t * 0.9f + b) * 5
                val a2 = (0.16f + 0.05f * sin(t * 1.3f + b * 2)) * light
                p.path.reset()
                p.path.moveTo(181f, 278f); p.path.lineTo(199f, 278f)
                p.path.lineTo(190 + spread + 22, SCENE_H); p.path.lineTo(190 + spread - 22, SCENE_H); p.path.close()
                c.drawPath(p.path, p.fillShader(beamShader, a2))
            }
            p.additive = false
        }
        if (k > 0f) {
            val paint = p.stroke(withAlpha(0x4E7434, 0.8f * k), 0.9f)
            for (g in grassD) {
                val sw = sin(t * 1.4f + g[2]) * 1.2f
                c.drawLine(g[0], SCENE_H, g[0] + sw, SCENE_H - g[1], paint)
            }
        }
    }

    private fun drawDustAndPuffs(p: ScenePainter, pr: Float, k: Float) {
        if (pr > 0f && pr < 2f) {
            val dust = mixColor(rgb(0x6A6080), rgb(0xD8C4A0), k)
            for (di in 0 until DUST) {
                val pp = pr - (di % 14) * 0.05f
                if (pp <= 0f) continue
                val dy = dustTop[di] + 2 + 140 * pp * pp
                val da = (1 - seg(pp, 0.7f, 1.4f)) * 0.8f
                if (dy > 296f || da <= 0f) continue
                val sz = if (di % 3 != 0) 1f else 1.8f
                p.rect(dustX(di) + sin(di.toFloat()) * 3, dy, sz, sz, withAlpha(dust, da))
            }
        }
        for (pi in 0 until 12) {
            val tau = 0.7f + pi * 0.13f
            val age = pr - tau
            if (age < 0f || age > 1.1f) continue
            val px = 190 + 60 * eio(seg(tau, 0.6f, 2.3f)) - 20
            val rad = 6 + age * 22
            val pa = 0.28f * (1 - age / 1.1f)
            p.glow(px - age * 10, 287 - age * 8, rad, PUFF_NIGHT, pa * (1 - k), additiveGlow = false)
            p.glow(px - age * 10, 287 - age * 8, rad, PUFF_DAY, pa * k, additiveGlow = false)
        }
    }

    private fun drawBloom(p: ScenePainter, t: Float, pr: Float, light: Float, k: Float) {
        if (k < 1f) nightCl?.let {
            p.additive = true
            p.scrollTex(it, 600f, t * 6, 272f, 50f, 0.22f * (1 - k))
            p.additive = false
        }
        if (pr > 2.2f) {
            val bl = eo(seg(pr, 2.4f, 3.3f))
            for (li in LILIES.indices) {
                val q = LILIES[li]
                p.lily(q[0], q[1], q[2], bl, sin(t * 1.2f + li) * 1.5f)
            }
        }
        if (light > 0f) {
            p.additive = true
            for (m in motes) {
                val y = 282 - ((t * m[1] + m[3]) % 120f)
                val a3 = light * 0.5f * (1 - (282 - y) / 120f)
                p.rect(m[0] + sin(t + m[2]) * 6, y, 1.4f, 1.4f, withAlpha(0xFFF0C8, a3))
            }
            p.additive = false
        }
        p.drawPetals(petals, t, seg(pr, 2.5f, 3.3f))
        if (pr > 2.6f) {
            val ba = seg(pr, 2.6f, 3.2f)
            for (bi in 0 until 4) {
                val bx = -20 + ((t * 20 + bi * 70) % 360f)
                val by = 84 + bi * 13 + sin(t * 0.8f + bi) * 6
                p.bird(bx, by, 0.9f - bi * 0.08f, t, bi * 1.3f, withAlpha(0x46323C, 0.7f * ba))
            }
        }
    }

    private companion object {
        const val HY = 254f
        const val SR = TombGeo.SR
        const val SY = 256f
        const val DX0 = 176f
        const val DX1 = 204f
        const val DY0 = 230f
        const val DY1 = 287f
        const val DOOR_R = 7f
        const val RAY_R = 440f
        const val DUST = 70
        val SKY_STOPS = floatArrayOf(0f, 0.45f, 0.82f, 1f)
        val SEAL = rgb(0x7E2620)
        val PUFF_NIGHT = rgb(0x8A8098)
        val PUFF_DAY = rgb(0xE8D6B4)
        val LILIES = arrayOf(
            floatArrayOf(60f, 334f, 1.05f), floatArrayOf(84f, 342f, 0.8f), floatArrayOf(262f, 330f, 1.1f),
            floatArrayOf(240f, 344f, 0.85f), floatArrayOf(286f, 346f, 0.75f),
        )

        fun dustX(di: Int) = 112f + ((di * 37) % 186)

        fun cloudSpec(light: Int, shadow: Int, ly: Float, alpha: Float) =
            CloudSpec(600, 130, 0.008f, 0.04f, 0.55f, 0.25f, light, shadow, lx = -3f, ly = ly, alpha = alpha)

        fun stoneShade(first: Int): Shader = LinearGradient(
            -SR, -SR, SR, SR,
            intArrayOf(first, 0, withAlpha(0, 0.42f)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
}
