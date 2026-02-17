package com.example.satfinderpro.data

data class Satellite(
    val name: String,
    val longitude: Double, // Positive for East, Negative for West
    val region: String = ""
) {
    companion object {
        /**
         * 📍 SATELLITES AVEC COORDONNÉES EXACTES
         * 
         * Convention : Est = positif, Ouest = négatif
         * Tous les satellites géostationnaires sont sur l'équateur (latitude = 0°)
         */
        val NILESAT = Satellite("Nilesat 7°W", -7.0, "Africa/MENA")
        val ASTRA = Satellite("Astra 19.2°E", 19.2, "Europe")
        val HOTBIRD = Satellite("Hotbird 13°E", 13.0, "Europe")
        val EUTELSAT_7E = Satellite("Eutelsat 7°E", 7.0, "Europe/MENA")
        val ARABSAT = Satellite("Arabsat 26°E", 26.0, "Middle East")
        
        val ALL_SATELLITES = listOf(NILESAT, ASTRA, HOTBIRD, EUTELSAT_7E, ARABSAT)
        
        /**
         * 🧪 Satellites pour test Casablanca
         */
        val TEST_SATELLITES = listOf(NILESAT, ASTRA, EUTELSAT_7E)
    }
}
