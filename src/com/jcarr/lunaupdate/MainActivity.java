package com.jcarr.lunaupdate;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Base64;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Finds the newest Amazon Luna Fire TV build on APKMirror, shows its version
 * and date, then downloads it and asks Android to install it.
 * Pages are read through a browser view so APKMirror accepts the request.
 */
public class MainActivity extends Activity {

    static final String LUNA = "com.amazon.spiderpork";
    static final String HOME = "https://www.apkmirror.com/apk/amazon-mobile-llc/amazon-luna-android-tv/";
    static final String FEED = "https://www.apkmirror.com/apk/amazon-mobile-llc/amazon-luna-android-tv/feed/";
    static final String TABLET_FEED = "https://www.apkmirror.com/apk/amazon-mobile-llc/amazon-luna-fire-tablet/feed/";

    static MainActivity live;
    static String pendingStatus;

    final Handler ui = new Handler(Looper.getMainLooper());
    TextView installedView;
    TextView latestView;
    TextView statusView;
    Button updateBtn;
    Button tvBtn;
    Button tabletBtn;
    TextView edition;
    Button againBtn;
    Button doneBtn;
    Button exitBtn;
    TextView hint;
    boolean installComplete;
    boolean tabletEdition;
    boolean editionChosen;
    int highlight;
    WebView web;
    boolean busy;
    boolean siteReady;
    boolean lookupDone;

    String latestUrl;
    String latestVersion;
    String latestDateText;

    String releaseUrl;
    String variantUrl;
    String downloadPageUrl;
    String fileUrl;
    boolean updating;
    boolean autoUpdate;
    boolean readingPage;

    FileOutputStream fileOut;
    File downloadTarget;
    int fileExpected;
    int fileWritten;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        live = this;
        if (takeStoreLink(getIntent())) return;

