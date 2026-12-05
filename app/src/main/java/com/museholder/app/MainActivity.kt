package com.museholder.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.museholder.app.data.AccountRepository
import com.museholder.app.model.Account
import com.museholder.app.ui.AccountViewModel
import com.museholder.app.ui.WebViewActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF0B0B0F),
                    surface = Color(0xFF1A1A22),
                    primary = Color(0xFF4F7CFF),
                    onBackground = Color.White,
                    onSurface = Color.White,
                ),
            ) {
                MainScreen()
            }
        }
    }
}

private fun formatLastActive(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd/MM HH:mm", Locale("id", "ID")).format(Date(millis))
}

@Composable
private fun MainScreen() {
    val context = LocalContext.current
    val viewModel: AccountViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AccountViewModel(
                    AccountRepository(context.applicationContext),
                ) as T
            }
        },
    )
    val accounts by viewModel.accounts.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var accountToDelete by remember { mutableStateOf<Account?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0F))
            .padding(16.dp),
    ) {
        // Header gradient biru-ungu, mengikuti screenshot.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF6366F1),
                            Color(0xFF8B5CF6),
                            Color(0xFF3B82F6),
                        ),
                    ),
                )
                .padding(20.dp),
        ) {
            Column {
                Text(
                    text = "Muse Holder",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Kelola banyak akun Muse dalam 1 aplikasi",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (accounts.size >= AccountRepository.MAX_ACCOUNTS) {
                        Toast.makeText(
                            context,
                            "Maksimal ${AccountRepository.MAX_ACCOUNTS} akun",
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        showAddDialog = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4F7CFF),
                ),
                modifier = Modifier.weight(1f),
            ) { Text("+ Tambah Akun") }
            Spacer(modifier = Modifier.width(12.dp))
            OutlinedButton(
                onClick = {
                    viewModel.refreshAll()
                    Toast.makeText(context, "Diperbarui", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
            ) { Text("Refresh") }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "${accounts.size}/10 akun",
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
        Text(
            // Placeholder JUJUR: MVP tidak membaca notifikasi Muse.
            text = "— pesan menunggu (belum didukung di MVP)",
            color = Color.Gray,
            fontSize = 12.sp,
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (accounts.isEmpty()) {
            Text(
                text = "Belum ada akun. Ketuk \"+ Tambah Akun\" untuk menambahkan akun Muse.",
                color = Color.Gray,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(accounts, key = { it.id }) { account ->
                    AccountCard(
                        account = account,
                        onOpen = {
                            viewModel.markOpened(account.id)
                            val intent = Intent(context, WebViewActivity::class.java).apply {
                                putExtra(WebViewActivity.EXTRA_ACCOUNT_ID, account.id)
                                putExtra(WebViewActivity.EXTRA_ACCOUNT_NAME, account.displayName)
                            }
                            context.startActivity(intent)
                        },
                        onEdit = { editingAccount = account },
                        onDelete = { accountToDelete = account },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AccountDialog(
            title = "Tambah Akun",
            initialName = "",
            initialEmail = "",
            onDismiss = { showAddDialog = false },
            onSave = { name, email ->
                viewModel.addAccount(name, email) { ok ->
                    if (!ok) {
                        Toast.makeText(
                            context,
                            "Maksimal ${AccountRepository.MAX_ACCOUNTS} akun",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
                showAddDialog = false
            },
        )
    }

    editingAccount?.let { account ->
        AccountDialog(
            title = "Edit Akun",
            initialName = account.displayName,
            initialEmail = account.email,
            onDismiss = { editingAccount = null },
            onSave = { name, email ->
                viewModel.updateAccount(account.copy(displayName = name, email = email))
                editingAccount = null
            },
        )
    }

    accountToDelete?.let { account ->
        AlertDialog(
            onDismissRequest = { accountToDelete = null },
            title = { Text("Hapus akun?") },
            text = {
                Text("Akun \"${account.displayName}\" (${account.email}) akan dihapus dari aplikasi ini.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAccount(account.id)
                    accountToDelete = null
                }) { Text("Hapus", color = Color(0xFFFF8A80)) }
            },
            dismissButton = {
                TextButton(onClick = { accountToDelete = null }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun AccountCard(
    account: Account,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A22)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8B5CF6)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = account.displayName.firstOrNull()?.uppercase() ?: "?",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = account.displayName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                        if (account.isSample) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CONTOH",
                                color = Color(0xFFFFD54F),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(text = account.email, color = Color.Gray, fontSize = 13.sp)
                    Text(
                        text = "● Aktif — terakhir ${formatLastActive(account.lastActiveMillis)}",
                        color = Color(0xFF4CAF50),
                        fontSize = 12.sp,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row {
                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4F7CFF),
                    ),
                    modifier = Modifier.weight(1f),
                ) { Text("Buka") }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                ) { Text("Edit") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF5B1F1F),
                    ),
                    modifier = Modifier.weight(1f),
                ) { Text("Hapus") }
            }
        }
    }
}

@Composable
private fun AccountDialog(
    title: String,
    initialName: String,
    initialEmail: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialEmail) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama tampilan") },
                    placeholder = { Text("Muse Utama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    placeholder = { Text("nama@email.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = error ?: "", color = Color(0xFFFF8A80), fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    name.isBlank() -> error = "Nama tampilan wajib diisi."
                    email.isBlank() || !email.contains("@") -> error = "Email tidak valid."
                    else -> onSave(name, email)
                }
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}
