package com.jcarr.lunaupdate;

import android.util.Base64;
import android.webkit.JavascriptInterface;

public class Bridge {
    private final MainActivity activity;

    Bridge(MainActivity activity) {
        this.activity = activity;
    }

    @JavascriptInterface
    public void siteTitle(String title) {
        activity.onBridgeTitle(title);
    }

    @JavascriptInterface
    public void pageHtml(String html) {
        activity.onBridgePageHtml(html);
    }

    @JavascriptInterface
    public void pageText(String status, String body) {
        activity.onBridgePage(status, body);
    }

    @JavascriptInterface
    public void fail(String message) {
        activity.onBridgeFail(message);
    }

    @JavascriptInterface
    public void fileStart(int length) {
        activity.onBridgeFileStart(length);
    }

    @JavascriptInterface
    public void fileChunk(String b64) {
        activity.onBridgeFileChunk(b64);
    }

    @JavascriptInterface
    public void fileDone() {
        activity.onBridgeFileDone();
    }

    static byte[] decode(String b64) {
        return Base64.decode(b64, Base64.DEFAULT);
    }
}
