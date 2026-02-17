package com.example.satfinderpro.utils

import android.content.Context
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.content.ContextCompat
import com.example.satfinderpro.R

/**
 * Gestionnaire de son et vibration pour l'alignement satellite
 * Joue un son et vibre quand le satellite est aligné
 */
class SoundManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var lastBeepTime = 0L
    private val BEEP_COOLDOWN = 2000L // 2 secondes entre les beeps

    /**
     * Joue un son de notification quand le satellite est aligné
     */
    fun playAlignmentBeep() {
        val currentTime = System.currentTimeMillis()
        
        // Éviter les beeps trop fréquents
        if (currentTime - lastBeepTime < BEEP_COOLDOWN) {
            return
        }
        
        lastBeepTime = currentTime
        
        try {
            // Utiliser le son de notification système
            val notificationUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, notificationUri)
                setVolume(1.0f, 1.0f)
                prepare()
                start()
            }
        } catch (e: Exception) {
            // Fallback: jouer un son de ressource raw si disponible
            playFallbackSound()
        }
        
        // Vibration
        vibrate()
    }
    
    /**
     * Son de fallback si le son système n'est pas disponible
     */
    private fun playFallbackSound() {
        // Créer un beep avec ToneGenerator si MediaPlayer échoue
        try {
            val toneGenerator = android.media.ToneGenerator(
                android.media.AudioManager.STREAM_NOTIFICATION, 
                100
            )
            toneGenerator.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 500)
        } catch (e: Exception) {
            // Ignorer si le son ne peut pas être joué
        }
    }
    
    /**
     * Fait vibrer l'appareil
     */
    private fun vibrate() {
        val vibrator = ContextCompat.getSystemService(context, Vibrator::class.java)
        
        vibrator?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                it.vibrate(
                    VibrationEffect.createOneShot(
                        500, // 500ms
                        VibrationEffect.DEFAULT_AMPLITUDE
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                it.vibrate(500)
            }
        }
    }
    
    /**
     * Libère les ressources
     */
    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
