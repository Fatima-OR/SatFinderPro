package com.example.satfinderpro.utils

import kotlin.math.*

/**
 * Calculs trigonométriques pour l'alignement des satellites
 * 
 * PRINCIPES MATHÉMATIQUES:
 * 
 * Un satellite géostationnaire orbite à 35,786 km au-dessus de l'équateur.
 * Il reste fixe par rapport à un point sur Terre (période orbitale = 24h).
 * 
 * Pour aligner une antenne parabolique, on doit calculer 3 angles:
 * 
 * 1. AZIMUT (Direction horizontale):
 *    Angle entre le Nord géographique et la direction vers le satellite,
 *    mesuré dans le sens horaire (0° = Nord, 90° = Est, etc.)
 * 
 * 2. ÉLÉVATION (Angle vertical):
 *    Angle entre l'horizon et la direction vers le satellite.
 *    0° = horizon, 90° = zénith (verticalement au-dessus)
 * 
 * 3. SKEW (Angle de polarisation):
 *    Rotation de l'antenne LNB pour aligner la polarisation avec le satellite.
 *    Important pour recevoir correctement les signaux polarisés.
 */
object SatCalc {

    /** Rayon de la Terre en kilomètres (rayon moyen) */
    private const val EARTH_RADIUS = 6371.0
    
    /** Altitude d'une orbite géostationnaire en km */
    private const val GEO_HEIGHT = 35786.0
    
    /** Distance du centre de la Terre au satellite */
    private const val DIST_TO_GEO = EARTH_RADIUS + GEO_HEIGHT

    /**
     * Convertit des degrés en radians
     */
    fun degreesToRadians(degrees: Double): Double = degrees * PI / 180.0

    /**
     * Convertit des radians en degrés
     */
    fun radiansToDegrees(radians: Double): Double = radians * 180.0 / PI

    /**
     * Calcule l'azimut vers un satellite géostationnaire
     * 
     * FORMULE:
     * azimuth = atan2(sin(Δλ), cos(φ) * tan(φs) - sin(φ) * cos(Δλ))
     * 
     * Où:
     * - φ = latitude de l'utilisateur
     * - Δλ = différence de longitude (satellite - utilisateur)
     * - φs = 0 (latitude du satellite, toujours à l'équateur pour géostationnaire)
     * 
     * Simplification (φs = 0 donc tan(φs) = 0):
     * azimuth = atan2(sin(Δλ), -tan(φ) * cos(Δλ))
     * azimuth = atan2(sin(Δλ), -tan(φ) * cos(Δλ))
     * 
     * @param userLat Latitude de l'utilisateur en degrés (-90 à 90)
     * @param userLon Longitude de l'utilisateur en degrés (-180 à 180)
     * @param satLon Longitude du satellite en degrés (positif = Ouest, négatif = Est) (positif = Ouest, négatif = Est)
     * @return Azimut en degrés (0-360, 0=Nord)
     */
    fun calculateAzimuth(userLat: Double, userLon: Double, satLon: Double): Double {
        val latRad = degreesToRadians(userLat)
        val lonDiffRad = degreesToRadians(satLon - userLon)

        // Formule simplifiée pour satellite géostationnaire (latitude sat = 0)
        val y = sin(lonDiffRad)
        val x = -tan(latRad) * cos(lonDiffRad)
        
        var azimuthRad = atan2(y, x)
        var azimuthDeg = radiansToDegrees(azimuthRad)
        
        // Conversion en azimut géographique (0° = Nord, sens horaire)
        azimuthDeg = (azimuthDeg + 180) % 360
        if (azimuthDeg < 0) azimuthDeg += 360
        
        return azimuthDeg
    }

    /**
     * Calcule l'angle d'élévation vers un satellite
     * 
     * FORMULE:
     * elevation = atan((cos(β) - R/(R+h)) / sin(β))
     * 
     * Où:
     * - β = angle central entre l'utilisateur et le point sous le satellite
     * - cos(β) = cos(φ) * cos(Δλ)
     * - R = rayon de la Terre
     * - h = altitude du satellite
     * 
     * @param userLat Latitude de l'utilisateur en degrés
     * @param userLon Longitude de l'utilisateur en degrés
     * @param satLon Longitude du satellite en degrés (positif = Ouest, négatif = Est)
     * @return Élévation en degrés (0° = horizon, 90° = zénith)
     */
    fun calculateElevation(userLat: Double, userLon: Double, satLon: Double): Double {
        val latRad = degreesToRadians(userLat)
        val lonDiffRad = degreesToRadians(satLon - userLon)

        // cos(β) = cos(latitude) * cos(différence longitude)
        val cosBeta = cos(latRad) * cos(lonDiffRad)
        
        // Rapport des distances Terre/satellite
        val ratio = EARTH_RADIUS / DIST_TO_GEO
        
        // Calcul de l'élévation
        val numerator = cosBeta - ratio
        val denominator = sqrt(1 - cosBeta * cosBeta)
        
        // Protection contre la division par zéro
        return if (denominator != 0.0) {
            radiansToDegrees(atan2(numerator, denominator))
        } else {
            90.0 // Directement au zénith
        }
    }

