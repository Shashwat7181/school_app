package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RoleProfile
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.saraswatiPrefs by preferencesDataStore(name = "saraswati_session_prefs")

data class StoredAuthState(
    val accessToken: String = "",
    val refreshToken: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val profile: RoleProfile? = null,
)

class SessionStore(private val context: Context) {
    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("sb_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("sb_refresh_token")
        val USER_ID = stringPreferencesKey("sb_user_id")
        val USER_EMAIL = stringPreferencesKey("sb_user_email")
        val PROFILE_JSON = stringPreferencesKey("sb_profile_json")
        val DARK_MODE = booleanPreferencesKey("ui_dark_mode")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("auth_biometric_enabled")
        val ONBOARDING_SEEN = booleanPreferencesKey("ui_onboarding_seen")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val ACTIVE_SESSION = stringPreferencesKey("academic_session")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_epoch_ms")
    }

    val authState: Flow<StoredAuthState> = context.saraswatiPrefs.data.map { prefs ->
        val profileJson = prefs[Keys.PROFILE_JSON].orEmpty()
        StoredAuthState(
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            userId = prefs[Keys.USER_ID].orEmpty(),
            userEmail = prefs[Keys.USER_EMAIL].orEmpty(),
            profile = decodeProfile(profileJson),
        )
    }

    val isDarkMode: Flow<Boolean> = context.saraswatiPrefs.data.map { it[Keys.DARK_MODE] ?: false }
    val biometricEnabled: Flow<Boolean> = context.saraswatiPrefs.data.map { it[Keys.BIOMETRIC_ENABLED] ?: false }
    val hasSeenOnboarding: Flow<Boolean> = context.saraswatiPrefs.data.map { it[Keys.ONBOARDING_SEEN] ?: false }
    val notificationsEnabled: Flow<Boolean> = context.saraswatiPrefs.data.map { it[Keys.NOTIFICATIONS_ENABLED] ?: true }
    val activeAcademicSession: Flow<String> = context.saraswatiPrefs.data.map { it[Keys.ACTIVE_SESSION] ?: "Session 2026-27" }
    val lastSyncMs: Flow<Long> = context.saraswatiPrefs.data.map { it[Keys.LAST_SYNC_MS] ?: 0L }

    suspend fun currentAuth(): StoredAuthState = authState.first()

    suspend fun saveAuthSession(
        accessToken: String,
        refreshToken: String,
        userId: String,
        userEmail: String,
        profile: RoleProfile?,
    ) {
        context.saraswatiPrefs.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USER_EMAIL] = userEmail
            if (profile != null) {
                prefs[Keys.PROFILE_JSON] = encodeProfile(profile)
            }
        }
    }

    suspend fun clearAuthSession() {
        context.saraswatiPrefs.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.PROFILE_JSON)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.saraswatiPrefs.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.saraswatiPrefs.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun markOnboardingSeen() {
        context.saraswatiPrefs.edit { it[Keys.ONBOARDING_SEEN] = true }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.saraswatiPrefs.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setActiveAcademicSession(label: String) {
        context.saraswatiPrefs.edit { it[Keys.ACTIVE_SESSION] = label }
    }

    suspend fun updateLastSync(ms: Long) {
        context.saraswatiPrefs.edit { it[Keys.LAST_SYNC_MS] = ms }
    }

    private fun encodeProfile(p: RoleProfile): String = JSONObject().apply {
        put("id", p.id)
        put("role", p.role.wireValue)
        put("label", p.label)
        put("shortLabel", p.shortLabel)
        put("userName", p.userName)
        put("designation", p.designation)
        put("email", p.email)
        put("departmentOrClass", p.departmentOrClass)
        put("assignedClass", p.assignedClass ?: "")
        put("initials", p.initials)
    }.toString()

    private fun decodeProfile(raw: String): RoleProfile? {
        if (raw.isBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val roleStr = obj.optString("role")
            val dept = obj.optString("departmentOrClass")
            RoleProfile(
                id = obj.optString("id"),
                role = UserRole.fromRaw(roleStr, dept),
                label = obj.optString("label"),
                shortLabel = obj.optString("shortLabel"),
                userName = obj.optString("userName"),
                designation = obj.optString("designation"),
                email = obj.optString("email"),
                departmentOrClass = dept,
                assignedClass = obj.optString("assignedClass").takeIf { it.isNotBlank() },
                initials = obj.optString("initials").ifBlank { "VS" },
            )
        }.getOrNull()
    }
}
