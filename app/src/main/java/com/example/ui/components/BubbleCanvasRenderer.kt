package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.engine.BubblePhysicsEngine
import com.example.engine.GameSessionState
import com.example.model.BubbleColor
import com.example.model.GameCatalog
import com.example.model.ObstacleType
import com.example.model.SpecialBubbleType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.renderBubbleBoard(
    state: GameSessionState,
    cannonSkinId: String,
    bubbleSkinId: String,
    pulsePhase: Float
) {
    val w = size.width
    val h = size.height
    val boardWidth = w
    val unit = boardWidth // normalized x in 0..1 maps to 0..w; y scales equally!
    val shakeX = if (state.screenShake > 0f) (sin(pulsePhase * 40f) * state.screenShake * 8f) else 0f
    val shakeY = if (state.screenShake > 0f) (cos(pulsePhase * 35f) * state.screenShake * 6f) else 0f

    // Danger threshold line
    val dangerY = state.dangerLineY * unit
    drawLine(
        color = Color(0xFFEF4444).copy(alpha = 0.42f),
        start = Offset(0f, dangerY),
        end = Offset(w, dangerY),
        strokeWidth = 3f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), pulsePhase * 30f)
    )

    // Boss Battle Character at top
    state.levelSpec.boss?.let { boss ->
        val bx = state.bossX * unit + shakeX
        val by = 0.085f * unit + shakeY
        val br = 0.075f * unit
        val bodyColor = if (state.bossHitFlash > 0.1f) Color.White else boss.primaryColor
        val auraAlpha = 0.25f + 0.15f * sin(pulsePhase * 4f)
        drawCircle(boss.secondaryColor.copy(alpha = auraAlpha), radius = br * 1.38f, center = Offset(bx, by))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(boss.secondaryColor, bodyColor),
                center = Offset(bx - br * 0.25f, by - br * 0.25f),
                radius = br * 1.2f
            ),
            radius = br,
            center = Offset(bx, by)
        )
        // Boss eyes & crown horns
        drawCircle(Color.White, radius = br * 0.22f, center = Offset(bx - br * 0.32f, by - br * 0.1f))
        drawCircle(Color.White, radius = br * 0.22f, center = Offset(bx + br * 0.32f, by - br * 0.1f))
        drawCircle(Color(0xFF1E293B), radius = br * 0.1f, center = Offset(bx - br * 0.30f, by - br * 0.1f))
        drawCircle(Color(0xFF1E293B), radius = br * 0.1f, center = Offset(bx + br * 0.30f, by - br * 0.1f))
        // Glowing weak-point core
        drawCircle(Color(0xFFFFC72C), radius = br * 0.18f, center = Offset(bx, by + br * 0.35f))
    }

    val bubbleR = BubblePhysicsEngine.BUBBLE_RADIUS * unit

    // Draw grid bubbles
    for (b in state.grid) {
        val (nx, ny) = BubblePhysicsEngine.centerOf(b.row, b.col, state.ceilingTopOffset)
        val cx = nx * unit + shakeX
        val cy = ny * unit + shakeY
        drawStyledBubble(
            center = Offset(cx, cy),
            radius = bubbleR * 0.96f,
            color = b.color,
            special = b.special,
            obstacle = b.obstacle,
            hp = b.hp,
            hasCritter = b.hasCritter,
            hasKey = b.hasKey,
            skinId = bubbleSkinId,
            pulsePhase = pulsePhase
        )
    }

    // Draw falling bubbles
    for (fb in state.fallingBubbles) {
        val cx = fb.x * unit
        val cy = fb.y * unit
        drawStyledBubble(
            center = Offset(cx, cy),
            radius = bubbleR * 0.92f,
            color = fb.color,
            special = fb.special,
            obstacle = ObstacleType.NONE,
            hp = 1,
            hasCritter = false,
            hasKey = false,
            skinId = bubbleSkinId,
            pulsePhase = pulsePhase,
            alpha = fb.alpha
        )
    }

    // Draw Aiming Trajectory when aiming or Aim Guide active
    if (state.isAiming || state.aimGuideShotsLeft > 0) {
        val maxBounces = if (state.aimGuideShotsLeft > 0) 2 else 1
        val pts = BubblePhysicsEngine.computeAimTrajectory(state, maxBounces)
        val dotColor = if (state.aimGuideShotsLeft > 0) Color(0xFFFFC72C) else Color.White.copy(alpha = 0.9f)
        for (i in 0 until pts.size - 1) {
            val p1 = Offset(pts[i].first * unit, pts[i].second * unit)
            val p2 = Offset(pts[i + 1].first * unit, pts[i + 1].second * unit)
            drawLine(
                color = dotColor,
                start = p1,
                end = p2,
                strokeWidth = if (state.aimGuideShotsLeft > 0) 7f else 5f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 16f), -pulsePhase * 40f)
            )
        }
        pts.lastOrNull()?.let { endPt ->
            drawCircle(
                color = dotColor,
                radius = 11f,
                center = Offset(endPt.first * unit, endPt.second * unit),
                style = Stroke(width = 3f)
            )
        }
    }

    // Draw Active Projectile
    state.activeProjectile?.let { proj ->
        drawStyledBubble(
            center = Offset(proj.x * unit, proj.y * unit),
            radius = bubbleR * 0.96f,
            color = proj.color,
            special = proj.special,
            obstacle = ObstacleType.NONE,
            hp = 1,
            hasCritter = false,
            hasKey = false,
            skinId = bubbleSkinId,
            pulsePhase = pulsePhase
        )
    }

    // Draw Cannon at bottom
    val cannonX = BubblePhysicsEngine.CANNON_X * unit
    val cannonY = (BubblePhysicsEngine.CANNON_Y * unit).coerceAtMost(h - bubbleR * 2.1f)
    val cannonSkin = GameCatalog.cannons.firstOrNull { it.id == cannonSkinId } ?: GameCatalog.cannons.first()
    val angleDeg = (state.aimAngleRad * 180f / PI.toFloat()) + 90f
    val recoilPx = state.cannonRecoil * 14f

    // Base pedestal
    drawCircle(
        brush = Brush.radialGradient(listOf(cannonSkin.accentColor, cannonSkin.primaryColor)),
        radius = bubbleR * 1.45f,
        center = Offset(cannonX, cannonY + bubbleR * 0.45f)
    )
    drawCircle(Color.White.copy(alpha = 0.45f), radius = bubbleR * 1.45f, center = Offset(cannonX, cannonY + bubbleR * 0.45f), style = Stroke(4f))

    // Rotating Barrel
    rotate(degrees = angleDeg, pivot = Offset(cannonX, cannonY)) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(cannonSkin.accentColor, cannonSkin.primaryColor)),
            topLeft = Offset(cannonX - bubbleR * 0.65f, cannonY - bubbleR * 2.0f + recoilPx),
            size = Size(bubbleR * 1.3f, bubbleR * 2.2f),
            cornerRadius = CornerRadius(18f, 18f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(cannonX - bubbleR * 0.65f, cannonY - bubbleR * 2.0f + recoilPx),
            size = Size(bubbleR * 1.3f, bubbleR * 2.2f),
            cornerRadius = CornerRadius(18f, 18f),
            style = Stroke(3f)
        )
    }

    // Loaded bubble inside cannon
    drawStyledBubble(
        center = Offset(cannonX, cannonY),
        radius = bubbleR * 0.96f,
        color = state.currentAmmoColor,
        special = state.currentAmmoSpecial,
        obstacle = ObstacleType.NONE,
        hp = 1,
        hasCritter = false,
        hasKey = false,
        skinId = bubbleSkinId,
        pulsePhase = pulsePhase
    )

    // Next bubble preview to the left of cannon
    val nextX = cannonX - bubbleR * 3.1f
    val nextY = cannonY + bubbleR * 0.35f
    drawCircle(Color.White.copy(alpha = 0.65f), radius = bubbleR * 1.05f, center = Offset(nextX, nextY))
    drawStyledBubble(
        center = Offset(nextX, nextY),
        radius = bubbleR * 0.82f,
        color = state.nextAmmoColor,
        special = state.nextAmmoSpecial,
        obstacle = ObstacleType.NONE,
        hp = 1,
        hasCritter = false,
        hasKey = false,
        skinId = bubbleSkinId,
        pulsePhase = pulsePhase
    )

    // Object-pooled Pop Particles
    for (p in state.particles) {
        if (!p.active) continue
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = p.color.copy(alpha = a),
            radius = p.radius * unit,
            center = Offset(p.x * unit, p.y * unit)
        )
    }
}

