package com.example.satfinderpro.repository

import com.example.satfinderpro.data.AlignmentHistory
import com.example.satfinderpro.data.AppDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Repository pour la gestion de l'historique des alignements
 * Suit le pattern Repository pour encapsuler la logique d'accès aux données
 */
class HistoryRepository(private val database: AppDatabase) {

    private val historyDao = database.historyDao()

    /**
     * Sauvegarde un nouvel alignement dans la base de données
     * @param history L'alignement à sauvegarder
     */
    suspend fun saveAlignment(history: AlignmentHistory) {
        historyDao.insert(history)
    }

    /**
     * Récupère tout l'historique des alignements
     * @return Liste de tous les alignements
     */
    suspend fun getAllHistory(): List<AlignmentHistory> {
        return historyDao.getAllHistory()
    }

    /**
     * Récupère tout l'historique sous forme de Flow pour les mises à jour en temps réel
     * @return Flow de liste d'alignements
     */
    fun getAllHistoryAsFlow(): Flow<List<AlignmentHistory>> = flow {
        emit(historyDao.getAllHistory())
    }

    /**
     * Supprime un alignement de l'historique
     * @param history L'alignement à supprimer
     */
    suspend fun deleteAlignment(history: AlignmentHistory) {
        historyDao.delete(history)
    }

    /**
     * Supprime tout l'historique
     */
    suspend fun deleteAllHistory() {
        val allHistory = historyDao.getAllHistory()
        allHistory.forEach { history ->
            historyDao.delete(history)
        }
    }
}
