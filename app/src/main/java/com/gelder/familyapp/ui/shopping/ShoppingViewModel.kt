package com.gelder.familyapp.ui.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gelder.familyapp.data.ShoppingItem
import com.gelder.familyapp.data.ShoppingRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShoppingViewModel(
    private val repo: ShoppingRepository = ShoppingRepository(),
) : ViewModel() {

    val error = MutableStateFlow<String?>(null)
    val hideBought = MutableStateFlow(false)

    val items: StateFlow<List<ShoppingItem>?> = repo.observeItems()
        .catch { error.value = it.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        launchSafely {
            repo.migrateRenamedSections()
            repo.seedIfEmpty()
        }
    }

    fun add(name: String, section: String) {
        if (name.isBlank()) return
        val who = Firebase.auth.currentUser?.displayName?.substringBefore(' ')
        launchSafely { repo.add(name, section, who) }
    }

    fun toggle(item: ShoppingItem) = launchSafely { repo.setBought(item.id, !item.bought) }
    fun delete(item: ShoppingItem) = launchSafely { repo.delete(item.id) }
    fun resetTicks() = launchSafely { repo.resetBought(items.value.orEmpty()) }
    fun clearBought() = launchSafely { repo.clearBought(items.value.orEmpty()) }

    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try { block() } catch (e: Exception) { error.value = e.message }
        }
    }
}
