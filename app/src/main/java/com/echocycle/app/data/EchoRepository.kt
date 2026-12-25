package com.echocycle.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.echocycle.app.model.EchoState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.echoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "echo_cycle_prefs"
)

object EchoRepository {
    private val STATE_KEY = stringPreferencesKey("echo_state_json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val mutex = Mutex()
    private lateinit var appContext: Context

    fun init(context: Context) {
        if (!::appContext.isInitialized) {
            appContext = context.applicationContext
        }
    }

    fun observeState(context: Context? = null): Flow<EchoState> {
        val ctx = context?.applicationContext ?: appContext
        return ctx.echoDataStore.data
            .catch { cause ->
                if (cause is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                else throw cause
            }
            .map { prefs -> decode(prefs[STATE_KEY]) }
    }

    suspend fun getState(context: Context): EchoState {
        init(context)
        return observeState(context).first()
    }

    suspend fun updateState(
        context: Context,
        transform: (EchoState) -> EchoState
    ): EchoState = mutex.withLock {
        init(context)
        var updated = EchoState()
        context.applicationContext.echoDataStore.edit { prefs ->
            val current = decode(prefs[STATE_KEY])
            updated = transform(current)
            prefs[STATE_KEY] = json.encodeToString(EchoState.serializer(), updated)
        }
        updated
    }

    private fun decode(raw: String?): EchoState {
        if (raw.isNullOrBlank()) return EchoState()
        return runCatching {
            json.decodeFromString(EchoState.serializer(), raw)
        }.getOrElse {
            EchoState()
        }
    }
}
