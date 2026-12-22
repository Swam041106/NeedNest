package com.example.neednest;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Runnable nextScreen = () -> {

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {

            SessionNavigator.openDashboard(this);

        } else {

            SessionNavigator.openLogin(this);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        handler.postDelayed(nextScreen, 1500);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(nextScreen);
        super.onDestroy();
    }
}