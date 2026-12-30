package com.platestack.game;

import android.app.Application;
import android.content.Context;
import com.google.android.gms.games.PlayGamesSdk;

/* loaded from: classes2.dex */
public class App extends Application {
    static boolean playGamesConfigured(Context context) {
        return context.getString(R.string.game_services_project_id).trim().matches("[1-9][0-9]{5,}");
    }

    @Override // android.app.Application
    public void onCreate() {
        super.onCreate();
        if (playGamesConfigured(this)) {
            PlayGamesSdk.initialize(this);
        }
    }
}
