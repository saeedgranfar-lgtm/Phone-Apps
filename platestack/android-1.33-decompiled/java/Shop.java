package com.platestack.game;

import android.app.Activity;
import android.content.SharedPreferences;
import android.widget.Toast;
import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.AcknowledgePurchaseResponseListener;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.ProductDetailsResponseListener;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesResponseListener;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryProductDetailsResult;
import com.android.billingclient.api.QueryPurchasesParams;
import java.util.Collections;
import java.util.List;

/* loaded from: classes2.dex */
final class Shop implements PurchasesUpdatedListener {
    static final String PRODUCT = "remove_ads";
    private final Activity activity;
    private BillingClient client;
    private ProductDetails details;
    private final Runnable onChange;
    private volatile boolean owned;
    private final SharedPreferences prefs;
    private volatile String price = "";

    static /* synthetic */ void lambda$apply$2(BillingResult billingResult) {
    }

    Shop(Activity activity, Runnable runnable) {
        this.activity = activity;
        this.onChange = runnable;
        SharedPreferences sharedPreferences = activity.getSharedPreferences("shop", 0);
        this.prefs = sharedPreferences;
        this.owned = sharedPreferences.getBoolean("owned", false);
        BillingClient billingClientBuild = BillingClient.newBuilder(activity).setListener(this).enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).enableAutoServiceReconnection().build();
        this.client = billingClientBuild;
        billingClientBuild.startConnection(new BillingClientStateListener() { // from class: com.platestack.game.Shop.1
            @Override // com.android.billingclient.api.BillingClientStateListener
            public void onBillingServiceDisconnected() {
            }

            @Override // com.android.billingclient.api.BillingClientStateListener
            public void onBillingSetupFinished(BillingResult billingResult) {
                if (billingResult.getResponseCode() != 0) {
                    return;
                }
                Shop.this.loadProduct();
                Shop.this.refresh();
            }
        });
    }

    boolean owned() {
        return this.owned;
    }

    String state() {
        return (this.owned ? "1" : "0") + "|" + this.price;
    }

    void refresh() {
        BillingClient billingClient = this.client;
        if (billingClient == null || !billingClient.isReady()) {
            return;
        }
        this.client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType("inapp").build(), new PurchasesResponseListener() { // from class: com.platestack.game.Shop$$ExternalSyntheticLambda2
            @Override // com.android.billingclient.api.PurchasesResponseListener
            public final void onQueryPurchasesResponse(BillingResult billingResult, List list) {
                this.f$0.lambda$refresh$0(billingResult, list);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$0(BillingResult billingResult, List list) {
        if (billingResult.getResponseCode() == 0) {
            apply(list, true);
        }
    }

    void buy() {
        BillingClient billingClient = this.client;
        if (billingClient == null || !billingClient.isReady() || this.details == null) {
            Toast.makeText(this.activity, "The store is not available right now. Check your connection and try again.", 1).show();
            BillingClient billingClient2 = this.client;
            if (billingClient2 == null || !billingClient2.isReady()) {
                return;
            }
            loadProduct();
            return;
        }
        BillingFlowParams.ProductDetailsParams.Builder productDetails = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(this.details);
        ProductDetails.OneTimePurchaseOfferDetails oneTimePurchaseOfferDetails = this.details.getOneTimePurchaseOfferDetails();
        if (oneTimePurchaseOfferDetails != null && oneTimePurchaseOfferDetails.getOfferToken() != null && !oneTimePurchaseOfferDetails.getOfferToken().isEmpty()) {
            productDetails.setOfferToken(oneTimePurchaseOfferDetails.getOfferToken());
        }
        this.client.launchBillingFlow(this.activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(Collections.singletonList(productDetails.build())).build());
    }

    @Override // com.android.billingclient.api.PurchasesUpdatedListener
    public void onPurchasesUpdated(BillingResult billingResult, List<Purchase> list) {
        if (billingResult.getResponseCode() == 0 && list != null) {
            apply(list, false);
        } else if (billingResult.getResponseCode() == 7) {
            refresh();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadProduct() {
        this.client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(Collections.singletonList(QueryProductDetailsParams.Product.newBuilder().setProductId(PRODUCT).setProductType("inapp").build())).build(), new ProductDetailsResponseListener() { // from class: com.platestack.game.Shop$$ExternalSyntheticLambda0
            @Override // com.android.billingclient.api.ProductDetailsResponseListener
            public final void onProductDetailsResponse(BillingResult billingResult, QueryProductDetailsResult queryProductDetailsResult) {
                this.f$0.lambda$loadProduct$1(billingResult, queryProductDetailsResult);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadProduct$1(BillingResult billingResult, QueryProductDetailsResult queryProductDetailsResult) {
        if (billingResult.getResponseCode() != 0) {
            return;
        }
        for (ProductDetails productDetails : queryProductDetailsResult.getProductDetailsList()) {
            if (PRODUCT.equals(productDetails.getProductId())) {
                this.details = productDetails;
                ProductDetails.OneTimePurchaseOfferDetails oneTimePurchaseOfferDetails = productDetails.getOneTimePurchaseOfferDetails();
                if (oneTimePurchaseOfferDetails != null) {
                    this.price = oneTimePurchaseOfferDetails.getFormattedPrice();
                }
                this.activity.runOnUiThread(this.onChange);
            }
        }
    }

    private void apply(List<Purchase> list, boolean z) {
        boolean z2 = false;
        for (Purchase purchase : list) {
            if (purchase.getProducts().contains(PRODUCT) && purchase.getPurchaseState() == 1) {
                if (!purchase.isAcknowledged()) {
                    this.client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.getPurchaseToken()).build(), new AcknowledgePurchaseResponseListener() { // from class: com.platestack.game.Shop$$ExternalSyntheticLambda1
                        @Override // com.android.billingclient.api.AcknowledgePurchaseResponseListener
                        public final void onAcknowledgePurchaseResponse(BillingResult billingResult) {
                            Shop.lambda$apply$2(billingResult);
                        }
                    });
                }
                z2 = true;
            }
        }
        if (z2 || z) {
            setOwned(z2);
        }
    }

    private void setOwned(boolean z) {
        boolean z2 = this.owned != z;
        this.owned = z;
        this.prefs.edit().putBoolean("owned", z).apply();
        if (z2) {
            this.activity.runOnUiThread(this.onChange);
        }
    }
}
