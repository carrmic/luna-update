package com.jcarr.lunaupdate;

import android.webkit.WebView;
import android.webkit.WebViewClient;

public class SiteClient extends WebViewClient {
    private final MainActivity activity;

    SiteClient(MainActivity activity) {
        this.activity = activity;
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        if (!activity.siteReady) {
            view.evaluateJavascript("AndroidBridge.siteTitle(document.title)", null);
            return;
        }
        if (activity.isReadingPage()) {
            view.evaluateJavascript("AndroidBridge.pageHtml(document.documentElement.outerHTML)", null);
        }
    }
}
