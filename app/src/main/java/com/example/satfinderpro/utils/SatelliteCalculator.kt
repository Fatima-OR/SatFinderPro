package com.example.satfinderpro.utils

import kotlin.math.*

/**
 * 📐 CALCULATEUR SATELLITE - FORMULES TRIGONOMÉTRIQUES EXACTES
 *
 * Données orbitales géostationnaires :
 * - Altitude GEO : 35,786 km
 * - Rayon Terre : 6,371 km
 * - Distance centre Terre → Satellite : 42,157 km
 *
 * Constante 0.1512 = R_terre / (R_terre + h_geo) = 6371 / 42157 ≈ 0.1512
 *
 * 🌍 COORDONNÉES SATELLITES :
 * - Nilesat 7°W → Longitude = -7.0°
 * - Astra 19.2°E → Longitude = +19.2°
 * - Eutelsat 7°E → Longitude = +7.0°
 * - Tous à Latitude = 0° (équateur)
 */
object SatelliteCalculator {

    /** Rayon de la Terre en km */
    const val EARTH_RADIUS = 6371.0

    /** Altitude orbite géostationnaire en km */
    const val GEO_ALTITUDE = 35786.0

    /** Distance centre Terre → satellite GEO en km */
    const val GEO_DISTANCE = EARTH_RADIUS + GEO_ALTITUDE // = 42157 km

    /**
     * Constante 0.1512 utilisée dans la formule d'élévation
     * Signification physique : rapport du rayon terrestre sur la distance au satellite
     * R_earth / (R_earth + h_geo) = 6371 / 42157 ≈ 0.1512
     *
     * Cette constante représente le cosinus de l'angle sous lequel on voit
     * le rayon terrestre depuis le satellite. Elle intervient dans le calcul
     * de l'horizon vu depuis le satellite.
     */
    const val ELEVATION_CONSTANT = 0.1512

    /**
     * 1️⃣ Conversion Degrés → Radians
     */
    fun degToRad(deg: Double): Double {
        return deg * PI / 180.0
    }

    /**
     * Conversion Radians → Degrés
     */
    fun radToDeg(rad: Double): Double {
        return rad * 180.0 / PI
    }

    /**
     * 2️⃣ Différence de longitude
     * Δλ = λ_satellite − λ_utilisateur
     */
    fun calculateLongitudeDelta(satLon: Double, userLon: Double): Double {
        return satLon - userLon
    }

    /**
     * 3️⃣ Calcul de l'Azimut (formule géostationnaire exacte)
     *
     * Formule :
     * Az = atan( sin(Δλ) / (cos(φ) * tan(0) − sin(φ) * cos(Δλ)) )
     *
     * Simplification (tan(0) = 0) :
     * Az = atan( sin(Δλ) / (-sin(φ) * cos(Δλ)) )
     *
     * @param userLat Latitude utilisateur φ (degrés)
     * @param deltaLon Différence de longitude Δλ (degrés)
     * @return Azimut en degrés (0° = Nord, sens horaire)
     */
    fun calculateAzimuth(userLat: Double, deltaLon: Double): Double {
        val phi = degToRad(userLat)
        val deltaLambda = degToRad(deltaLon)

        val numerator = sin(deltaLambda)
        val denominator = -sin(phi) * cos(deltaLambda)

        var azimuthRad = atan2(numerator, denominator)
        var azimuthDeg = radToDeg(azimuthRad)

        // ⚠️ Ajustement quadrant : si résultat < 0 → ajouter 180°
        if (azimuthDeg < 0) {
            azimuthDeg += 180.0
        }

        // Conversion en azimut géographique (0° = Nord)
        azimuthDeg = (azimuthDeg + 180.0) % 360.0
        if (azimuthDeg < 0) azimuthDeg += 360.0

        return azimuthDeg
    }