fun DrawScope.drawStyledBubble(
    center: Offset,
    radius: Float,
    color: BubbleColor,
    special: SpecialBubbleType,
    obstacle: ObstacleType,
    hp: Int,
    hasCritter: Boolean,
    hasKey: Boolean,
    skinId: String,
    pulsePhase: Float,
    alpha: Float = 1f
) {
    val basePrimary = when (obstacle) {
        ObstacleType.STONE -> Color(0xFF64748B)
        ObstacleType.METAL -> Color(0xFF94A3B8)
        else -> color.primaryColor
    }
    val baseLight = when (obstacle) {
        ObstacleType.STONE -> Color(0xFF94A3B8)
        ObstacleType.METAL -> Color(0xFFE2E8F0)
        else -> color.lightColor
    }
    val baseDark = when (obstacle) {
        ObstacleType.STONE -> Color(0xFF334155)
        ObstacleType.METAL -> Color(0xFF475569)
        else -> color.darkColor
    }

    if (skinId == "neon") {
        drawCircle(basePrimary.copy(alpha = 0.35f * alpha), radius = radius * 1.18f, center = center)
    }

    if (special == SpecialBubbleType.RAINBOW) {
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    BubbleColor.PINK.primaryColor,
                    BubbleColor.ORANGE.primaryColor,
                    BubbleColor.YELLOW.primaryColor,
                    BubbleColor.TURQUOISE.primaryColor,
                    BubbleColor.SKY_BLUE.primaryColor,
                    BubbleColor.PURPLE.primaryColor,
                    BubbleColor.PINK.primaryColor
                ),
                center = center
            ),
            radius = radius,
            center = center,
            alpha = alpha
        )
    } else {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(baseLight, basePrimary, baseDark),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius * 1.28f
            ),
            radius = radius,
            center = center,
            alpha = alpha
        )
    }

    // Glossy specular crescent
    drawCircle(
        color = Color.White.copy(alpha = 0.65f * alpha),
        radius = radius * 0.26f,
        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.4f * alpha),
        radius = radius * 0.11f,
        center = Offset(center.x - radius * 0.12f, center.y - radius * 0.54f)
    )

    // Skin flourishes
    when (skinId) {
        "golden", "legendary" -> drawCircle(
            color = Color(0xFFFFD700).copy(alpha = 0.7f * alpha),
            radius = radius * 0.96f,
            center = center,
            style = Stroke(width = 2.5f)
        )
        "crystal", "diamond" -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radius * 0.55f)
                lineTo(center.x + radius * 0.45f, center.y)
                lineTo(center.x, center.y + radius * 0.55f)
                lineTo(center.x - radius * 0.45f, center.y)
                close()
            }
            drawPath(path, color = Color.White.copy(alpha = 0.35f * alpha), style = Stroke(2f))
        }
        "galaxy" -> {
            drawCircle(Color.White.copy(alpha = 0.8f * alpha), radius = 2.2f, center = Offset(center.x + radius * 0.3f, center.y + radius * 0.2f))
            drawCircle(Color.White.copy(alpha = 0.7f * alpha), radius = 1.8f, center = Offset(center.x - radius * 0.25f, center.y + radius * 0.35f))
        }
    }

    // Special bubble emblems
    if (special != SpecialBubbleType.NONE) {
        val glow = 0.65f + 0.3f * sin(pulsePhase * 6f)
        drawCircle(
            color = special.accentColor.copy(alpha = glow * alpha),
            radius = radius * 0.62f,
            center = center,
            style = Stroke(width = 3.5f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.88f * alpha),
            radius = radius * 0.30f,
            center = center
        )
        drawCircle(
            color = special.accentColor.copy(alpha = alpha),
            radius = radius * 0.18f,
            center = center
        )
    }

    // Obstacles
    when (obstacle) {
        ObstacleType.ICE_1, ObstacleType.ICE_2 -> {
            drawCircle(
                color = Color(0xFFE0F2FE).copy(alpha = if (hp > 1) 0.68f else 0.42f),
                radius = radius * 0.98f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = radius * 0.98f,
                center = center,
                style = Stroke(width = if (hp > 1) 4f else 2.5f)
            )
        }
        ObstacleType.LOCKED -> {
            drawCircle(Color(0xFF0F172A).copy(alpha = 0.45f), radius = radius * 0.42f, center = center)
            drawCircle(Color(0xFFFFC72C), radius = radius * 0.42f, center = center, style = Stroke(3f))
        }
        ObstacleType.EXPLOSIVE -> {
            drawCircle(Color(0xFFEF4444), radius = radius * 0.5f, center = center, style = Stroke(3.5f))
            drawCircle(Color(0xFFFFC72C), radius = radius * 0.22f, center = center)
        }
        ObstacleType.MYSTERY -> {
            drawCircle(Color(0xFFD946EF).copy(alpha = 0.85f), radius = radius * 0.36f, center = center)
        }
        ObstacleType.MOVING -> {
            drawLine(
                color = Color.White,
                start = Offset(center.x - radius * 0.4f, center.y),
                end = Offset(center.x + radius * 0.4f, center.y),
                strokeWidth = 3f
            )
        }
        ObstacleType.METAL -> {
            drawCircle(Color.White.copy(alpha = 0.7f), radius = radius * 0.92f, center = center, style = Stroke(4f))
        }
        else -> {}
    }

    // Rescue Critter & Key indicators
    if (hasCritter) {
        drawCircle(Color(0xFFFFFBEB), radius = radius * 0.46f, center = center)
        drawCircle(Color(0xFFEC4899), radius = radius * 0.14f, center = Offset(center.x - radius * 0.15f, center.y - radius * 0.08f))
        drawCircle(Color(0xFFEC4899), radius = radius * 0.14f, center = Offset(center.x + radius * 0.15f, center.y - radius * 0.08f))
    }
    if (hasKey) {
        drawCircle(Color(0xFFFFC72C), radius = radius * 0.32f, center = center)
        drawCircle(Color(0xFF1E293B), radius = radius * 0.12f, center = center)
    }
}
