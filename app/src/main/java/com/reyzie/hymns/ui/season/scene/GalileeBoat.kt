package com.reyzie.hymns.ui.season.scene

/** The disciples' fishing boat with sail, two figures and a net full of fish (mockup boat()). */
internal class GalileeBoat {
    private val fisherA = RobeStyle(rgb(0x3A3A4A), rgb(0x5A4A3A))
    private val fisherB = RobeStyle(rgb(0x5A3A32), rgb(0x3A3040))

    /** Draws the boat around the current origin (waterline at y = 0). */
    fun draw(p: ScenePainter) {
        hull(p)
        sail(p)
        p.robeFigure(-18f, -6f, 0.75f, fisherA, arm = 1f)
        p.robeFigure(12f, -6f, 0.75f, fisherB)
        net(p)
    }

    private fun hull(p: ScenePainter) {
        val path = p.path
        path.reset()
        path.moveTo(-34f, -6f); path.lineTo(34f, -6f); path.quadTo(30f, 6f, 22f, 8f)
        path.lineTo(-24f, 8f); path.quadTo(-32f, 4f, -34f, -6f)
        p.canvas.drawPath(path, p.fill(rgb(0x5A3A26)))
        p.rect(-32f, -6f, 64f, 2f, rgb(0x7A5236))
        p.rect(-26f, 1f, 50f, 0.8f, withAlpha(0, 0.25f))
    }

    private fun sail(p: ScenePainter) {
        val c = p.canvas
        val mast = rgb(0x4A3020)
        c.drawLine(-2f, -6f, -2f, -48f, p.stroke(mast, 1.6f))
        c.drawLine(-2f, -46f, 24f, -14f, p.stroke(mast, 1f))
        val path = p.path
        path.reset()
        path.moveTo(-1f, -44f); path.quadTo(10f, -30f, 22f, -15f); path.lineTo(-1f, -15f); path.close()
        c.drawPath(path, p.fill(rgb(0xEFE4D0)))
        path.reset()
        path.moveTo(-1f, -44f); path.quadTo(10f, -30f, 22f, -15f); path.lineTo(16f, -15f)
        path.quadTo(8f, -28f, -1f, -40f); path.close()
        c.drawPath(path, p.fill(withAlpha(0xFFDCB4, 0.5f)))
    }

    private fun net(p: ScenePainter) {
        val c = p.canvas
        val line = p.stroke(withAlpha(0xE6DCC8, 0.75f), 0.6f)
        p.path.reset()
        p.path.moveTo(30f, -4f); p.path.quadTo(44f, 6f, 56f, 10f)
        c.drawPath(p.path, line)
        for (k in 0 until 6) c.drawLine(32f + k * 4, -2f + k * 2, 30f + k * 4, 10f, line)
        for (k in 0 until 4) p.circle(36f + k * 6, 3f + k * 2, 1.1f, rgb(0xD8B060))
    }
}
