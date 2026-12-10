package com.smshub.forwarder;

import java.net.URI;
import org.json.JSONObject;

/** QR protocol: JSON {"url":"https://panel.example","token":"device-token"}. */
public final class PairingConfig {
    public final String url;
    public final String token;

    private PairingConfig(String url, String token) {
        this.url = url;
        this.token = token;
    }

    public static boolean acceptsResponse(int code, String body) {
        if (code != 200) return false;
        try { return Boolean.TRUE.equals(new JSONObject(body).opt("success")); }
        catch (Exception e) { return false; }
    }

    public static PairingConfig parse(String raw) throws Exception {
        if (raw == null || raw.length() > 4096) throw new IllegalArgumentException("Invalid QR size");
        JSONObject json = new JSONObject(raw);
        Object urlValue = json.opt("url");
        Object tokenValue = json.opt("token");
        if (!(urlValue instanceof String) || !(tokenValue instanceof String)) {
            throw new IllegalArgumentException("Missing URL or token");
        }
        String url = ((String) urlValue).trim();
        String token = ((String) tokenValue).trim();
        URI uri = new URI(url);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
            || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
            || (uri.getPort() != -1 && (uri.getPort() < 1 || uri.getPort() > 65535))) {
            throw new IllegalArgumentException("HTTPS panel URL required");
        }
        if (token.length() < 8 || token.length() > 512 || !token.matches("[A-Za-z0-9_.-]+")) {
            throw new IllegalArgumentException("Invalid device token");
        }
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        if (url.endsWith("/api")) url = url.substring(0, url.length() - 4);
        return new PairingConfig(url, token);
    }
}