    /**
     * 4️⃣ Calcul de l'Élévation (formule précise)
     *
     * Formule :
     * El = atan( (cos(Δλ) * cos(φ) − 0.1512) / √(1 − (cos(Δλ) * cos(φ))²) )
     *
     * La constante 0.1512 = EARTH_RADIUS / GEO_DISTANCE
     * Représente le rapport entre le rayon terrestre et la distance au satellite.
     *
     * Interprétation physique :
     * - Quand cos(Δλ) * cos(φ) = 1 (utilisateur sous le satellite) :
     *   Élévation maximale, vers 90°
     * - Quand cos(Δλ) * cos(φ) = 0.1512 (satellite à l'horizon) :
     *   Élévation = 0°
     *
     * @param userLat Latitude utilisateur φ (degrés)
     * @param deltaLon Différence de longitude Δλ (degrés)
     * @return Élévation en degrés (0° = horizon, 90° = zénith)
     */
    fun calculateElevation(userLat: Double, deltaLon: Double): Double {
        val phi = degToRad(userLat)
        val deltaLambda = degToRad(deltaLon)

        val cosDeltaLambda = cos(deltaLambda)
        val cosPhi = cos(phi)

        val beta = cosDeltaLambda * cosPhi

        val numerator = beta - ELEVATION_CONSTANT
        val denominator = sqrt(1 - beta * beta)

        val elevationRad = atan2(numerator, denominator)
        return radToDeg(elevationRad)
    }

    /**
     * 5️⃣ Calcul du Skew (Polarisation)
     *
     * Formule : Skew = atan( sin(Δλ) / tan(φ) )
     *
     * @param userLat Latitude utilisateur φ (degrés)
     * @param deltaLon Différence de longitude Δλ (degrés)
     * @return Skew en degrés
     */
    fun calculateSkew(userLat: Double, deltaLon: Double): Double {
        // Protection division par zéro à l'équateur
        if (abs(userLat) < 0.01) return 0.0

        val phi = degToRad(userLat)
        val deltaLambda = degToRad(deltaLon)

        val skewRad = atan2(sin(deltaLambda), tan(phi))
        return radToDeg(skewRad)
    }

    /**
     * Calcule tous les angles pour un satellite donné
     *
     * @param satLon Longitude satellite (degrés, Est=+, Ouest=-)
     * @param userLat Latitude utilisateur (degrés)
     * @param userLon Longitude utilisateur (degrés)
     * @return Triple(Azimut, Élévation, Skew)
     */
    fun calculateAllAngles(
        satLon: Double,
        userLat: Double,
        userLon: Double
    ): Triple<Double, Double, Double> {
        val deltaLon = calculateLongitudeDelta(satLon, userLon)
        val azimuth = calculateAzimuth(userLat, deltaLon)
        val elevation = calculateElevation(userLat, deltaLon)
        val skew = calculateSkew(userLat, deltaLon)
        return Triple(azimuth, elevation, skew)
    }

    /**
     * 📍 CALCULS TEST - CASABLANCA (MAROC)
     *
     * Position utilisateur :
     * - Latitude = 33.5731°
     * - Longitude = -7.5898° (7.5898°W)
     *
     * Résultats attendus pour chaque satellite :
     */
    fun runCasablancaTest(): String {
        val casablancaLat = 33.5731
        val casablancaLon = -7.5898

        val nilesatLon = -7.0      // Nilesat 7°W
        val astraLon = 19.2        // Astra 19.2°E
        val eutelsatLon = 7.0      // Eutelsat 7°E

        val sb = StringBuilder()
        sb.appendLine("📍 CASABLANCA TEST RESULTS")
        sb.appendLine("Position utilisateur : $casablancaLat°N, ${-casablancaLon}°W")
        sb.appendLine()

        // Nilesat 7°W
        val nilesatResult = calculateAllAngles(nilesatLon, casablancaLat, casablancaLon)
        val nilesatDelta = calculateLongitudeDelta(nilesatLon, casablancaLon)
        sb.appendLine("🛰️ NILESAT 7°W")
        sb.appendLine("   Δλ = ${String.format("%.4f", nilesatDelta)}°")
        sb.appendLine("   Azimut    = ${String.format("%.2f", nilesatResult.first)}°")
        sb.appendLine("   Élévation = ${String.format("%.2f", nilesatResult.second)}°")
        sb.appendLine("   Skew      = ${String.format("%.2f", nilesatResult.third)}°")
        sb.appendLine()

        // Astra 19.2°E
        val astraResult = calculateAllAngles(astraLon, casablancaLat, casablancaLon)
        val astraDelta = calculateLongitudeDelta(astraLon, casablancaLon)
        sb.appendLine("🛰️ ASTRA 19.2°E")
        sb.appendLine("   Δλ = ${String.format("%.4f", astraDelta)}°")
        sb.appendLine("   Azimut    = ${String.format("%.2f", astraResult.first)}°")
        sb.appendLine("   Élévation = ${String.format("%.2f", astraResult.second)}°")
        sb.appendLine("   Skew      = ${String.format("%.2f", astraResult.third)}°")
        sb.appendLine()

        // Eutelsat 7°E
        val eutelsatResult = calculateAllAngles(eutelsatLon, casablancaLat, casablancaLon)
        val eutelsatDelta = calculateLongitudeDelta(eutelsatLon, casablancaLon)
        sb.appendLine("🛰️ EUTELSAT 7°E")
        sb.appendLine("   Δλ = ${String.format("%.4f", eutelsatDelta)}°")
        sb.appendLine("   Azimut    = ${String.format("%.2f", eutelsatResult.first)}°")
        sb.appendLine("   Élévation = ${String.format("%.2f", eutelsatResult.second)}°")
        sb.appendLine("   Skew      = ${String.format("%.2f", eutelsatResult.third)}°")

        return sb.toString()
    }

