package com.platestack.game;

import android.app.Application;
import android.content.Context;

import com.google.android.gms.games.PlayGamesSdk;

/** Starts Google Play Games Services, but only once real IDs have been filled in (res/values/games-ids.xml). */
public class App extends Application {

    static boolean playGamesConfigured(Context c) {
        return c.getString(R.string.game_services_project_id).trim().matches("[1-9][0-9]{5,}");
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (playGamesConfigured(this)) {
            PlayGamesSdk.initialize(this);
        }
    }
}
