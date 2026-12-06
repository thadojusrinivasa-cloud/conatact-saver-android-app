package com.example.chatspromoclone.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object DataManager {

    private const val PREFS_NAME = "chatspromo_clone_prefs"
    private const val KEY_EXTRACTED_NUMBERS = "extracted_phone_numbers"

    private val _extractedNumbersFlow = MutableStateFlow<Set<String>>(emptySet())
    val extractedNumbersFlow: StateFlow<Set<String>> = _extractedNumbersFlow.asStateFlow()

    private fun getPreferences(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun init(context: Context) {
        refreshFromDisk(context)
    }

    fun refreshFromDisk(context: Context) {
        _extractedNumbersFlow.value = getNumbers(context)
    }

    @Synchronized
    fun addNumber(context: Context, number: String) {
        addNumbers(context, listOf(number))
    }

    @Synchronized
    fun addNumbers(context: Context, numbers: Collection<String>) {
        if (numbers.isEmpty()) return

        val prefs = getPreferences(context)
        // Always copy the Set returned by getStringSet before mutating it.
        val current = HashSet(prefs.getStringSet(KEY_EXTRACTED_NUMBERS, emptySet()) ?: emptySet())
        val changed = current.addAll(numbers)
        if (changed) {
            prefs.edit()
                .putStringSet(KEY_EXTRACTED_NUMBERS, current)
                .apply()
            _extractedNumbersFlow.value = current.toSet()
        }
    }

    fun getNumbers(context: Context): Set<String> {
        val prefs = getPreferences(context)
        return HashSet(prefs.getStringSet(KEY_EXTRACTED_NUMBERS, emptySet()) ?: emptySet())
    }

    fun getCount(context: Context): Int = getNumbers(context).size

    @Synchronized
    fun clearNumbers(context: Context) {
        val prefs = getPreferences(context)
        prefs.edit()
            .remove(KEY_EXTRACTED_NUMBERS)
            .apply()
        _extractedNumbersFlow.value = emptySet()
    }
}
