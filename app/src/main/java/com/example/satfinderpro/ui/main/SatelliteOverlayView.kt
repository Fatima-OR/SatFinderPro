package com.example.satfinderpro.ui.main

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.*

/**
 * Vue personnalisée qui dessine une ligne directionnelle vers le satellite
 * superposée sur la caméra
 */
class SatelliteOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var targetAzimuth: Float = 0f
    private var currentAzimuth: Float = 0f
    private var currentPitch: Float = 0f
    private var targetElevation: Float = 0f
    private var signalQuality: Int = 0

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.RED
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GREEN
        strokeWidth = 12f
        style = Paint.Style.STROKE
    }

    private val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.YELLOW
        strokeWidth = 6f
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 48f
        style = Paint.Style.FILL
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }

    private val arrowPath = Path()

    fun updateOrientation(
        targetAzimuth: Float,
        currentAzimuth: Float,
        currentPitch: Float,
        targetElevation: Float,
        signalQuality: Int
    ) {
        this.targetAzimuth = targetAzimuth
        this.currentAzimuth = currentAzimuth
        this.currentPitch = currentPitch
        this.targetElevation = targetElevation
        this.signalQuality = signalQuality

        // Changer la couleur selon la qualité du signal
        when {
            signalQuality >= 95 -> {
                linePaint.color = Color.GREEN
                targetPaint.color = Color.GREEN
            }
            signalQuality >= 70 -> {
                linePaint.color = Color.rgb(255, 165, 0) // Orange
                targetPaint.color = Color.rgb(255, 165, 0)
            }
            else -> {
                linePaint.color = Color.RED
                targetPaint.color = Color.RED
            }
        }

        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val radius = (width.coerceAtMost(height) / 2f) * 0.8f

        // Calculer la différence d'angle
        var angleDiff = targetAzimuth - currentAzimuth
        // Normaliser entre -180 et 180
        while (angleDiff > 180) angleDiff -= 360
        while (angleDiff < -180) angleDiff += 360

        // Convertir en radians
        val angleRad = Math.toRadians(angleDiff.toDouble())

        // Calculer la position cible sur le cercle
        val targetX = centerX + (radius * cos(angleRad)).toFloat()
        val targetY = centerY + (radius * sin(angleRad)).toFloat()

        // Dessiner la ligne du centre vers la cible
        canvas.drawLine(centerX, centerY, targetX, targetY, linePaint)

        // Dessiner un cercle à la position cible
        canvas.drawCircle(targetX, targetY, 20f, targetPaint)

        // Dessiner une croix au centre
        val crossSize = 30f
        canvas.drawLine(centerX - crossSize, centerY, centerX + crossSize, centerY, crossPaint)
        canvas.drawLine(centerX, centerY - crossSize, centerX, centerY + crossSize, crossPaint)

        // Dessiner une flèche pointant vers le satellite
        drawArrow(canvas, centerX, centerY, targetX, targetY)

        // Afficher la distance angulaire
        val distanceText = "${Math.abs(angleDiff).toInt()}°"
        canvas.drawText(distanceText, targetX + 30f, targetY - 30f, textPaint)
    }

    private fun drawArrow(
        canvas: Canvas,
        startX: Float, startY: Float,
        endX: Float, endY: Float
    ) {
        // Calculer l'angle de la ligne
        val angle = kotlin.math.atan2((endY - startY).toDouble(), (endX - startX).toDouble())

        // Taille de la flèche
        val arrowLength = 40f
        val arrowAngle = Math.PI / 6 // 30 degrés

        // Pointe de la flèche
        val tipX = endX
        val tipY = endY

        // Deux côtés de la flèche
        val leftX = tipX - arrowLength * cos(angle - arrowAngle).toFloat()
        val leftY = tipY - arrowLength * sin(angle - arrowAngle).toFloat()

        val rightX = tipX - arrowLength * cos(angle + arrowAngle).toFloat()
        val rightY = tipY - arrowLength * sin(angle + arrowAngle).toFloat()

        // Dessiner la flèche
        arrowPath.reset()
        arrowPath.moveTo(tipX, tipY)
        arrowPath.lineTo(leftX, leftY)
        arrowPath.moveTo(tipX, tipY)
        arrowPath.lineTo(rightX, rightY)

        canvas.drawPath(arrowPath, targetPaint)
    }
}
