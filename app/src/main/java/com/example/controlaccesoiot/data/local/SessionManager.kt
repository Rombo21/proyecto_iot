package com.example.controlaccesoiot.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.controlaccesoiot.data.model.LoginResponse

/**
 * Persiste el token JWT y los datos de sesión del usuario autenticado.
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(login: LoginResponse) {
        val u = login.usuario
        prefs.edit().apply {
            putString(KEY_TOKEN, login.token)
            putInt(KEY_USER_ID, u.idUsuario)
            putInt(KEY_DEPT_ID, u.idDepartamento ?: -1)
            putString(KEY_NAME, u.nombre)
            putString(KEY_EMAIL, u.email)
            putString(KEY_ROLE, u.rol)
            putString(KEY_DEPT_NUM, u.departamento?.numero ?: u.deptoNumero ?: "")
            putString(KEY_DEPT_TOWER, u.departamento?.torre ?: u.deptoTorre ?: "")
            apply()
        }
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getUserId(): Int = prefs.getInt(KEY_USER_ID, -1)

    fun getDepartamentoId(): Int = prefs.getInt(KEY_DEPT_ID, -1)

    fun getUserName(): String = prefs.getString(KEY_NAME, "") ?: ""

    fun getUserEmail(): String = prefs.getString(KEY_EMAIL, "") ?: ""

    fun getUserRole(): String = prefs.getString(KEY_ROLE, "") ?: ""

    fun getDepartamentoLabel(): String {
        if (isSuperAdmin()) return "Administración General"
        val torre = prefs.getString(KEY_DEPT_TOWER, "") ?: ""
        val numero = prefs.getString(KEY_DEPT_NUM, "") ?: ""
        return listOf(torre, if (numero.isNotBlank()) "Depto $numero" else "")
            .filter { it.isNotBlank() }
            .joinToString(" - ")
    }

    fun isSuperAdmin(): Boolean = getUserRole().equals("SUPER_ADMIN", ignoreCase = true)

    fun isAdmin(): Boolean = getUserRole().equals("ADMIN", ignoreCase = true)

    fun isAnyAdmin(): Boolean = isAdmin() || isSuperAdmin()

    fun isLoggedIn(): Boolean = !getToken().isNullOrBlank() && getUserId() > 0

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "control_acceso_session"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_USER_ID = "id_usuario"
        private const val KEY_DEPT_ID = "id_departamento"
        private const val KEY_NAME = "nombre"
        private const val KEY_EMAIL = "email"
        private const val KEY_ROLE = "rol"
        private const val KEY_DEPT_NUM = "depto_numero"
        private const val KEY_DEPT_TOWER = "depto_torre"
    }
}
