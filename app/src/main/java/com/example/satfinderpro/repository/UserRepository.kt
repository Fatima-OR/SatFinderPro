package com.example.satfinderpro.repository

import com.example.satfinderpro.data.AppDatabase
import com.example.satfinderpro.data.User

/**
 * Repository pour la gestion des utilisateurs
 * Suit le pattern Repository pour encapsuler la logique d'accès aux données
 */
class UserRepository(private val database: AppDatabase) {

    private val userDao = database.userDao()

    /**
     * Inscrit un nouvel utilisateur dans la base de données
     * @param user L'utilisateur à inscrire
     */
    suspend fun register(user: User) {
        userDao.register(user)
    }

    /**
     * Connecte un utilisateur en vérifiant ses identifiants
     * @param email L'email de l'utilisateur
     * @param password Le mot de passe de l'utilisateur
     * @return L'utilisateur si authentifié, null sinon
     */
    suspend fun login(email: String, password: String): User? {
        val user = userDao.getUserByEmail(email)
        return if (user != null && user.password == password) {
            user
        } else {
            null
        }
    }

    /**
     * Vérifie si un email existe déjà dans la base
     * @param email L'email à vérifier
     * @return true si l'email existe, false sinon
     */
    suspend fun isEmailExists(email: String): Boolean {
        return userDao.getUserByEmail(email) != null
    }
}
