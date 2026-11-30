package com.example.di

import android.content.Context
import com.example.data.local.SessionPreferences
import com.example.data.repository.AccountRepository
import com.example.data.repository.AdRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.ContentRepository
import com.example.data.repository.OperationsRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val sessionPreferences = SessionPreferences(appContext)
    val authRepository = AuthRepository(sessionPreferences)
    val accountRepository = AccountRepository()
    val contentRepository = ContentRepository()
    val adRepository = AdRepository()
    val operationsRepository = OperationsRepository(
        accountRepo = accountRepository,
        contentRepo = contentRepository,
        adRepo = adRepository
    )
}
