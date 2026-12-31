
package com.example.amlak;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.FrameLayout;

public class WelcomeActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable openMain = () -> {
        startActivity(new Intent(
            WelcomeActivity.this,
            MainActivity.class
        ));
        finish();
        overridePendingTransition(
            android.R.anim.fade_in,
            android.R.anim.fade_out
        );
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(0xFF000000);
        getWindow().setNavigationBarColor(0xFF000000);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );

        FrameLayout layout = new FrameLayout(this);
        layout.setBackgroundColor(0xFF000000);

        ImageView splash = new ImageView(this);
        splash.setImageResource(R.drawable.ramsar_welcome);
        splash.setScaleType(ImageView.ScaleType.FIT_CENTER);
        splash.setAdjustViewBounds(true);
        splash.setContentDescription("Welcome to Ramsar City");

        int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.70f);
        int height = (int) (getResources().getDisplayMetrics().heightPixels * 0.35f);

        FrameLayout.LayoutParams params =
            new FrameLayout.LayoutParams(width, height);
        params.gravity = android.view.Gravity.CENTER;

        layout.addView(splash, params);

        setContentView(layout);

        handler.postDelayed(openMain, 2500);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(openMain);
        super.onDestroy();
    }
}
