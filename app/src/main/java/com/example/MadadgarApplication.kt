package com.example

import android.app.Application
import com.example.data.local.MadadgarDatabase
import com.example.data.local.SessionPreferencesDataStore
import com.example.data.repository.MadadgarRepository
import com.example.data.repository.MarketplaceRepository

class MadadgarApplication : Application() {
    val database: MadadgarDatabase by lazy { MadadgarDatabase.getInstance(this) }
    val sessionPrefsStore: SessionPreferencesDataStore by lazy { SessionPreferencesDataStore(this) }
    val repository: MadadgarRepository by lazy {
        MadadgarRepository(
            categoryDao = database.categoryDao(),
            profileDao = database.profileDao(),
            prefsStore = sessionPrefsStore
        )
    }
    val marketplaceRepository: MarketplaceRepository by lazy {
        MarketplaceRepository(
            dao = database.marketplaceDao(),
            categoryDao = database.categoryDao()
        )
    }
}
