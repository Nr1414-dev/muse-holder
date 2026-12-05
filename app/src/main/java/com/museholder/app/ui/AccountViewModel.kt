package com.museholder.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.museholder.app.data.AccountRepository
import com.museholder.app.model.Account
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AccountViewModel(
    private val repository: AccountRepository,
) : ViewModel() {

    val accounts: StateFlow<List<Account>> = repository.accountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch { repository.seedSamplesIfNeeded() }
    }

    fun addAccount(displayName: String, email: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(repository.add(displayName, email))
        }
    }

    fun updateAccount(account: Account) {
        viewModelScope.launch { repository.update(account) }
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch { repository.delete(accountId) }
    }

    fun refreshAll() {
        viewModelScope.launch { repository.refreshAll() }
    }

    fun markOpened(accountId: String) {
        viewModelScope.launch { repository.markOpened(accountId) }
    }
}
