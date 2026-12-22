package com.zstv.app;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    // Public read endpoint for the Realtime Database previously supplied for this project.
    // Update this constant if you use a different Firebase database.
    private static final String FIREBASE_BASE = "https://cfynewtv-default-rtdb.firebaseio.com/";

    private static final int BG = Color.rgb(8, 12, 20);
    private static final int PANEL = Color.rgb(17, 25, 39);
    private static final int PANEL_LIGHT = Color.rgb(23, 34, 51);
    private static final int TEXT = Color.WHITE;
    private static final int MUTED = Color.rgb(151, 166, 186);
    private static final int GREEN = Color.rgb(22, 214, 163);

    private final List<Channel> channels = new ArrayList<>();
    private final List<Match> matches = new ArrayList<>();
    private LinearLayout pageBody;
    private LinearLayout filterRow;
    private ScrollView pageScroll;
    private EditText searchInput;
    private TextView loadingLabel;
    private String searchQuery = "";
    private String selectedFilter = "الكل";
    private String currentPage = "home";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildShell();
        loadFirebaseData();
    }

    private void buildShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), dp(12), dp(18), dp(8));

        TextView logo = text("ZS", 25, GREEN, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(round(PANEL_LIGHT, 16));
        header.addView(logo, new LinearLayout.LayoutParams(dp(52), dp(48)));

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setPadding(dp(11), 0, 0, 0);
        TextView brandName = text("ZS TV", 20, TEXT, true);
        TextView brandSub = text("SPORTS • LIVE", 10, MUTED, true);
        brand.addView(brandName);
        brand.addView(brandSub);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));

        loadingLabel = text("● اتصال", 11, GREEN, true);
        header.addView(loadingLabel);
        root.addView(header);

        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextColor(TEXT);
        searchInput.setHintTextColor(MUTED);
        searchInput.setTextSize(14);
        searchInput.setHint("قلب على قناة أو مباراة...");
        searchInput.setCompoundDrawablePadding(dp(10));
        searchInput.setPadding(dp(16), 0, dp(16), 0);
        searchInput.setBackground(round(PANEL, 16));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, dp(48));
        searchParams.setMargins(dp(18), dp(5), dp(18), dp(12));
        root.addView(searchInput, searchParams);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                renderBody();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        filterRow = new LinearLayout(this);
        filterRow.setPadding(dp(18), 0, dp(18), dp(10));
        root.addView(filterRow);
        renderFilters();

        pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(true);
        pageBody = new LinearLayout(this);
        pageBody.setOrientation(LinearLayout.VERTICAL);
        pageBody.setPadding(dp(18), dp(4), dp(18), dp(20));
        pageScroll.addView(pageBody);
        root.addView(pageScroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER);
        bottom.setPadding(dp(7), dp(8), dp(7), dp(8));
        bottom.setBackgroundColor(0xFF0D1420);
        addNavItem(bottom, "⌂", "الرئيسية", "home");
        addNavItem(bottom, "▣", "المباريات", "matches");
        addNavItem(bottom, "▤", "القنوات", "channels");
        addNavItem(bottom, "☆", "المفضلة", "favorites");
        root.addView(bottom, new LinearLayout.LayoutParams(-1, dp(66)));

        setContentView(root);
        renderBody();
    }

    private void renderFilters() {
        filterRow.removeAllViews();
        String[] filters = {"الكل", "كرة القدم", "الكريكيت", "رياضات أخرى"};
        for (String filter : filters) {
            TextView chip = text(filter, 12, filter.equals(selectedFilter) ? BG : MUTED, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(15), dp(9), dp(15), dp(9));
            chip.setBackground(round(filter.equals(selectedFilter) ? GREEN : PANEL, 22));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(36));
            lp.setMargins(0, 0, dp(8), 0);
            filterRow.addView(chip, lp);
            chip.setOnClickListener(v -> {
                selectedFilter = filter;
                currentPage = "home";
                renderFilters();
                renderBody();
            });
        }
    }

    private void renderBody() {
        if (pageBody == null) return;
        pageBody.removeAllViews();

        if (!"matches".equals(currentPage) && !"favorites".equals(currentPage)) {
            addHeroCard();
        }

        if ("home".equals(currentPage) || "channels".equals(currentPage)) {
            addSectionTitle("القنوات المباشرة", "LIVE CHANNELS");
            List<Channel> visibleChannels = filteredChannels();
            if (visibleChannels.isEmpty()) {
                addEmptyState("ما كايناش قنوات مضافة حالياً",
                        "زيد القنوات اللي عندك الحق تبثّها فـ Firebase باش تبان هنا.");
            } else {
                HorizontalScrollView horizontal = new HorizontalScrollView(this);
                horizontal.setHorizontalScrollBarEnabled(false);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                for (Channel channel : visibleChannels) row.addView(channelCard(channel));
                horizontal.addView(row);
                pageBody.addView(horizontal);
            }
        }

        if ("home".equals(currentPage) || "matches".equals(currentPage)) {
            addSectionTitle("المباريات", "MATCH CENTER");
            List<Match> visibleMatches = filteredMatches();
            if (visibleMatches.isEmpty()) {
                addEmptyState("ما كايناش مباريات مسجلة",
                        "المواعيد والنتائج كيتعرضو هنا منين تزيد البيانات فـ Firebase.");
            } else {
                for (Match match : visibleMatches) pageBody.addView(matchCard(match));
            }
        }

        if ("favorites".equals(currentPage)) {
            addSectionTitle("المفضلة", "YOUR LIST");
            addEmptyState("المفضلة ديالك غادي تبان هنا",
                    "اختار القنوات المفضلة من بعد ما نفعّلو نظام الحسابات أو التخزين المحلي.");
        }

        if (!"home".equals(currentPage) && !"channels".equals(currentPage) && !"matches".equals(currentPage)
                && !"favorites".equals(currentPage)) {
            currentPage = "home";
        }
    }

    private void addHeroCard() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18), dp(17), dp(18), dp(18));
        hero.setBackground(gradient(new int[]{0xFF123B3A, 0xFF17243A}, 22));

        TextView live = text("●  تجربة مشاهدة رياضية", 11, GREEN, true);
        hero.addView(live);
        TextView headline = text("الماتش ديالك\\nقريب ليك", 25, TEXT, true);
        LinearLayout.LayoutParams headlineLp = new LinearLayout.LayoutParams(-1, -2);
        headlineLp.setMargins(0, dp(11), 0, dp(5));
        hero.addView(headline, headlineLp);
        TextView desc = text("قنوات ومواعيد ونتائج فواجهة وحدة.", 13, 0xFFD3DFEA, false);
        hero.addView(desc);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(3), 0, dp(18));
        pageBody.addView(hero, lp);
    }

    private void addSectionTitle(String title, String eyebrow) {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, dp(10), 0, dp(10));
        TextView left = text(title, 18, TEXT, true);
        line.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        line.addView(text(eyebrow, 9, MUTED, true));
        pageBody.addView(line);
    }

    private View channelCard(Channel channel) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(round(PANEL, 18));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(dp(154), dp(155));
        cardLp.setMargins(0, 0, dp(10), dp(4));

        LinearLayout tile = new LinearLayout(this);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(gradient(new int[]{0xFF1D4E55, 0xFF18253B}, 14));
        TextView play = text("▶", 25, GREEN, true);
        tile.addView(play);
        card.addView(tile, new LinearLayout.LayoutParams(-1, dp(82)));

        TextView name = text(channel.name, 14, TEXT, true);
        name.setMaxLines(1);
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(-1, -2);
        nameLp.setMargins(0, dp(9), 0, dp(3));
        card.addView(name, nameLp);

        TextView sub = text(channel.category + (channel.live ? "  •  LIVE" : ""), 10,
                channel.live ? GREEN : MUTED, true);
        sub.setMaxLines(1);
        card.addView(sub);
        card.setOnClickListener(v -> {
            if (channel.url == null || channel.url.trim().isEmpty()) {
                Toast.makeText(this, "رابط البث مازال ما تزادش لهاد القناة", Toast.LENGTH_SHORT).show();
            } else {
                Intent intent = new Intent(this, StreamPlayerActivity.class);
                intent.putExtra("stream_url", channel.url);
                intent.putExtra("stream_title", channel.name);
                startActivity(intent);
            }
        });
        return card;
    }

    private View matchCard(Match match) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(13), dp(15), dp(13));
        card.setBackground(round(PANEL, 17));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(10));

        LinearLayout info = new LinearLayout(this);
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.addView(text(match.league, 11, MUTED, true), new LinearLayout.LayoutParams(0, -2, 1));
        info.addView(text(match.status, 10, GREEN, true));
        card.addView(info);

        LinearLayout teams = new LinearLayout(this);
        teams.setGravity(Gravity.CENTER_VERTICAL);
        teams.setPadding(0, dp(13), 0, dp(8));
        TextView home = text(match.home, 15, TEXT, true);
        home.setGravity(Gravity.CENTER);
        TextView vs = text("VS", 11, GREEN, true);
        vs.setGravity(Gravity.CENTER);
        TextView away = text(match.away, 15, TEXT, true);
        away.setGravity(Gravity.CENTER);
        teams.addView(home, new LinearLayout.LayoutParams(0, -2, 1));
        teams.addView(vs, new LinearLayout.LayoutParams(dp(42), -2));
        teams.addView(away, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(teams);
        card.addView(text(match.time, 11, MUTED, false));
        return card;
    }

    private void addEmptyState(String title, String detail) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(18), dp(23), dp(18), dp(23));
        box.setBackground(round(PANEL, 17));
        TextView icon = text("◌", 27, GREEN, true);
        box.addView(icon);
        TextView heading = text(title, 14, TEXT, true);
        heading.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams h = new LinearLayout.LayoutParams(-1, -2);
        h.setMargins(0, dp(7), 0, dp(5));
        box.addView(heading, h);
        TextView caption = text(detail, 11, MUTED, false);
        caption.setGravity(Gravity.CENTER);
        box.addView(caption);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(13));
        pageBody.addView(box, lp);
    }

    private void addNavItem(LinearLayout parent, String icon, String label, String page) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        TextView iconView = text(icon, 18, "home".equals(page) ? GREEN : MUTED, true);
        TextView labelView = text(label, 10, "home".equals(page) ? GREEN : MUTED, true);
        item.addView(iconView);
        item.addView(labelView);
        item.setOnClickListener(v -> {
            currentPage = page;
            renderBody();
            if (pageScroll != null) pageScroll.smoothScrollTo(0, 0);
        });
        parent.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private List<Channel> filteredChannels() {
        List<Channel> result = new ArrayList<>();
        for (Channel c : channels) {
            boolean filterOk = "الكل".equals(selectedFilter)
                    || ("كرة القدم".equals(selectedFilter) && (c.category.toLowerCase(Locale.ROOT).contains("football")
                    || c.category.contains("كرة القدم")))
                    || ("الكريكيت".equals(selectedFilter) && (c.category.toLowerCase(Locale.ROOT).contains("cricket")
                    || c.category.contains("كريكيت") || c.category.contains("الكريكيت")))
                    || ("رياضات أخرى".equals(selectedFilter) && !c.category.toLowerCase(Locale.ROOT).contains("football")
                    && !c.category.toLowerCase(Locale.ROOT).contains("cricket")
                    && !c.category.contains("كرة القدم") && !c.category.contains("كريكيت")
                    && !c.category.contains("الكريكيت"));
            boolean queryOk = searchQuery.isEmpty() || (c.name + " " + c.category).toLowerCase(Locale.ROOT).contains(searchQuery);
            if (filterOk && queryOk) result.add(c);
        }
        return result;
    }

    private List<Match> filteredMatches() {
        List<Match> result = new ArrayList<>();
        for (Match m : matches) {
            boolean queryOk = searchQuery.isEmpty()
                    || (m.home + " " + m.away + " " + m.league).toLowerCase(Locale.ROOT).contains(searchQuery);
            if (queryOk) result.add(m);
        }
        return result;
    }

    private void loadFirebaseData() {
        if (loadingLabel != null) loadingLabel.setText("● كيتصل...");
        new Thread(() -> {
            List<Channel> loadedChannels = new ArrayList<>();
            List<Match> loadedMatches = new ArrayList<>();
            boolean ok = false;
            try {
                JSONObject channelJson = getFirebaseObject("channels");
                JSONObject matchJson = getFirebaseObject("matches");
                loadedChannels.addAll(parseChannels(channelJson));
                loadedMatches.addAll(parseMatches(matchJson));
                ok = true;
            } catch (Exception ignored) {
                // An empty state is shown when Firebase is unreachable or the paths are not configured.
            }
            final boolean connected = ok;
            runOnUiThread(() -> {
                channels.clear();
                channels.addAll(loadedChannels);
                matches.clear();
                matches.addAll(loadedMatches);
                if (loadingLabel != null) loadingLabel.setText(connected ? "● متصل" : "● بدون بيانات");
                renderBody();
            });
        }).start();
    }

    private JSONObject getFirebaseObject(String path) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(FIREBASE_BASE + path + ".json").openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(7000);
        connection.setReadTimeout(7000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
            if (status < 200 || status >= 300 || stream == null) throw new Exception("Firebase HTTP " + status);
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            String raw = body.toString();
            if ("null".equals(raw.trim()) || raw.trim().isEmpty()) return new JSONObject();
            if (raw.trim().startsWith("[")) {
                JSONObject wrapper = new JSONObject();
                wrapper.put("items", new JSONArray(raw));
                return wrapper;
            }
            return new JSONObject(raw);
        } finally {
            connection.disconnect();
        }
    }

    private List<Channel> parseChannels(JSONObject root) throws JSONException {
        List<Channel> result = new ArrayList<>();
        JSONObject source = root.has("items") ? new JSONObject() : root;
        if (root.has("items")) {
            JSONArray arr = root.getJSONArray("items");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) result.add(channelFrom(o));
            }
        } else {
            Iterator<String> keys = source.keys();
            while (keys.hasNext()) {
                JSONObject o = source.optJSONObject(keys.next());
                if (o != null) result.add(channelFrom(o));
            }
        }
        return result;
    }

    private Channel channelFrom(JSONObject o) {
        String name = first(o, "name", "title", "channelName");
        String category = first(o, "category", "sport", "type");
        String url = first(o, "streamUrl", "url", "playUrl");
        boolean live = o.optBoolean("isLive", true);
        return new Channel(name.isEmpty() ? "قناة بدون اسم" : name,
                category.isEmpty() ? "رياضة" : category, url, live);
    }

    private List<Match> parseMatches(JSONObject root) {
        List<Match> result = new ArrayList<>();
        if (root.has("items")) {
            JSONArray arr = root.optJSONArray("items");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) result.add(matchFrom(o));
                }
            }
        } else {
            Iterator<String> keys = root.keys();
            while (keys.hasNext()) {
                JSONObject o = root.optJSONObject(keys.next());
                if (o != null) result.add(matchFrom(o));
            }
        }
        return result;
    }

    private Match matchFrom(JSONObject o) {
        String home = first(o, "home", "homeTeam", "team1");
        String away = first(o, "away", "awayTeam", "team2");
        String league = first(o, "league", "competition", "tournament");
        String time = first(o, "time", "startTime", "date");
        String status = first(o, "status", "state");
        return new Match(
                home.isEmpty() ? "الفريق الأول" : home,
                away.isEmpty() ? "الفريق الثاني" : away,
                league.isEmpty() ? "مباراة" : league,
                time.isEmpty() ? "الموعد غير محدد" : time,
                status.isEmpty() ? "قريباً" : status
        );
    }

    private String first(JSONObject o, String... keys) {
        for (String key : keys) {
            Object value = o.opt(key);
            if (value != null && value != JSONObject.NULL) {
                String text = String.valueOf(value).trim();
                if (!text.isEmpty() && !"null".equalsIgnoreCase(text)) return text;
            }
        }
        return "";
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private GradientDrawable gradient(int[] colors, int radius) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, colors);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static class Channel {
        final String name, category, url;
        final boolean live;
        Channel(String name, String category, String url, boolean live) {
            this.name = name; this.category = category; this.url = url; this.live = live;
        }
    }

    private static class Match {
        final String home, away, league, time, status;
        Match(String home, String away, String league, String time, String status) {
            this.home = home; this.away = away; this.league = league; this.time = time; this.status = status;
        }
    }
}
