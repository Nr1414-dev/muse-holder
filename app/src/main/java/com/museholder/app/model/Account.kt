package com.museholder.app.model

import kotlinx.serialization.Serializable

/**
 * Satu akun Muse yang disimpan di HP (lokal saja, tidak dikirim ke server).
 *
 * @param id pengenal unik akun, dipakai juga untuk mengisolasi WebView
 *        (lihat WebViewActivity: suffix diambil dari id tanpa tanda "-").
 * @param displayName nama tampilan yang diisi pengguna, mis. "Muse Utama".
 * @param email alamat email akun.
 * @param lastActiveMillis waktu terakhir akun dibuka / diperbarui, epoch ms.
 * @param isSample true hanya untuk 2 akun CONTOH bawaan MVP — bisa dihapus.
 */
@Serializable
data class Account(
    val id: String,
    val displayName: String,
    val email: String,
    val lastActiveMillis: Long = 0L,
    val isSample: Boolean = false,
)
