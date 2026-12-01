package com.ledger.app

import android.app.Application
import com.ledger.app.data.local.LedgerDatabase
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.ledger.app.data.repository.CurrencyRepository
import com.ledger.app.data.repository.TransactionRepository
import com.ledger.app.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LedgerApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
        container.appScope.launch {
            container.currencyRepository.restoreCache()
            container.currencyRepository.refresh()
        }
    }
}

class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database = LedgerDatabase.get(app)

    val settingsRepository = SettingsRepository(app)
    val transactionRepository = TransactionRepository(database.transactionDao())
    val currencyRepository = CurrencyRepository(database.currencyDao(), settingsRepository)
}
