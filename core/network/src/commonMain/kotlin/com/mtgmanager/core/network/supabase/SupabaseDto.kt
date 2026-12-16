package com.mtgmanager.core.network.supabase

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupabaseAuthRequest(
    val email: String,
    val password: String,
)

@Serializable
data class SupabaseInviteSignUpRequest(
    val email: String,
    val password: String,
    val inviteCode: String,
)

@Serializable
data class SupabaseInviteSignUpResponseDto(
    val ok: Boolean = false,
    val userId: String? = null,
    val email: String? = null,
    val emailConfirmationRequired: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

@Serializable
data class SupabaseRecoverRequest(
    val email: String,
)

@Serializable
data class SupabaseVerifyOtpRequest(
    val email: String,
    val token: String,
    val type: String = "recovery",
)

@Serializable
data class SupabaseUpdatePasswordRequest(
    val password: String,
)

@Serializable
data class SupabaseRefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class SupabaseAuthUserDto(
    val id: String,
    val email: String? = null,
)

@Serializable
data class SupabaseAuthResponseDto(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("expires_at") val expiresAt: Long? = null,
    val user: SupabaseAuthUserDto? = null,
    val id: String? = null,
    val email: String? = null,
)

@Serializable
data class SupabaseErrorDto(
    val error: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
    val msg: String? = null,
    val message: String? = null,
    val hint: String? = null,
    val code: String? = null,
)

@Serializable
data class RemoteUserSettingsDto(
    @SerialName("user_id") val userId: String,
    @SerialName("price_provider") val priceProvider: String,
    @SerialName("price_metric") val priceMetric: String,
    @SerialName("display_currency") val displayCurrency: String,
    @SerialName("theme_mode") val themeMode: String,
    @SerialName("preferred_language") val preferredLanguage: String,
    @SerialName("auto_update_wifi_only") val autoUpdateWifiOnly: Boolean,
    @SerialName("legality_alerts_enabled") val legalityAlertsEnabled: Boolean,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("updated_by_device") val updatedByDevice: String,
    @SerialName("server_updated_at") val serverUpdatedAt: String? = null,
)

@Serializable
data class RemoteBinderDto(
    @SerialName("user_id") val userId: String,
    val id: String,
    val name: String,
    val type: String,
    val description: String? = null,
    @SerialName("color_hex") val colorHex: String? = null,
    @SerialName("icon_name") val iconName: String? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("include_in_total_value") val includeInTotalValue: Boolean = true,
    @SerialName("linked_deck_id") val linkedDeckId: String? = null,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    @SerialName("updated_by_device") val updatedByDevice: String,
    @SerialName("server_updated_at") val serverUpdatedAt: String? = null,
)

@Serializable
data class RemoteCollectionEntryDto(
    @SerialName("user_id") val userId: String,
    val id: String,
    @SerialName("binder_id") val binderId: String,
    @SerialName("scryfall_id") val scryfallId: String,
    @SerialName("oracle_id") val oracleId: String,
    val quantity: Int = 1,
    val finish: String = "nonfoil",
    val condition: String = "NM",
    val language: String = "en",
    @SerialName("is_altered") val isAltered: Boolean = false,
    @SerialName("is_signed") val isSigned: Boolean = false,
    @SerialName("is_misprint") val isMisprint: Boolean = false,
    @SerialName("is_proxy") val isProxy: Boolean = false,
    @SerialName("source_binder_id") val sourceBinderId: String? = null,
    @SerialName("purchase_price") val purchasePrice: Double? = null,
    @SerialName("purchase_currency") val purchaseCurrency: String? = null,
    @SerialName("purchased_at") val purchasedAt: Long? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    @SerialName("updated_by_device") val updatedByDevice: String,
    @SerialName("server_updated_at") val serverUpdatedAt: String? = null,
)

@Serializable
data class RemoteDeckDto(
    @SerialName("user_id") val userId: String,
    val id: String,
    val name: String,
    val format: String,
    val description: String? = null,
    @SerialName("cover_scryfall_id") val coverScryfallId: String? = null,
    @SerialName("color_identity_mask") val colorIdentityMask: Int = 0,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    @SerialName("updated_by_device") val updatedByDevice: String,
    @SerialName("server_updated_at") val serverUpdatedAt: String? = null,
)

@Serializable
data class RemoteDeckCardDto(
    @SerialName("user_id") val userId: String,
    val id: String,
    @SerialName("deck_id") val deckId: String,
    @SerialName("scryfall_id") val scryfallId: String,
    @SerialName("oracle_id") val oracleId: String,
    val board: String = "main",
    val quantity: Int = 1,
    val finish: String = "nonfoil",
    @SerialName("category_tag") val categoryTag: String? = null,
    @SerialName("is_proxy") val isProxy: Boolean = false,
    @SerialName("proxy_quantity") val proxyQuantity: Int = 0,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    @SerialName("updated_by_device") val updatedByDevice: String,
    @SerialName("server_updated_at") val serverUpdatedAt: String? = null,
)

@Serializable
data class RemoteValuationSnapshotDto(
    @SerialName("user_id") val userId: String,
    val id: String,
    @SerialName("scope_type") val scopeType: String,
    @SerialName("scope_id") val scopeId: String = "",
    @SerialName("snapshot_date") val snapshotDate: String,
    val provider: String,
    val currency: String,
    @SerialName("total_value") val totalValue: Double,
    @SerialName("card_count") val cardCount: Int,
    @SerialName("priced_card_count") val pricedCardCount: Int,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    @SerialName("updated_by_device") val updatedByDevice: String,
    @SerialName("server_updated_at") val serverUpdatedAt: String? = null,
)
