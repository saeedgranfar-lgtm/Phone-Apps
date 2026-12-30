package com.platestack.game;

import android.app.Activity;
import android.content.SharedPreferences;
import android.widget.Toast;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import java.util.Collections;
import java.util.List;

/**
 * The one thing for sale: "unlock_waiters", a one-time purchase that opens every waiter beyond the first.
 * Google Play is the source of truth; the last known answer is cached so the unlock also works offline.
 * In a test build (BuildConfig.SIM_SHOP) no money moves: tapping Unlock simply unlocks on this phone.
 */
final class Shop implements PurchasesUpdatedListener {

    static final String PRODUCT = "unlock_waiters";

    private final Activity activity;
    private final Runnable onChange;
    private final SharedPreferences prefs;
    private BillingClient client;
    private ProductDetails details;
    private volatile boolean owned;
    private volatile String price = "";

    Shop(Activity activity, Runnable onChange) {
        this.activity = activity;
        this.onChange = onChange;
        prefs = activity.getSharedPreferences("shop", Activity.MODE_PRIVATE);
        owned = prefs.getBoolean(BuildConfig.SIM_SHOP ? "sim_owned" : "owned", false);
        if (BuildConfig.SIM_SHOP) {
            price = "test build";
            return;
        }
        client = BillingClient.newBuilder(activity)
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build();
        client.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult r) {
                if (r.getResponseCode() != BillingClient.BillingResponseCode.OK) return;
                loadProduct();
                refresh();
            }

            @Override
            public void onBillingServiceDisconnected() {
            }
        });
    }

    /** "1|$2.99" or "0|" : owned flag, then the price Google shows this player (empty until known). */
    String state() {
        return (owned ? "1" : "0") + "|" + price;
    }

    /** Ask Google again what this account owns, for example when the app returns to the foreground. */
    void refresh() {
        if (client == null || !client.isReady()) return;
        client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
                (r, purchases) -> {
                    if (r.getResponseCode() == BillingClient.BillingResponseCode.OK) apply(purchases, true);
                });
    }

    void buy() {
        if (BuildConfig.SIM_SHOP) {
            setOwned(true);
            return;
        }
        if (client == null || !client.isReady() || details == null) {
            Toast.makeText(activity, "The store is not available right now. Check your connection and try again.", Toast.LENGTH_LONG).show();
            if (client != null && client.isReady()) loadProduct();
            return;
        }
        BillingFlowParams.ProductDetailsParams.Builder p = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details);
        ProductDetails.OneTimePurchaseOfferDetails offer = details.getOneTimePurchaseOfferDetails();
        if (offer != null && offer.getOfferToken() != null && !offer.getOfferToken().isEmpty()) p.setOfferToken(offer.getOfferToken());
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(p.build())).build());
    }

    @Override
    public void onPurchasesUpdated(BillingResult r, List<Purchase> purchases) {
        if (r.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
            apply(purchases, false);
        } else if (r.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            refresh();
        }
    }

    private void loadProduct() {
        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(Collections.singletonList(QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT).setProductType(BillingClient.ProductType.INAPP).build()))
                .build();
        client.queryProductDetailsAsync(params, (r, result) -> {
            if (r.getResponseCode() != BillingClient.BillingResponseCode.OK) return;
            for (ProductDetails d : result.getProductDetailsList()) {
                if (!PRODUCT.equals(d.getProductId())) continue;
                details = d;
                ProductDetails.OneTimePurchaseOfferDetails offer = d.getOneTimePurchaseOfferDetails();
                if (offer != null) price = offer.getFormattedPrice();
                activity.runOnUiThread(onChange);
            }
        });
    }

    /** complete = this is Google's full list, so not finding the product means it is not (or no longer) owned. */
    private void apply(List<Purchase> purchases, boolean complete) {
        boolean has = false;
        for (Purchase p : purchases) {
            if (!p.getProducts().contains(PRODUCT) || p.getPurchaseState() != Purchase.PurchaseState.PURCHASED) continue;
            has = true;
            if (!p.isAcknowledged()) {            // unacknowledged purchases are refunded by Google after three days
                client.acknowledgePurchase(
                        AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build(), ar -> {
                        });
            }
        }
        if (has || complete) setOwned(has);
    }

    private void setOwned(boolean value) {
        boolean changed = owned != value;
        owned = value;
        prefs.edit().putBoolean(BuildConfig.SIM_SHOP ? "sim_owned" : "owned", value).apply();
        if (changed) activity.runOnUiThread(onChange);
    }
}
