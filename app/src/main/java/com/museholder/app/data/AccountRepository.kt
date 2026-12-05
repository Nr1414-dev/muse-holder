package com.museholder.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.museholder.app.model.Account
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Penyimpanan lokal: DataStore Preferences + satu string JSON.
 *
 * Pilihan ini yang dipakai MVP (bukan Room) karena:
 * - datanya kecil (maks 10 akun, hanya nama + email + waktu),
 * - tidak butuh query rumit / relasi / migrasi skema,
 * - tidak butuh annotation processing tambahan (KSP/Room),
 *   jadi build lebih ringan dan kecil kemungkinan gagal di GitHub Actions.
 * Kalau nanti akun bertambah banyak atau butuh pencarian/filter,
 * baru pindah ke Room — itu sudah dicatat di README sebagai rencana berikut.
 *
 * Semua data hanya ada di HP pengguna. Repository ini tidak pernah
 * melakukan panggilan jaringan.
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "muse_holder")

class AccountRepository(context: Context) {

    private val dataStore = context.applicationContext.dataStore
    private val json = Json { ignoreUnknownKeys = true }

    private val accountsKey = stringPreferencesKey("accounts_json")
    private val seededKey = booleanPreferencesKey("sample_seeded")

    val accountsFlow: Flow<List<Account>> = dataStore.data.map { prefs ->
        val raw = prefs[accountsKey].orEmpty()
        if (raw.isBlank()) emptyList() else runCatching {
            json.decodeFromString<List<Account>>(raw)
        }.getOrDefault(emptyList())
    }

    /** Dipanggil sekali saat pertama kali dibuka: isi 2 akun CONTOH. */
    suspend fun seedSamplesIfNeeded() {
        val prefs = dataStore.data.first()
        if (prefs[seededKey] == true) return
        if (prefs[accountsKey].isNullOrBlank()) {
            val now = System.currentTimeMillis()
            val samples = listOf(
                Account(
                    id = UUID.randomUUID().toString(),
                    displayName = "Muse Utama",
                    email = "muse.utama@contoh.id",
                    lastActiveMillis = now,
                    isSample = true,
                ),
                Account(
                    id = UUID.randomUUID().toString(),
                    displayName = "Muse Kedua",
                    email = "muse.kedua@contoh.id",
                    lastActiveMillis = now,
                    isSample = true,
                ),
            )
            saveAll(samples)
        }
        dataStore.edit { it[seededKey] = true }
    }

    suspend fun add(displayName: String, email: String): Boolean {
        val current = accountsFlow.first()
        if (current.size >= MAX_ACCOUNTS) return false
        val account = Account(
            id = UUID.randomUUID().toString(),
            displayName = displayName.trim(),
            email = email.trim(),
            lastActiveMillis = System.currentTimeMillis(),
        )
        saveAll(current + account)
        return true
    }

    suspend fun update(account: Account) {
        val current = accountsFlow.first()
        saveAll(current.map { if (it.id == account.id) account else it })
    }

    suspend fun delete(accountId: String) {
        val current = accountsFlow.first()
        saveAll(current.filterNot { it.id == accountId })
    }

    /** Refresh MVP: muat ulang dari DataStore dan perbarui waktu "terakhir"
     *  semua akun ke sekarang. Ini HANYA penanda lokal — MVP tidak
     *  mengecek status login / kuota asli ke muse.ai (lihat README). */
    suspend fun refreshAll() {
        val now = System.currentTimeMillis()
        val current = accountsFlow.first()
        saveAll(current.map { it.copy(lastActiveMillis = now) })
    }

    suspend fun markOpened(accountId: String) {
        val current = accountsFlow.first()
        saveAll(
            current.map {
                if (it.id == accountId) it.copy(lastActiveMillis = System.currentTimeMillis())
                else it
            },
        )
    }

    private suspend fun saveAll(accounts: List<Account>) {
        dataStore.edit { prefs ->
            prefs[accountsKey] = json.encodeToString(accounts)
        }
    }

    companion object {
        const val MAX_ACCOUNTS = 10
    }
}
