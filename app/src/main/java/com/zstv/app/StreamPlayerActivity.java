package com.zstv.app;

import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.PlayerView;

public class StreamPlayerActivity extends AppCompatActivity {
    private ExoPlayer player;
    private PlayerView playerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF080C14);
        getWindow().setNavigationBarColor(0xFF080C14);

        String streamUrl = getIntent().getStringExtra("stream_url");
        String title = getIntent().getStringExtra("stream_title");
        if (streamUrl == null || !(streamUrl.startsWith("https://") || streamUrl.startsWith("http://"))) {
            Toast.makeText(this, "رابط البث غير صالح", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF080C14);

        TextView heading = new TextView(this);
        heading.setText("‹     " + (title == null ? "ZS TV Player" : title));
        heading.setTextColor(0xFFFFFFFF);
        heading.setTextSize(18);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(dp(18), 0, dp(18), 0);
        heading.setBackgroundColor(0xFF101827);
        heading.setOnClickListener(v -> finish());
        root.addView(heading, new LinearLayout.LayoutParams(-1, dp(58)));

        FrameLayout playerFrame = new FrameLayout(this);
        playerFrame.setBackgroundColor(0xFF000000);
        root.addView(playerFrame, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView note = new TextView(this);
        note.setText("يتم تشغيل المصادر المصرّح باستعمالها فقط. جودة البث كتختلف حسب المصدر والإنترنت.");
        note.setTextColor(0xFF9AA8BA);
        note.setTextSize(12);
        note.setGravity(Gravity.CENTER);
        note.setPadding(dp(16), dp(12), dp(16), dp(16));
        root.addView(note, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);

        playerView = new PlayerView(this);
        playerView.setUseController(true);
        playerView.setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FIT);
        playerFrame.addView(playerView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override public void onPlayerError(PlaybackException error) {
                Toast.makeText(StreamPlayerActivity.this,
                        "تعذر تشغيل البث. تحقق من الرابط أو جرّب مصدراً آخر.",
                        Toast.LENGTH_LONG).show();
            }
        });
        player.setMediaItem(MediaItem.fromUri(streamUrl));
        player.prepare();
        player.play();
    }

    @Override
    protected void onStop() {
        super.onStop();
        releasePlayer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releasePlayer();
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
