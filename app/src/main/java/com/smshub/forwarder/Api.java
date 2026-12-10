package com.smshub.forwarder;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

public class Api {
    public static SharedPreferences prefs(Context c) { return c.getSharedPreferences("smshub", Context.MODE_PRIVATE); }

    static String base(Context c) {
        String u = prefs(c).getString("url", "").trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        if (u.endsWith("/api")) u = u.substring(0, u.length() - 4);
        return u;
    }

    /** Returns HTTP code, or -1 on network error. */
    public static int post(Context c, String endpoint, String json, StringBuilder out) {
        return postTo(base(c), prefs(c).getString("token", "").trim(), endpoint, json, out, true);
    }

    /** Pairing checks use candidate credentials without replacing the current connection. */
    public static int postTo(String baseUrl, String token, String endpoint, String json, StringBuilder out) {
        return postTo(baseUrl, token, endpoint, json, out, false);
    }

    private static int postTo(String baseUrl, String token, String endpoint, String json,
                              StringBuilder out, boolean followRedirects) {
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(baseUrl + "/api/" + endpoint).openConnection();
            con.setConnectTimeout(15000); con.setReadTimeout(20000);
            con.setInstanceFollowRedirects(followRedirects);
            con.setRequestMethod("POST"); con.setDoOutput(true);
            con.setRequestProperty("Content-Type", "application/json");
            con.setRequestProperty("Accept", "application/json");
            con.setRequestProperty("Authorization", "Bearer " + token);
            try (OutputStream os = con.getOutputStream()) { os.write(json.getBytes("UTF-8")); }
            int code = con.getResponseCode();
            InputStream is = code < 400 ? con.getInputStream() : con.getErrorStream();
            if (is != null && out != null) { Scanner s = new Scanner(is, "UTF-8").useDelimiter("\\A"); if (s.hasNext()) out.append(s.next()); }
            return code;
        } catch (Exception e) {
            if (out != null) out.append("Network connection failed");
            return -1;
        } finally { if (con != null) con.disconnect(); }
    }
}