    /**
     * Calcule l'angle de polarisation (Skew)
     * 
     * Le skew représente la rotation nécessaire du LNB pour aligner
     * la polarisation du signal avec celle du satellite.
     * 
     * FORMULE:
     * skew = atan(sin(Δλ) / tan(φ))
     * 
     * Où:
     * - Δλ = différence de longitude
     * - φ = latitude de l'utilisateur
     * 
     * @param userLat Latitude de l'utilisateur en degrés
     * @param userLon Longitude de l'utilisateur en degrés
     * @param satLon Longitude du satellite en degrés (positif = Ouest, négatif = Est)
     * @return Skew en degrés (angle de rotation du LNB)
     */
    fun calculateSkew(userLat: Double, userLon: Double, satLon: Double): Double {
        val latRad = degreesToRadians(userLat)
        val lonDiffRad = degreesToRadians(satLon - userLon)
        
        // Protection contre la division par zéro (à l'équateur)
        return if (abs(latRad) > 0.001) {
            val skewRad = atan2(sin(lonDiffRad), tan(latRad))
            radiansToDegrees(skewRad)
        } else {
            0.0 // À l'équateur, pas de skew
        }
    }

    /**
     * Calcule la distance à vol d'oiseau entre l'utilisateur et le satellite
     * 
     * FORMULE (loi des cosinus):
     * d = √(R² + (R+h)² - 2*R*(R+h)*cos(β))
     * 
     * @param userLat Latitude de l'utilisateur
     * @param userLon Longitude de l'utilisateur
     * @param satLon Longitude du satellite
     * @return Distance en kilomètres
     */
    fun calculateDistance(userLat: Double, userLon: Double, satLon: Double): Double {
        val latRad = degreesToRadians(userLat)
        val lonDiffRad = degreesToRadians(satLon - userLon)
        
        val cosBeta = cos(latRad) * cos(lonDiffRad)
        
        val a = EARTH_RADIUS * EARTH_RADIUS
        val b = DIST_TO_GEO * DIST_TO_GEO
        val c = 2 * EARTH_RADIUS * DIST_TO_GEO * cosBeta
        
        return sqrt(a + b - c)
    }

    /**
     * Calcule la qualité du signal estimée en fonction de l'alignement
     * 
     * @param targetAzimuth Azimut cible
     * @param currentAzimuth Azimut actuel (capteur)
     * @param targetElevation Élévation cible
     * @param deviceTilt Inclinaison actuelle de l'appareil
     * @return Qualité du signal en pourcentage (0-100)
     */
    fun calculateSignalQuality(
        targetAzimuth: Double,
        currentAzimuth: Float,
        targetElevation: Double,
        deviceTilt: Float
    ): Int {
        // Différence d'azimut
        val azimuthDiff = abs(targetAzimuth - currentAzimuth.toDouble())
        val normalizedAzimuthDiff = if (azimuthDiff > 180) 360 - azimuthDiff else azimuthDiff
        
        // Différence d'élévation (approximation avec l'inclinaison)
        val elevationDiff = abs(targetElevation - (90 - deviceTilt))
        
        // Score basé sur une gaussienne
        val azimuthScore = kotlin.math.exp(-(normalizedAzimuthDiff * normalizedAzimuthDiff) / (2 * 100))
        val elevationScore = kotlin.math.exp(-(elevationDiff * elevationDiff) / (2 * 100))
        
        return ((azimuthScore * elevationScore) * 100).toInt().coerceIn(0, 100)
    }

    /**
     * Formate un angle pour affichage avec précision
     */
    fun formatAngle(angle: Double, decimals: Int = 2): String {
        return "%.${decimals}f°".format(angle)
    }

    /**
     * Formate une direction cardinale
     */
    fun getCardinalDirection(angle: Double): String {
        val directions = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
                                  "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val index = ((angle + 11.25) / 22.5).toInt() % 16
        return directions[index]
    }

    /**
     * Détermine si l'alignement est optimal
     * 
     * @param azimuthDiff Différence d'azimut en degrés
     * @param elevationDiff Différence d'élévation en degrés
     * @return true si l'alignement est optimal (marge de 3°)
     */
    fun isAligned(azimuthDiff: Double, elevationDiff: Double): Boolean {
        return azimuthDiff <= 3.0 && elevationDiff <= 3.0
    }
}
