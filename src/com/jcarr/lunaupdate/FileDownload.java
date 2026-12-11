package com.jcarr.lunaupdate;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

class FileDownload implements Runnable {
    private final MainActivity activity;
    private final String startUrl;
    private final String referer;
    private final String userAgent;
    private final String cookies;
    private final File target;

    FileDownload(MainActivity activity, String startUrl, String referer, String userAgent, String cookies, File target) {
        this.activity = activity;
        this.startUrl = startUrl;
        this.referer = referer;
        this.userAgent = userAgent;
        this.cookies = cookies;
        this.target = target;
    }

    @Override
    public void run() {
        HttpURLConnection conn = null;
        FileOutputStream out = null;
        InputStream in = null;
        try {
            String url = startUrl;
            String cookieHeader = cookies;
            for (int hop = 0; hop < 8; hop++) {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(60000);
                conn.setRequestProperty("User-Agent", userAgent);
                conn.setRequestProperty("Accept", "*/*");
                if (referer != null) conn.setRequestProperty("Referer", referer);
                if (cookieHeader != null && cookieHeader.length() > 0) {
                    conn.setRequestProperty("Cookie", cookieHeader);
                }
                int code = conn.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String next = conn.getHeaderField("Location");
                    conn.disconnect();
                    conn = null;
                    if (next == null) throw new Exception("The download address was incomplete.");
                    url = new URL(new URL(url), next).toString();
                    cookieHeader = android.webkit.CookieManager.getInstance().getCookie(url);
                    continue;
                }
                if (code != 200) throw new Exception("APK Mirror did not send the file (" + code + ").");
                int total = conn.getContentLength();
                in = conn.getInputStream();
                out = new FileOutputStream(target);
                byte[] buf = new byte[65536];
                int written = 0;
                int n;
                int lastPct = -1;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    written += n;
                    if (total > 0) {
                        int pct = (int) (written * 100L / total);
                        if (pct != lastPct && pct % 5 == 0) {
                            lastPct = pct;
                            activity.onNativeProgress(pct);
                        }
                    }
                }
                out.close();
                out = null;
                activity.onNativeDownloadDone(written);
                return;
            }
            throw new Exception("The download address kept redirecting.");
        } catch (Exception e) {
            activity.onNativeDownloadFail(e.getMessage() == null ? "The download could not be fetched." : e.getMessage());
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
            try { if (out != null) out.close(); } catch (Exception ignored) {}
            if (conn != null) conn.disconnect();
        }
    }
}