    /**
     * 📊 ALIGNEMENT LOGIQUE
     *
     * Condition d'alignement optimal :
     * |azimut_calculé − azimut_boussole| < 5°
     * ET
     * |élévation_calculée − inclinaison_téléphone| < 5°
     */
    fun checkAlignment(
        targetAzimuth: Double,
        currentAzimuth: Float,
        targetElevation: Double,
        deviceTilt: Float
    ): AlignmentStatus {
        val azimuthDiff = abs(targetAzimuth - currentAzimuth)
        val normalizedAzimuthDiff = if (azimuthDiff > 180) 360 - azimuthDiff else azimuthDiff

        // Conversion de l'inclinaison téléphone en élévation approximative
        // deviceTilt = 0° quand téléphone vertical, 90° quand horizontal
        // Élévation ≈ 90° - deviceTilt
        val currentElevation = 90.0 - deviceTilt
        val elevationDiff = abs(targetElevation - currentElevation)

        val isAligned = normalizedAzimuthDiff < 5.0 && elevationDiff < 5.0

        return if (isAligned) {
            AlignmentStatus.OPTIMAL
        } else {
            AlignmentStatus.NEEDS_ADJUSTMENT
        }
    }

    /**
     * Calcule la qualité du signal (0-100%)
     */
    fun calculateSignalQuality(
        targetAzimuth: Double,
        currentAzimuth: Float,
        targetElevation: Double,
        deviceTilt: Float
    ): Int {
        val azimuthDiff = abs(targetAzimuth - currentAzimuth)
        val normalizedAzimuthDiff = if (azimuthDiff > 180) 360 - azimuthDiff else azimuthDiff

        val currentElevation = 90.0 - deviceTilt
        val elevationDiff = abs(targetElevation - currentElevation)

        // Score basé sur une gaussienne
        val azimuthScore = exp(-(normalizedAzimuthDiff * normalizedAzimuthDiff) / 50.0)
        val elevationScore = exp(-(elevationDiff * elevationDiff) / 50.0)

        val quality = ((azimuthScore * elevationScore) * 100).toInt()
        return quality.coerceIn(0, 100)
    }

    /**
     * Formatage des angles pour affichage
     */
    fun formatAngle(angle: Double, decimals: Int = 2): String {
        return "%.${decimals}f°".format(angle)
    }

    /**
     * Obtenir la direction cardinale
     */
    fun getCardinalDirection(azimuth: Double): String {
        val directions = arrayOf(
            "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"
        )
        val index = ((azimuth + 11.25) / 22.5).toInt() % 16
        return directions[index]
    }
}

/**
 * État d'alignement
 */
enum class AlignmentStatus {
    OPTIMAL,           // Barre verte - "Satellite Aligné"
    NEEDS_ADJUSTMENT   // Barre rouge - "Ajustez la parabole"
}