        float d = getResources().getDisplayMetrics().density;
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.rgb(12, 16, 28));

        web = new WebView(this);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUserAgentString(settings.getUserAgentString());
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Bridge(this), "AndroidBridge");
        web.setWebViewClient(new SiteClient(this));
        web.setFocusable(false);
        web.setFocusableInTouchMode(false);
        frame.addView(web, new FrameLayout.LayoutParams(1, 1));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.rgb(12, 16, 28));
        int pad = (int) (28 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Luna Update");
        edition = new TextView(this);
        edition.setText("Choose a version");
        edition.setTextColor(Color.rgb(255, 196, 0));
        edition.setTextSize(22);
        edition.setGravity(Gravity.CENTER);
        title.setTextColor(Color.WHITE);
        title.setTextSize(36);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        root.addView(edition);

        installedView = new TextView(this);
        installedView.setTextColor(Color.rgb(190, 200, 220));
        installedView.setTextSize(20);
        installedView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams installedLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        installedLp.topMargin = (int) (10 * d);
        installedView.setLayoutParams(installedLp);
        root.addView(installedView);

        latestView = new TextView(this);
        latestView.setText("");
        latestView.setTextColor(Color.WHITE);
        latestView.setTextSize(20);
        latestView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams latestLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        latestLp.topMargin = (int) (10 * d);
        latestView.setLayoutParams(latestLp);
        root.addView(latestView);

        statusView = new TextView(this);
        statusView.setText("");
        statusView.setTextColor(Color.rgb(255, 196, 0));
        statusView.setTextSize(18);
        statusView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = (int) (12 * d);
        statusView.setLayoutParams(statusLp);
        root.addView(statusView);

        tvBtn = makeButton("Fire TV version", 22, d);
        tabletBtn = makeButton("Fire Tablet version", 22, d);
        LinearLayout.LayoutParams choiceLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        choiceLp.topMargin = (int) (14 * d);
        tvBtn.setLayoutParams(choiceLp);
        tabletBtn.setLayoutParams(choiceLp);
        tvBtn.setId(View.generateViewId());
        tabletBtn.setId(View.generateViewId());
        tvBtn.setNextFocusDownId(tabletBtn.getId());
        tabletBtn.setNextFocusUpId(tvBtn.getId());
        tvBtn.setOnClickListener(v -> selectEdition(false));
        tabletBtn.setOnClickListener(v -> selectEdition(true));
        root.addView(tvBtn);
        root.addView(tabletBtn);

        updateBtn = makeButton("Update Luna", 24, d);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = (int) (16 * d);
        updateBtn.setLayoutParams(btnLp);
        updateBtn.setEnabled(false);
        updateBtn.setId(View.generateViewId());
        updateBtn.setOnClickListener(v -> startUpdate());
        root.addView(updateBtn);

        againBtn = makeButton("Choose a different version", 18, d);
        LinearLayout.LayoutParams againLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        againLp.topMargin = (int) (12 * d);
        againBtn.setLayoutParams(againLp);
        againBtn.setId(View.generateViewId());
        updateBtn.setNextFocusDownId(againBtn.getId());
        againBtn.setNextFocusUpId(updateBtn.getId());
        againBtn.setOnClickListener(v -> showChooser());
        root.addView(againBtn);

        doneBtn = makeButton("Launch Luna", 24, d);
        LinearLayout.LayoutParams doneLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        doneLp.topMargin = (int) (22 * d);
        doneBtn.setLayoutParams(doneLp);
        doneBtn.setVisibility(View.GONE);
        doneBtn.setOnClickListener(v -> launchLuna());
        root.addView(doneBtn);

        exitBtn = makeButton("Exit", 22, d);
        LinearLayout.LayoutParams exitLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        exitLp.topMargin = (int) (12 * d);
        exitBtn.setLayoutParams(exitLp);
        exitBtn.setVisibility(View.GONE);
        exitBtn.setOnClickListener(v -> exitUpdater());
        root.addView(exitBtn);

        hint = new TextView(this);
        hint.setText("");
        hint.setVisibility(View.GONE);
        hint.setTextColor(Color.rgb(150, 160, 180));
        hint.setTextSize(16);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = (int) (14 * d);
        hint.setLayoutParams(hintLp);
        root.addView(hint);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setFocusable(false);
        scroll.setFocusableInTouchMode(false);
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        frame.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        autoUpdate = false;
        showChooser();
        showInstalled();
        if (pendingStatus != null) {
            statusView.setText(pendingStatus);
            pendingStatus = null;
        }

        web.loadUrl(HOME);
        ui.postDelayed(() -> {
            if (editionChosen && !lookupDone) {
                statusView.setText("APKMirror is taking too long to answer.");
                updateBtn.setEnabled(true);
            }
        }, 25000);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (takeStoreLink(intent)) return;
        autoUpdate = false;
        if (!busy) showChooser();
    }

    boolean takeStoreLink(Intent intent) {
        if (intent == null || intent.getData() == null) return false;
        Uri data = intent.getData();
        String id = data.getQueryParameter("id");
        if (LUNA.equals(id)) {
            autoUpdate = false;
            tabletEdition = false;
            return false;
        }
        Intent forward = new Intent(Intent.ACTION_VIEW, data);
        forward.setPackage("com.android.vending");
        forward.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(forward);
        } catch (Exception ignored) {
        }
        finish();
        return true;
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || busy) return;
        if (installComplete && doneBtn != null) {
            if (highlight == 1 && exitBtn != null) exitBtn.requestFocus();
            else doneBtn.requestFocus();
            return;
        }
        if (!editionChosen && tvBtn != null) {
            if (highlight == 1) tabletBtn.requestFocus();
            else tvBtn.requestFocus();
        } else if (editionChosen && updateBtn != null && updateBtn.getVisibility() == View.VISIBLE) {
            if (!busy && highlight == 1) againBtn.requestFocus();
            else updateBtn.requestFocus();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        live = this;
        showInstalled();
    }

    @Override
    protected void onDestroy() {
        if (live == this) live = null;
        if (web != null) web.destroy();
        super.onDestroy();
    }

    static void report(final String text) {
        final MainActivity a = live;
        if (a == null) {
            pendingStatus = text;
            return;
        }
        a.ui.post(() -> {
            a.clearDownloads();
            a.statusView.setText(text);
            a.busy = false;
            a.updating = false;
            a.updateBtn.setVisibility(View.VISIBLE);
            a.updateBtn.setEnabled(true);
            a.againBtn.setVisibility(View.VISIBLE);
            a.highlight = 0;
            a.updateBtn.requestFocus();
        });
    }

    static void markInstalling() {
        final MainActivity a = live;
        if (a == null) return;
        a.ui.post(() -> a.showInstalling());
    }

    void showInstalling() {
        busy = true;
        updating = true;
        statusView.setText("Installing Luna...");
        updateBtn.setEnabled(false);
        updateBtn.setVisibility(View.GONE);
        againBtn.setVisibility(View.GONE);
        doneBtn.setVisibility(View.GONE);
        exitBtn.setVisibility(View.GONE);
    }

    static void showInstallComplete() {
        final MainActivity a = live;
        if (a == null) return;
        a.ui.post(() -> a.showComplete());
    }

    void clearDownloads() {
        File latest = new File(getCacheDir(), "luna-latest.apk");
        File base = new File(getCacheDir(), "luna-base.apk");
        if (latest.exists()) latest.delete();
        if (base.exists()) base.delete();
        downloadTarget = null;
    }

    void showComplete() {
        clearDownloads();
        installComplete = true;
        busy = false;
        updating = false;
        String installed = installedVersionName();
        edition.setText("Install complete");
        installedView.setText(installed == null ? "Luna is installed." : "Installed now: " + installed);
        String editionName = tabletEdition ? "Fire Tablet version" : "Fire TV version";
        String date = latestDateText == null ? "date unavailable" : latestDateText;
        latestView.setVisibility(View.VISIBLE);
        latestView.setText(editionName + " from APK Mirror released " + date + ".");
        if (installed != null && latestVersion != null && !installed.contains(latestVersion)) {
            statusView.setText("The installed version does not match the download.");
        } else {
            statusView.setText("");
        }
        tvBtn.setVisibility(View.GONE);
        tabletBtn.setVisibility(View.GONE);
        updateBtn.setVisibility(View.GONE);
        againBtn.setVisibility(View.GONE);
        doneBtn.setVisibility(View.VISIBLE);
        exitBtn.setVisibility(View.VISIBLE);
        highlight = 0;
        doneBtn.requestFocus();
        doneBtn.post(() -> doneBtn.requestFocus());
    }

    void leavePlayStore() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(home);
    }

    void launchLuna() {
        leavePlayStore();
        Intent launch = getPackageManager().getLeanbackLaunchIntentForPackage(LUNA);
        if (launch == null) launch = getPackageManager().getLaunchIntentForPackage(LUNA);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(launch);
        }
        finish();
    }

    void exitUpdater() {
        leavePlayStore();
        finish();
    }

    @Override
    public void onBackPressed() {
        if (installComplete) {
            exitUpdater();
            return;
        }
        super.onBackPressed();
    }

    String installedVersionName() {
        try {
            return getPackageManager().getPackageInfo(LUNA, 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    static void refreshInstalled() {
        final MainActivity a = live;
        if (a == null) return;
        a.ui.post(() -> a.showInstalled());
    }

    void showInstalled() {
        installedView.setText(installedLabel());
    }

    String installedLabel() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(LUNA, 0);
            return "Installed now: " + info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "Luna is not installed yet.";
        }
    }

    void setStatus(final String text) {
        ui.post(() -> statusView.setText(text));
    }

    void lookupLatest() {
        updating = false;
        lookupDone = false;
        updateBtn.setEnabled(false);
        fetchText(tabletEdition ? TABLET_FEED : FEED);
    }

    void selectEdition(boolean tablet) {
        if (busy) return;
        tabletEdition = tablet;
        editionChosen = true;
        autoUpdate = false;
        latestUrl = null;
        lookupDone = false;
        showDetails();
        latestView.setText("Checking the latest version on APK Mirror...");
        statusView.setText(tablet ? "Looking up the Fire Tablet version..." : "Looking up the Fire TV version...");
        if (siteReady) lookupLatest();
    }

    void showChooser() {
        if (busy) return;
        editionChosen = false;
        latestUrl = null;
        lookupDone = false;
        highlight = 0;
        edition.setText("Choose a version");
        latestView.setText("");
        latestView.setVisibility(View.GONE);
        statusView.setText("");
        tvBtn.setVisibility(View.VISIBLE);
        tabletBtn.setVisibility(View.VISIBLE);
        updateBtn.setVisibility(View.GONE);
        againBtn.setVisibility(View.GONE);
        tvBtn.requestFocus();
        tvBtn.post(() -> tvBtn.requestFocus());
    }

    void showDetails() {
        edition.setText(tabletEdition ? "Fire Tablet version" : "Fire TV version");
        latestView.setVisibility(View.VISIBLE);
        tvBtn.setVisibility(View.GONE);
        tabletBtn.setVisibility(View.GONE);
        updateBtn.setVisibility(View.VISIBLE);
        againBtn.setVisibility(View.VISIBLE);
        highlight = 0;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        boolean move = key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN
                || key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT
                || key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER
                || key == KeyEvent.KEYCODE_NUMPAD_ENTER || key == KeyEvent.KEYCODE_BUTTON_A;
        if (!move) return super.dispatchKeyEvent(event);
        if (event.getAction() != KeyEvent.ACTION_DOWN) return true;
        if (busy) return true;
        if (installComplete) {
            if (key == KeyEvent.KEYCODE_DPAD_DOWN || key == KeyEvent.KEYCODE_DPAD_RIGHT) highlight = 1;
            else if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_LEFT) highlight = 0;
            else if (highlight == 1) {
                exitUpdater();
                return true;
            } else {
                launchLuna();
                return true;
            }
            if (highlight == 1) exitBtn.requestFocus();
            else doneBtn.requestFocus();
            return true;
        }
        if (!editionChosen) {
            if (key == KeyEvent.KEYCODE_DPAD_DOWN || key == KeyEvent.KEYCODE_DPAD_RIGHT) highlight = 1;
            else if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_LEFT) highlight = 0;
            else {
                selectEdition(highlight == 1);
                return true;
            }
            if (highlight == 1) tabletBtn.requestFocus();
            else tvBtn.requestFocus();
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_DOWN || key == KeyEvent.KEYCODE_DPAD_RIGHT) highlight = 1;
        else if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_LEFT) highlight = 0;
        else {
            if (highlight == 1) showChooser();
            else if (updateBtn.isEnabled()) startUpdate();
            return true;
        }
        if (highlight == 1) againBtn.requestFocus();
        else updateBtn.requestFocus();
        return true;
    }

    void startUpdate() {
        if (busy) return;
        if (!getPackageManager().canRequestPackageInstalls()) {
            statusView.setText("Allow this app to install updates, then press the button again.");
            Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName()));
            startActivity(settings);
            return;
        }
        if (latestUrl == null) {
            statusView.setText("Still looking up the newest version.");
            if (!siteReady) web.loadUrl(HOME);
            else lookupLatest();
            return;
        }
        busy = true;
        updateBtn.setEnabled(false);
        againBtn.setVisibility(View.GONE);
        highlight = 0;
        updateBtn.requestFocus();
        updating = true;
        variantUrl = null;
        downloadPageUrl = null;
        fileUrl = null;
        downloadTarget = null;
        statusView.setText("Getting Luna " + latestVersion + " from APK Mirror...");
        releaseUrl = latestUrl;
        openPage(releaseUrl);
        ui.postDelayed(() -> {
            if (busy && updating && fileWritten == 0 && (downloadTarget == null || downloadTarget.length() == 0)) {
                failUpdate("The download did not start. Press Update Luna to try again.");
            }
        }, 45000);
    }

    void openPage(String url) {
        readingPage = true;
        web.loadUrl(url);
    }

    boolean isReadingPage() {
        return readingPage;
    }

    void onBridgePageHtml(final String html) {
        ui.post(() -> {
            if (!readingPage) return;
            readingPage = false;
            onPageText("200", html == null ? "" : html);
        });
    }

    void fetchText(String url) {
        String js = "(function(){fetch(" + JSONObject.quote(url) + ",{credentials:'include'})"
                + ".then(function(r){return r.text().then(function(t){AndroidBridge.pageText(String(r.status), t);});})"
                + ".catch(function(e){AndroidBridge.fail(String(e));});})()";
        web.evaluateJavascript(js, null);
    }

    void fetchFile(String url) {
        downloadTarget = new File(getCacheDir(), "luna-latest.apk");
        fileWritten = 0;
        fileExpected = 0;
        setStatus("Downloading Luna " + latestVersion + "...");
        String cookies = CookieManager.getInstance().getCookie(url);
        String agent = web.getSettings().getUserAgentString();
        new Thread(new FileDownload(this, url, downloadPageUrl, agent, cookies, downloadTarget)).start();
    }

    void onNativeProgress(final int pct) {
        setStatus("Downloading Luna " + latestVersion + "... " + pct + "%");
    }

    void onNativeDownloadDone(final int written) {
        fileWritten = written;
        finishDownload();
    }

    void onNativeDownloadFail(final String message) {
        failUpdate(message);
    }

    void onPageText(String status, String body) {
        int code;
        try {
            code = Integer.parseInt(status);
        } catch (Exception e) {
            code = 0;
        }
        if (code != 200) {
            failUpdate("APKMirror did not answer (" + code + ").");
            return;
        }
        try {
            if (!updating) {
                chooseLatest(body);
                return;
            }
            if (releaseUrl != null && variantUrl == null) {
                variantUrl = tvVariantUrl(body, releaseUrl);
                setStatus(tabletEdition ? "Found the Fire Tablet version. Opening it..." : "Found the TV version. Opening it...");
                openPage(variantUrl);
                return;
            }
            if (variantUrl != null && downloadPageUrl == null) {
                String button = firstMatch(body, "class=\"[^\"]*downloadButton[^\"]*\"[^>]*href=\"([^\"]+)\"");
                if (button == null) button = firstMatch(body, "href=\"([^\"]+/download/\\?key=[^\"]+)\"");
                if (button == null) button = firstMatch(body, "href='([^']+/download/\\?key=[^']+)'");
                if (button == null) throw new Exception("The download button was not found.");
                downloadPageUrl = absolute(variantUrl, button);
                setStatus("Downloading Luna " + latestVersion + "...");
                openPage(downloadPageUrl);
                return;
            }
            if (downloadPageUrl != null && fileUrl == null) {
                String href = firstMatch(body, "id=\"download-link\"[^>]*href=\"([^\"]+)\"");
                if (href == null) href = firstMatch(body, "href=\"([^\"]*download\\.php\\?id=[^\"]+)\"");
                if (href == null) href = firstMatch(body, "href='([^']*download\\.php\\?id=[^']+)'");
                if (href == null) throw new Exception("The file link was not found.");
                fileUrl = absolute(downloadPageUrl, href);
                fetchFile(fileUrl);
            }
        } catch (Exception e) {
            failUpdate(e.getMessage() == null ? "Update failed." : e.getMessage());
        }
    }

    void chooseLatest(String feed) throws Exception {
        Matcher items = Pattern.compile("<item>(.*?)</item>", Pattern.DOTALL).matcher(feed);
        String bestUrl = null;
        String bestVersion = null;
        long bestDate = Long.MIN_VALUE;
        String bestDateRaw = null;
        while (items.find()) {
            String item = items.group(1);
            String slug = tabletEdition ? "amazon-luna-fire-tablet" : "amazon-luna-android-tv";
            String link = firstMatch(item, "<link>(https://www\\.apkmirror\\.com/apk/amazon-mobile-llc/" + slug + "/[^<]+)</link>");
            if (link == null || link.endsWith("/feed/") || !link.contains("-release")) continue;
            String title = firstMatch(item, "<title>([^<]+)</title>");
            String version = versionFrom(title != null ? title : link);
            if (version == null) continue;
            String rawDate = firstMatch(item, "<pubDate>([^<]+)</pubDate>");
            long date = parseFeedDate(rawDate);
            if (bestUrl == null
                    || compareVersions(version, bestVersion) > 0
                    || (compareVersions(version, bestVersion) == 0 && date > bestDate)) {
                bestUrl = link.endsWith("/") ? link : link + "/";
                bestVersion = version;
                bestDate = date;
                bestDateRaw = rawDate;
            }
        }
        if (bestUrl == null) throw new Exception("Could not find the newest Luna on APKMirror.");
        latestUrl = bestUrl;
        latestVersion = bestVersion;
        latestDateText = friendlyDate(bestDate, bestDateRaw);
        lookupDone = true;
        latestView.setText((tabletEdition ? "Latest Fire Tablet version on APK Mirror: " : "Latest Fire TV version on APK Mirror: ") + latestVersion + "\nReleased: " + latestDateText);
        statusView.setText("Press Update Luna to download this version.");
        updateBtn.setEnabled(true);
        updateBtn.requestFocus();
        updateBtn.post(() -> updateBtn.requestFocus());
        if (autoUpdate) {
            autoUpdate = false;
            tabletEdition = false;
            showDetails();
            statusView.setText("Luna asked to update. Getting " + latestVersion + "...");
            startUpdate();
        }
    }

    void finishDownload() {
        try {
            if (fileOut != null) {
                fileOut.close();
                fileOut = null;
            }
            if (downloadTarget == null || downloadTarget.length() < 100000) {
                throw new Exception("The download was too small to be Luna.");
            }
            setStatus("Checking the download...");
            File installFile = downloadTarget;
            if (!isApk(downloadTarget)) installFile = extractBaseApk(downloadTarget);
            checkLuna(installFile);
            final File ready = installFile;
            ui.post(() -> {
                showInstalling();
                try {
                    install(ready);
                } catch (Exception e) {
                    busy = false;
                    updating = false;
                    updateBtn.setVisibility(View.VISIBLE);
                    updateBtn.setEnabled(true);
                    againBtn.setVisibility(View.VISIBLE);
                    statusView.setText("Could not start the install.");
                }
            });
        } catch (Exception e) {
            failUpdate(e.getMessage() == null ? "The download could not be checked." : e.getMessage());
        }
    }

    void failUpdate(final String message) {
        ui.post(() -> {
            busy = false;
            updating = false;
            variantUrl = null;
            downloadPageUrl = null;
            fileUrl = null;
            updateBtn.setVisibility(View.VISIBLE);
            updateBtn.setEnabled(true);
            againBtn.setVisibility(View.VISIBLE);
            highlight = 0;
            updateBtn.requestFocus();
            statusView.setText(message);
            if (!lookupDone) latestView.setText("Latest version on APK Mirror could not be read.");
        });
    }

    void onBridgeTitle(final String title) {
        ui.post(() -> onSiteTitle(title));
    }

    void onSiteTitle(String title) {
        if (siteReady) return;
        if (title != null && title.contains("Just a moment")) {
            statusView.setText("Waiting for APKMirror...");
            return;
        }
        siteReady = true;
        if (editionChosen || autoUpdate) lookupLatest();
    }

    void onBridgePage(final String status, final String body) {
        ui.post(() -> onPageText(status, body == null ? "" : body));
    }

    void onBridgeFail(final String message) {
        ui.post(() -> failUpdate(message == null ? "APKMirror could not be reached." : message));
    }

    void onBridgeFileStart(int length) {
        fileExpected = length;
        setStatus("Downloading Luna " + latestVersion + "...");
    }

    void onBridgeFileChunk(String b64) {
        try {
            byte[] data = Bridge.decode(b64);
            fileOut.write(data);
            fileWritten += data.length;
            if (fileExpected > 0) {
                int pct = (int) (fileWritten * 100L / fileExpected);
                if (pct % 10 == 0) setStatus("Downloading Luna " + latestVersion + "... " + pct + "%");
            }
        } catch (Exception e) {
            failUpdate("The download stopped early.");
        }
    }

    void onBridgeFileDone() {
        finishDownload();
    }

    String tvVariantUrl(String html, String releaseUrl) throws Exception {
        if (tabletEdition) {
            Matcher tablet = Pattern.compile("href=\"(/apk/amazon-mobile-llc/amazon-luna-fire-tablet/[^\"]+android-apk-download/?)\"").matcher(html);
            if (!tablet.find()) throw new Exception("The Fire Tablet version of that release was not found.");
            return absolute(releaseUrl, tablet.group(1));
        }
        int tv = html.indexOf("Requires Android TV");
        String region = tv >= 0 ? html.substring(tv) : html;
        Matcher m = Pattern.compile("href=\"(/apk/amazon-mobile-llc/amazon-luna-android-tv/[^\"]+android-apk-download/?)\"").matcher(region);
        if (!m.find()) throw new Exception("The TV version of that release was not found.");
        return absolute(releaseUrl, m.group(1));
    }

    void checkLuna(File apk) throws Exception {
        PackageInfo archive = getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
        if (archive == null || !LUNA.equals(archive.packageName)) {
            throw new Exception("The download was not Amazon Luna.");
        }
        try {
            PackageInfo installed = getPackageManager().getPackageInfo(LUNA, PackageManager.GET_SIGNING_CERTIFICATES);
            String a = certHash(installed);
            String b = certHash(archive);
            if (a != null && b != null && !a.equals(b)) {
                throw new Exception("This download is not signed by Amazon, so it was not installed.");
            }
        } catch (PackageManager.NameNotFoundException ignored) {
        }
    }

    String certHash(PackageInfo info) {
        try {
            Signature[] sigs = null;
            SigningInfo signing = info.signingInfo;
            if (signing != null) sigs = signing.getApkContentsSigners();
            if (sigs == null || sigs.length == 0) return null;
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(sigs[0].toByteArray());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    boolean isApk(File file) throws Exception {
        ZipFile zip = new ZipFile(file);
        try {
            return zip.getEntry("AndroidManifest.xml") != null;
        } finally {
            zip.close();
        }
    }

    File extractBaseApk(File bundle) throws Exception {
        ZipFile zip = new ZipFile(bundle);
        try {
            ZipEntry chosen = zip.getEntry("base.apk");
            if (chosen == null) {
                java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry e = entries.nextElement();
                    if (e.getName().endsWith(".apk") && !e.getName().contains("/")) {
                        chosen = e;
                        break;
                    }
                }
            }
            if (chosen == null) throw new Exception("The download was not a Luna app file.");
            File out = new File(getCacheDir(), "luna-base.apk");
            FileOutputStream fos = new FileOutputStream(out);
            java.io.InputStream in = zip.getInputStream(chosen);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            fos.close();
            in.close();
            return out;
        } finally {
            zip.close();
        }
    }

    void install(File apk) throws Exception {
        PackageInstaller installer = getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(LUNA);
        int sessionId = installer.createSession(params);
        PackageInstaller.Session session = installer.openSession(sessionId);
        try {
            OutputStream out = session.openWrite("luna", 0, apk.length());
            FileInputStream in = new FileInputStream(apk);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            session.fsync(out);
            out.close();
            in.close();
            Intent done = new Intent(this, InstallReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(this, sessionId, done, PendingIntent.FLAG_UPDATE_CURRENT);
            session.commit(pi.getIntentSender());
        } finally {
            session.close();
        }
    }

    static String absolute(String base, String href) throws Exception {
        href = href.replace("&amp;", "&");
        return new java.net.URL(new java.net.URL(base), href).toString();
    }

    static String firstMatch(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1) : null;
    }

    static String versionFrom(String text) {
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)+)").matcher(text);
        return m.find() ? m.group(1) : null;
    }

    static int compareVersions(String left, String right) {
        String[] a = left.split("\\.");
        String[] b = right.split("\\.");
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            long av = i < a.length ? parsePart(a[i]) : 0;
            long bv = i < b.length ? parsePart(b[i]) : 0;
            if (av != bv) return av > bv ? 1 : -1;
        }
        return 0;
    }

    static long parsePart(String part) {
        Matcher m = Pattern.compile("(\\d+)").matcher(part);
        if (!m.find()) return 0;
        try {
            return Long.parseLong(m.group(1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static long parseFeedDate(String text) {
        if (text == null) return Long.MIN_VALUE;
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US);
            Date parsed = fmt.parse(text.trim());
            return parsed == null ? Long.MIN_VALUE : parsed.getTime();
        } catch (Exception e) {
            return Long.MIN_VALUE;
        }
    }

    static String friendlyDate(long millis, String raw) {
        if (millis == Long.MIN_VALUE) return raw == null ? "date unavailable" : raw;
        return new SimpleDateFormat("MMMM d, yyyy", Locale.US).format(new Date(millis));
    }

    Button makeButton(String label, int textSize, float d) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(textSize);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setFocusable(true);
        b.setFocusableInTouchMode(true);
        b.setClickable(true);
        b.setPadding((int) (36 * d), (int) (14 * d), (int) (36 * d), (int) (14 * d));
        b.setBackground(buttonBackground(d));
        return b;
    }

    StateListDrawable buttonBackground(float d) {
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.rgb(34, 40, 58));
        normal.setCornerRadius(10 * d);

        GradientDrawable focused = new GradientDrawable();
        focused.setColor(Color.rgb(48, 58, 84));
        focused.setCornerRadius(10 * d);
        focused.setStroke((int) (6 * d), Color.rgb(255, 196, 0));

        GradientDrawable disabled = new GradientDrawable();
        disabled.setColor(Color.rgb(28, 32, 44));
        disabled.setCornerRadius(10 * d);

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled}, disabled);
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{}, normal);
        return states;
    }
}
