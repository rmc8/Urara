package com.rmc8.android.urara.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TipTierUiModel(
    val productId: String,
    val title: String,
    val formattedPrice: String,
    val productDetails: ProductDetails,
)

class TipJarBillingManager(
    context: Context,
    private val onThankYou: () -> Unit,
    private val onError: (String) -> Unit,
) : PurchasesUpdatedListener {
    private val _tiers = MutableStateFlow<List<TipTierUiModel>>(emptyList())
    val tiers: StateFlow<List<TipTierUiModel>> = _tiers.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val billingClient: BillingClient =
        BillingClient
            .newBuilder(context)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams
                    .newBuilder()
                    .enableOneTimeProducts()
                    .build(),
            ).build()

    fun startConnection() {
        _isLoading.value = true
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        queryProducts()
                    } else {
                        _isLoading.value = false
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isLoading.value = false
                }
            },
        )
    }

    private fun queryProducts() {
        val productList =
            PRODUCT_IDS.map { id ->
                QueryProductDetailsParams.Product
                    .newBuilder()
                    .setProductId(id)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            }
        val params =
            QueryProductDetailsParams
                .newBuilder()
                .setProductList(productList)
                .build()
        billingClient.queryProductDetailsAsync(params) { result, queryResult ->
            _isLoading.value = false
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                _tiers.value =
                    queryResult.productDetailsList.orEmpty().mapNotNull { details ->
                        val price = details.oneTimePurchaseOfferDetails?.formattedPrice ?: return@mapNotNull null
                        TipTierUiModel(
                            productId = details.productId,
                            title = details.name,
                            formattedPrice = price,
                            productDetails = details,
                        )
                    }
            }
        }
    }

    fun launchPurchase(
        activity: Activity,
        tier: TipTierUiModel,
    ) {
        val productParams =
            BillingFlowParams.ProductDetailsParams
                .newBuilder()
                .setProductDetails(tier.productDetails)
                .build()
        val flowParams =
            BillingFlowParams
                .newBuilder()
                .setProductDetailsParamsList(listOf(productParams))
                .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    override fun onPurchasesUpdated(
        result: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            purchases.forEach { purchase ->
                if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                    val consumeParams =
                        ConsumeParams
                            .newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                    billingClient.consumeAsync(consumeParams) { consumeResult, _ ->
                        if (consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            onThankYou()
                        }
                    }
                }
            }
        } else if (result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
            onError(result.debugMessage.ifBlank { "Billing error (${result.responseCode})" })
        }
    }

    fun endConnection() {
        billingClient.endConnection()
    }

    companion object {
        val PRODUCT_IDS =
            listOf(
                "urara_tip_small",
                "urara_tip_medium",
                "urara_tip_large",
            )
    }
}
