package cm.odigital.dexterwhatsapp;

import javafx.scene.web.WebView;

/** A named WhatsApp Web profile owned by the local desktop application. */
public final class Session {
    private final String id;
    private final String name;
    private WebView webView;

    public Session(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String id() { return id; }
    public String name() { return name; }
    public WebView webView() { return webView; }
    public void setWebView(WebView webView) { this.webView = webView; }
}
