package com.wesbos.homehq;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.VideoView;
import java.io.File;

/**
 * Plays one gallery video full screen with the hardware decoder. Tap to show Close and volume
 * controls; they hide after a few seconds. Returns to the dashboard when the video ends.
 */
public class VideoActivity extends Activity {
  static final String EXTRA_FILE = "file";
  static final long CONTROLS_MS = 5000;

  private final Handler handler = new Handler(Looper.getMainLooper());
  private final Runnable hide = () -> this.controls.setVisibility(View.GONE);
  private AudioManager audio;
  private VideoView video;
  private LinearLayout controls;
  private ProgressBar level;

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    File f = new File(MainActivity.galleryDir(), getIntent().getStringExtra(EXTRA_FILE));
    if (!f.isFile()) {
      finish();
      return;
    }
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        | WindowManager.LayoutParams.FLAG_FULLSCREEN);
    setVolumeControlStream(AudioManager.STREAM_MUSIC);
    audio = (AudioManager) getSystemService(AUDIO_SERVICE);

    FrameLayout root = new FrameLayout(this);
    root.setBackgroundColor(Color.BLACK);
    video = new VideoView(this);
    root.addView(video, new FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER));

    controls = new LinearLayout(this);
    controls.setGravity(Gravity.CENTER_VERTICAL);
    controls.setPadding(dp(16), dp(16), dp(16), dp(16));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Color.argb(200, 20, 20, 20));
    bg.setCornerRadius(dp(16));
    controls.setBackground(bg);
    controls.addView(button("−", v -> volume(AudioManager.ADJUST_LOWER)));
    level = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    level.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(240), dp(24));
    lp.setMargins(dp(16), 0, dp(16), 0);
    controls.addView(level, lp);
    controls.addView(button("+", v -> volume(AudioManager.ADJUST_RAISE)));
    View gap = new View(this);
    controls.addView(gap, new LinearLayout.LayoutParams(dp(48), 1));
    controls.addView(button("✕", v -> finish()));
    FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
        Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    cp.bottomMargin = dp(24);
    root.addView(controls, cp);
    setContentView(root);

    video.setOnTouchListener((v, e) -> {
      if (e.getAction() == MotionEvent.ACTION_DOWN) showControls();
      return true;
    });
    video.setOnCompletionListener(mp -> finish());
    video.setOnErrorListener((mp, what, extra) -> {
      finish();
      return true;
    });
    video.setVideoURI(Uri.fromFile(f));
    video.start();
    showControls();
  }

  @Override
  protected void onResume() {
    super.onResume();
    NavigationService.setDashboardVisible(true); // no floating Back/Dashboard over the video
  }

  @Override
  protected void onPause() {
    NavigationService.setDashboardVisible(false);
    super.onPause();
  }

  @Override
  protected void onStop() {
    super.onStop();
    finish(); // screen off or left the app: stop, and come back to the clock
  }

  @Override
  protected void onDestroy() {
    handler.removeCallbacks(hide);
    super.onDestroy();
  }

  private void volume(int direction) {
    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0);
    showControls();
  }

  private void showControls() {
    level.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
    controls.setVisibility(View.VISIBLE);
    handler.removeCallbacks(hide);
    handler.postDelayed(hide, CONTROLS_MS);
  }

  private Button button(String label, View.OnClickListener click) {
    Button b = new Button(this);
    b.setText(label);
    b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
    b.setTextColor(Color.WHITE);
    b.setPadding(0, 0, 0, 0);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Color.rgb(60, 60, 60));
    bg.setCornerRadius(dp(12));
    b.setBackground(bg);
    b.setOnClickListener(click);
    b.setLayoutParams(new LinearLayout.LayoutParams(dp(96), dp(96)));
    return b;
  }

  private int dp(float v) {
    return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
  }
}
