package com.smshub.forwarder;

public final class PairingConfigTest {
    private static int checks;
    private static void expect(boolean value, String description) {
        if (!value) throw new AssertionError(description);
        checks++;
    }
    private static void rejects(String raw) throws Exception {
        boolean rejected = false;
        try { PairingConfig.parse(raw); } catch (Exception e) { rejected = true; }
        expect(rejected, "Unsafe QR accepted");
    }
    public static void main(String[] args) throws Exception {
        PairingConfig valid = PairingConfig.parse("{\"url\":\"https://sms.example.com\",\"token\":\"tok_12345678\"}");
        expect(valid.url.equals("https://sms.example.com"), "Panel URL preserved");
        expect(valid.token.equals("tok_12345678"), "Device token preserved");
        PairingConfig nested = PairingConfig.parse("{\"url\":\"https://sms.example.com/hub/api/\",\"token\":\"tok_12345678\"}");
        expect(nested.url.equals("https://sms.example.com/hub"), "Subfolder and API suffix normalized");
        rejects("not a QR payload");
        rejects("{\"url\":\"http://sms.example.com\",\"token\":\"tok_12345678\"}");
        rejects("{\"url\":\"https://user:pass@sms.example.com\",\"token\":\"tok_12345678\"}");
        rejects("{\"url\":\"https://sms.example.com?redirect=other\",\"token\":\"tok_12345678\"}");
        rejects("{\"url\":\"https://sms.example.com#other\",\"token\":\"tok_12345678\"}");
        rejects("{\"url\":\"https://sms.example.com\"}");
        rejects("{\"url\":\"https://sms.example.com\",\"token\":12345678}");
        rejects("{\"url\":\"https://sms.example.com\",\"token\":\"tok_12\\r\\nBearer\"}");
        rejects("{\"url\":\"https://sms.example.com\",\"token\":\"\"}");
        rejects("{\"url\":\"https://sms.example.com:99999\",\"token\":\"tok_12345678\"}");
        expect(PairingConfig.acceptsResponse(200, "{\"success\":true}"), "Authenticated success accepted");
        expect(!PairingConfig.acceptsResponse(401, "{\"success\":true}"), "Invalid token rejected");
        expect(!PairingConfig.acceptsResponse(200, "<html>Login</html>"), "HTML page is not connection success");
        expect(!PairingConfig.acceptsResponse(200, "{\"success\":false}"), "Failed ping rejected");
        expect(!PairingConfig.acceptsResponse(200, "{\"success\":\"true\"}"), "Malformed success rejected");
        expect(!PairingConfig.acceptsResponse(302, "{\"success\":true}"), "Redirect cannot establish connection");
        System.out.println("PairingConfig: " + checks + " checks passed");
    }
}
