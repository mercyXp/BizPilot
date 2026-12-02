package com.inventra.android.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "inventra_prefs")

data class UserSessionPrefs(
    val activeOrgId: String = "org-moses-store",
    val activeBranchId: String = "branch-chamboli",
    val activeWarehouseId: String = "wh-main-shop",
    val userId: String = "local-owner",
    val userName: String = "Aaron Mwamba",
    val userEmail: String = "aaron@inventra.zm",
    val userRole: String = "Store Owner",
    val isOfflineDemoMode: Boolean = false,
    val isDarkMode: Boolean = false,
    val barcodeAutoMode: Boolean = false,
    val dismissedMonthBannerKey: String = "",
    val zraTpin: String = "1002348901",
    val defaultVatRate: Double = 16.0,
    val receiptFooter: String = "Thank you for shopping with us!",
    val lastSyncedAt: Long = 0L,
    val aiEndpointUrl: String = ""
)

@Singleton
class SessionPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ACTIVE_ORG_ID = stringPreferencesKey("active_org_id")
        val ACTIVE_BRANCH_ID = stringPreferencesKey("active_branch_id")
        val ACTIVE_WAREHOUSE_ID = stringPreferencesKey("active_warehouse_id")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_ROLE = stringPreferencesKey("user_role")
        val OFFLINE_DEMO_MODE = booleanPreferencesKey("offline_demo_mode")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val BARCODE_AUTO_MODE = booleanPreferencesKey("barcode_auto_mode")
        val DISMISSED_MONTH_BANNER = stringPreferencesKey("dismissed_month_banner")
        val ZRA_TPIN = stringPreferencesKey("zra_tpin")
        val DEFAULT_VAT_RATE = doublePreferencesKey("default_vat_rate")
        val RECEIPT_FOOTER = stringPreferencesKey("receipt_footer")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val AI_ENDPOINT_URL = stringPreferencesKey("ai_endpoint_url")
    }

    val prefs: Flow<UserSessionPrefs> = context.dataStore.data.map { p ->
        UserSessionPrefs(
            activeOrgId = p[Keys.ACTIVE_ORG_ID] ?: "org-moses-store",
            activeBranchId = p[Keys.ACTIVE_BRANCH_ID] ?: "branch-chamboli",
            activeWarehouseId = p[Keys.ACTIVE_WAREHOUSE_ID] ?: "wh-main-shop",
            userId = p[Keys.USER_ID] ?: "local-owner",
            userName = p[Keys.USER_NAME] ?: "Aaron Mwamba",
            userEmail = p[Keys.USER_EMAIL] ?: "aaron@inventra.zm",
            userRole = p[Keys.USER_ROLE] ?: "Store Owner",
            isOfflineDemoMode = p[Keys.OFFLINE_DEMO_MODE] ?: false,
            isDarkMode = p[Keys.DARK_MODE] ?: false,
            barcodeAutoMode = p[Keys.BARCODE_AUTO_MODE] ?: false,
            dismissedMonthBannerKey = p[Keys.DISMISSED_MONTH_BANNER] ?: "",
            zraTpin = p[Keys.ZRA_TPIN] ?: "1002348901",
            defaultVatRate = p[Keys.DEFAULT_VAT_RATE] ?: 16.0,
            receiptFooter = p[Keys.RECEIPT_FOOTER] ?: "Thank you for shopping with us!",
            lastSyncedAt = p[Keys.LAST_SYNCED_AT] ?: 0L,
            aiEndpointUrl = p[Keys.AI_ENDPOINT_URL] ?: ""
        )
    }

    suspend fun setActiveStore(orgId: String, branchId: String, warehouseId: String) {
        context.dataStore.edit {
            it[Keys.ACTIVE_ORG_ID] = orgId
            it[Keys.ACTIVE_BRANCH_ID] = branchId
            it[Keys.ACTIVE_WAREHOUSE_ID] = warehouseId
        }
    }

    suspend fun setUserProfile(userId: String, name: String, email: String, role: String = "Store Owner") {
        context.dataStore.edit {
            it[Keys.USER_ID] = userId
            it[Keys.USER_NAME] = name
            it[Keys.USER_EMAIL] = email
            it[Keys.USER_ROLE] = role
        }
    }

    suspend fun setOfflineDemoMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_DEMO_MODE] = enabled }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = dark }
    }

    suspend fun setBarcodeAutoMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BARCODE_AUTO_MODE] = enabled }
    }

    suspend fun dismissMonthBanner(monthKey: String) {
        context.dataStore.edit { it[Keys.DISMISSED_MONTH_BANNER] = monthKey }
    }

    suspend fun updateStoreCompliance(zraTpin: String, vatRate: Double, footer: String) {
        context.dataStore.edit {
            it[Keys.ZRA_TPIN] = zraTpin
            it[Keys.DEFAULT_VAT_RATE] = vatRate
            it[Keys.RECEIPT_FOOTER] = footer
        }
    }

    suspend fun updateLastSyncedAt(timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[Keys.LAST_SYNCED_AT] = timestamp }
    }
}
