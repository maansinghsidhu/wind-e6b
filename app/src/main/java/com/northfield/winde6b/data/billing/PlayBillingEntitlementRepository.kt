package com.northfield.winde6b.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.winde6b.data.local.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTier {
    FREE,
    PRO,
}

enum class ProProduct(
    val productId: String,
    val productType: String,
    val fallbackPrice: String,
) {
    MONTHLY("winde6b_pro_monthly", BillingClient.ProductType.SUBS, "$4.99 / mo"),
    YEARLY("winde6b_pro_yearly", BillingClient.ProductType.SUBS, "$34.99 / yr"),
    LIFETIME("winde6b_pro_lifetime", BillingClient.ProductType.INAPP, "$59.99 once"),
}

data class ProductOfferDisplay(
    val product: ProProduct,
    val formattedPrice: String,
    val isPlayConnected: Boolean,
)

data class EntitlementState(
    val tier: AppTier = AppTier.FREE,
    val hasActiveStorePurchase: Boolean = false,
    val hasPendingPurchase: Boolean = false,
    val qaPreviewEnabled: Boolean = false,
    val billingConnected: Boolean = false,
    val statusMessage: String? = null,
    val offers: List<ProductOfferDisplay> = ProProduct.entries.map {
        ProductOfferDisplay(it, it.fallbackPrice, isPlayConnected = false)
    },
)

class PlayBillingEntitlementRepository(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository,
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val storePurchasedFlow = MutableStateFlow(false)
    private val pendingPurchaseFlow = MutableStateFlow(false)
    private val billingConnectedFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val productDetailsMap = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())

    val state: StateFlow<EntitlementState> = combine(
        storePurchasedFlow,
        pendingPurchaseFlow,
        preferencesRepository.preferencesFlow,
        billingConnectedFlow,
        statusMessageFlow,
    ) { purchased, pending, prefs, connected, message ->
        val qaPreview = prefs.qaProPreviewEnabled
        val tier = if (purchased || qaPreview) AppTier.PRO else AppTier.FREE
        val details = productDetailsMap.value
        val offers = ProProduct.entries.map { proProduct ->
            val fetched = details[proProduct.productId]
            val price = when (proProduct.productType) {
                BillingClient.ProductType.SUBS ->
                    fetched?.subscriptionOfferDetails?.firstOrNull()
                        ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                else -> fetched?.oneTimePurchaseOfferDetails?.formattedPrice
            } ?: proProduct.fallbackPrice
            ProductOfferDisplay(
                product = proProduct,
                formattedPrice = price,
                isPlayConnected = fetched != null,
            )
        }
        EntitlementState(
            tier = tier,
            hasActiveStorePurchase = purchased,
            hasPendingPurchase = pending,
            qaPreviewEnabled = qaPreview,
            billingConnected = connected,
            statusMessage = message,
            offers = offers,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = EntitlementState(),
    )

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            refreshPurchases()
            queryProducts()
            return
        }
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        billingConnectedFlow.value = true
                        queryProducts()
                        refreshPurchases()
                    } else {
                        billingConnectedFlow.value = false
                    }
                }

                override fun onBillingServiceDisconnected() {
                    billingConnectedFlow.value = false
                }
            },
        )
    }

    fun refreshPurchases() {
        if (!billingClient.isReady) return
        val activeIds = mutableSetOf<String>()
        var hasPending = false

        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
        ) { subsResult, subsPurchases ->
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                subsPurchases.forEach { purchase ->
                    when (purchase.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> {
                            activeIds.addAll(purchase.products)
                            acknowledgeIfNeeded(purchase)
                        }
                        Purchase.PurchaseState.PENDING -> hasPending = true
                    }
                }
            }
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build(),
            ) { inAppResult, inAppPurchases ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    inAppPurchases.forEach { purchase ->
                        when (purchase.purchaseState) {
                            Purchase.PurchaseState.PURCHASED -> {
                                activeIds.addAll(purchase.products)
                                acknowledgeIfNeeded(purchase)
                            }
                            Purchase.PurchaseState.PENDING -> hasPending = true
                        }
                    }
                }
                val validIds = ProProduct.entries.map { it.productId }.toSet()
                storePurchasedFlow.value = activeIds.any { it in validIds }
                pendingPurchaseFlow.value = hasPending
            }
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            statusMessageFlow.value = "Google Play Billing unavailable offline."
            startConnection()
            return
        }
        refreshPurchases()
        statusMessageFlow.value = "Purchase history refreshed from Google Play."
    }

    fun launchPurchase(activity: Activity, product: ProProduct) {
        if (!billingClient.isReady) {
            statusMessageFlow.value = "Google Play Store is not reachable right now."
            startConnection()
            return
        }
        val details = productDetailsMap.value[product.productId]
        if (details == null) {
            statusMessageFlow.value = "Product ${product.productId} is loading from Play Console."
            queryProducts()
            return
        }
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (product.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                statusMessageFlow.value = "No active subscription offer available."
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    fun setQaProPreview(enabled: Boolean) {
        scope.launch {
            preferencesRepository.setQaProPreview(enabled)
            statusMessageFlow.value = null
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val validIds = ProProduct.entries.map { it.productId }.toSet()
                var granted = false
                var pending = false
                purchases?.forEach { purchase ->
                    val matchesKnownSku = purchase.products.any { it in validIds }
                    when {
                        matchesKnownSku && purchase.purchaseState == Purchase.PurchaseState.PURCHASED -> {
                            granted = true
                            acknowledgeIfNeeded(purchase)
                        }
                        matchesKnownSku && purchase.purchaseState == Purchase.PurchaseState.PENDING -> {
                            pending = true
                        }
                    }
                }
                if (granted) {
                    storePurchasedFlow.value = true
                    pendingPurchaseFlow.value = false
                    statusMessageFlow.value = "WindE6B Pro unlocked."
                } else if (pending) {
                    pendingPurchaseFlow.value = true
                    statusMessageFlow.value = "Purchase pending Play confirmation."
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                statusMessageFlow.value = "Purchase canceled."
            }
            else -> {
                statusMessageFlow.value = "Play Billing status: ${billingResult.debugMessage}"
            }
        }
    }

    private fun queryProducts() {
        val subsList = ProProduct.entries
            .filter { it.productType == BillingClient.ProductType.SUBS }
            .map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it.productId)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            }
        val inAppList = ProProduct.entries
            .filter { it.productType == BillingClient.ProductType.INAPP }
            .map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it.productId)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            }

        queryType(subsList)
        queryType(inAppList)
    }

    private fun queryType(products: List<QueryProductDetailsParams.Product>) {
        if (products.isEmpty()) return
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                productDetailsMap.update { current ->
                    current + queryResult.productDetailsList.associateBy { it.productId }
                }
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { _ -> }
    }
}
