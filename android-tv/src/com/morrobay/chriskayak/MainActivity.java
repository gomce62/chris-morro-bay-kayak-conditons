package com.morrobay.chriskayak;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    private static final String TARGET_URL = "https://gomce62.github.io/chris-morro-bay-kayak-conditons/";

    private WebView webView;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setBackgroundColor(Color.parseColor("#020617"));

        initTextToSpeech();
        initWebView();
        setContentView(webView);
        applyImmersiveMode();

        webView.loadUrl(TARGET_URL);
    }

    private void initTextToSpeech() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int res = tts.setLanguage(Locale.US);
                ttsReady = (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED);
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {
                        dispatchTtsEvent(utteranceId, "start", 0, 0);
                    }

                    @Override
                    public void onRangeStart(String utteranceId, int start, int end, int frame) {
                        dispatchTtsEvent(utteranceId, "boundary", start, Math.max(0, end - start));
                    }

                    @Override
                    public void onDone(String utteranceId) {
                        dispatchTtsEvent(utteranceId, "end", 0, 0);
                    }

                    @Override
                    public void onError(String utteranceId) {
                        dispatchTtsEvent(utteranceId, "error", 0, 0);
                    }

                    @Override
                    public void onError(String utteranceId, int errorCode) {
                        dispatchTtsEvent(utteranceId, "error", 0, 0);
                    }
                });

                mainHandler.post(() -> {
                    if (webView != null) {
                        webView.evaluateJavascript(
                            "if (window.__androidTTSVoicesReady) window.__androidTTSVoicesReady();",
                            null
                        );
                    }
                });
            }
        });
    }

    private void dispatchTtsEvent(String utteranceId, String type, int charIndex, int charLength) {
        if (utteranceId == null) return;
        final String safeId = utteranceId.replace("\\", "\\\\").replace("'", "\\'");
        final String js = "if (window.__androidTTSEvent) window.__androidTTSEvent('"
                + safeId + "','" + type + "'," + charIndex + "," + charLength + ");";
        mainHandler.post(() -> {
            if (webView != null) {
                webView.evaluateJavascript(js, null);
            }
        });
    }

    private void initWebView() {
        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#020617"));
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.requestFocus();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.addJavascriptInterface(new AndroidTTSBridge(), "AndroidTTS");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && host.endsWith("github.io")) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception ignored) {
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                view.evaluateJavascript(buildTtsPolyfillJs(), null);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                view.evaluateJavascript(buildTtsPolyfillJs(), null);
                view.evaluateJavascript(buildTvNavigationHelperJs(), null);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    showOfflinePage(view);
                }
            }
        });
    }

    private void showOfflinePage(WebView view) {
        String html = "<!DOCTYPE html><html><body style='margin:0;background:#020617;color:#f8fafc;"
                + "font-family:sans-serif;display:flex;flex-direction:column;align-items:center;"
                + "justify-content:center;height:100vh;text-align:center;padding:24px;'>"
                + "<h1 style='color:#2dd4bf;margin-bottom:8px;'>Morro Bay Kayak Conditions</h1>"
                + "<p style='color:#94a3b8;max-width:480px;margin-bottom:24px;'>"
                + "Waiting for internet connection to load live Morro Bay tides, weather, and webcams.</p>"
                + "<button autofocus onclick=\"location.href='" + TARGET_URL + "'\" "
                + "style='background:#14b8a6;color:#020617;border:none;padding:14px 28px;"
                + "border-radius:12px;font-size:18px;font-weight:700;cursor:pointer;'>"
                + "Retry Connection</button></body></html>";
        view.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    private String buildTvNavigationHelperJs() {
        return "(function(){"
                + "if(window.__tvNavInstalled)return;window.__tvNavInstalled=true;"
                + "document.addEventListener('focusin',function(e){"
                + "var t=e.target;if(t&&typeof t.scrollIntoView==='function'){"
                + "try{t.scrollIntoView({block:'nearest',inline:'nearest',behavior:'smooth'});}catch(err){t.scrollIntoView(false);}"
                + "}"
                + "},true);"
                + "if(!document.getElementById('tv-indie-modal-style')){"
                + "var st=document.createElement('style');st.id='tv-indie-modal-style';"
                + "st.textContent="
                + "'#indie-modal{padding:8px !important;}'"
                + "+'#indie-modal aside{max-width:94vw !important;width:94vw !important;max-height:96vh !important;overflow:hidden !important;display:flex !important;flex-direction:column !important;}'"
                + "+'#indie-modal aside>div:first-child{padding:8px 14px !important;flex-shrink:0 !important;}'"
                + "+'#indie-modal aside>div:last-child{padding:8px 14px !important;flex-shrink:0 !important;}'"
                + "+'#indie-presenter-mount,#indie-presenter-mount indie-presenter{display:block !important;width:100% !important;}'"
                + "+'#indie-modal .pointer-events-none.absolute{top:auto !important;bottom:10px !important;}';"
                + "(document.head||document.documentElement).appendChild(st);"
                + "}"
                + "function patchIndiePresenter(){"
                + "var mount=document.getElementById('indie-presenter-mount');"
                + "if(!mount)return;"
                + "var el=mount.querySelector('indie-presenter');"
                + "if(!el)return;"
                + "if(el.getAttribute('show-captions')!=='false'){el.setAttribute('show-captions','false');}"
                + "if(el.shadowRoot&&!el.shadowRoot.getElementById('tv-indie-shadow-style')){"
                + "var sst=document.createElement('style');sst.id='tv-indie-shadow-style';"
                + "sst.textContent="
                + "'.indie-captions{display:none !important;}'"
                + "+'.indie-stage{height:calc(96vh - 106px) !important;min-height:0 !important;aspect-ratio:auto !important;}'"
                + "+'.indie-char-wrap{height:98% !important;bottom:-0.5% !important;}'"
                + "+'.indie-ground-shadow{bottom:2% !important;width:38% !important;}';"
                + "el.shadowRoot.appendChild(sst);"
                + "}"
                + "}"
                + "patchIndiePresenter();"
                + "var obs=new MutationObserver(function(){patchIndiePresenter();});"
                + "if(document.body){obs.observe(document.body,{childList:true,subtree:true});}"
                + "else{document.addEventListener('DOMContentLoaded',function(){patchIndiePresenter();if(document.body)obs.observe(document.body,{childList:true,subtree:true});});}"
                + "})();";
    }

    private String buildTtsPolyfillJs() {
        return "(function(){"
                + "if(typeof window.AndroidTTS==='undefined')return;"
                + "if(typeof window.speechSynthesis!=='undefined'&&typeof window.SpeechSynthesisUtterance!=='undefined'&&!window.speechSynthesis.__isAndroidPolyfill)return;"
                + "var utterances={};var seq=0;var listeners={voiceschanged:[]};var speaking=false;"
                + "function Utterance(text){this.text=text||'';this.rate=1;this.pitch=1;this.voice=null;"
                + "this.onstart=null;this.onboundary=null;this.onend=null;this.onerror=null;}"
                + "function parseVoices(){try{var raw=window.AndroidTTS.getVoicesJson();"
                + "var arr=JSON.parse(raw||'[]');return arr.map(function(v){return{"
                + "name:v.name,lang:v.lang,voiceURI:v.voiceURI,localService:true,'default':!!v['default']};});"
                + "}catch(e){return [];}}"
                + "window.__androidTTSEvent=function(id,type,charIndex,charLength){"
                + "var u=utterances[id];if(!u)return;"
                + "if(type==='start'){speaking=true;if(typeof u.onstart==='function')u.onstart({});}"
                + "else if(type==='boundary'){if(typeof u.onboundary==='function')u.onboundary({charIndex:charIndex,charLength:charLength});}"
                + "else if(type==='end'){speaking=false;delete utterances[id];if(typeof u.onend==='function')u.onend({});}"
                + "else if(type==='error'){speaking=false;delete utterances[id];if(typeof u.onerror==='function')u.onerror({});}"
                + "};"
                + "window.__androidTTSVoicesReady=function(){"
                + "(listeners.voiceschanged||[]).forEach(function(fn){try{fn({});}catch(e){}});"
                + "};"
                + "window.SpeechSynthesisUtterance=Utterance;"
                + "window.speechSynthesis={"
                + "__isAndroidPolyfill:true,"
                + "get speaking(){return speaking;},"
                + "get pending(){return false;},"
                + "get paused(){return false;},"
                + "getVoices:function(){return parseVoices();},"
                + "addEventListener:function(ev,fn){if(!listeners[ev])listeners[ev]=[];if(listeners[ev].indexOf(fn)<0)listeners[ev].push(fn);},"
                + "removeEventListener:function(ev,fn){if(!listeners[ev])return;listeners[ev]=listeners[ev].filter(function(f){return f!==fn;});},"
                + "cancel:function(){speaking=false;utterances={};try{window.AndroidTTS.stop();}catch(e){}},"
                + "speak:function(u){if(!u||!u.text)return;var id='utt_'+(++seq);utterances[id]=u;"
                + "var vName=(u.voice&&u.voice.voiceURI)?u.voice.voiceURI:'';"
                + "try{window.AndroidTTS.speak(id,String(u.text),Number(u.rate||1),Number(u.pitch||1),vName);}catch(e){"
                + "if(typeof u.onerror==='function')u.onerror({});}}"
                + "};"
                + "})();";
    }

    public class AndroidTTSBridge {
        @JavascriptInterface
        public void speak(String id, String text, float rate, float pitch, String voiceName) {
            if (!ttsReady || tts == null) {
                dispatchTtsEvent(id, "error", 0, 0);
                return;
            }
            mainHandler.post(() -> {
                try {
                    tts.setSpeechRate(Math.max(0.5f, Math.min(2.0f, rate)));
                    tts.setPitch(Math.max(0.5f, Math.min(2.0f, pitch)));
                    if (voiceName != null && !voiceName.isEmpty()) {
                        Set<Voice> voices = tts.getVoices();
                        if (voices != null) {
                            for (Voice v : voices) {
                                if (voiceName.equals(v.getName())) {
                                    tts.setVoice(v);
                                    break;
                                }
                            }
                        }
                    }
                    Bundle params = new Bundle();
                    params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id);
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, id);
                } catch (Exception e) {
                    dispatchTtsEvent(id, "error", 0, 0);
                }
            });
        }

        @JavascriptInterface
        public void stop() {
            mainHandler.post(() -> {
                if (tts != null) {
                    tts.stop();
                }
            });
        }

        @JavascriptInterface
        public String getVoicesJson() {
            JSONArray arr = new JSONArray();
            if (!ttsReady || tts == null) return arr.toString();
            try {
                Set<Voice> voices = tts.getVoices();
                Voice def = tts.getDefaultVoice();
                if (voices != null) {
                    for (Voice v : voices) {
                        if (v.getLocale() != null && "en".equalsIgnoreCase(v.getLocale().getLanguage())) {
                            JSONObject obj = new JSONObject();
                            obj.put("name", v.getName());
                            obj.put("lang", v.getLocale().toLanguageTag());
                            obj.put("voiceURI", v.getName());
                            obj.put("default", def != null && v.getName().equals(def.getName()));
                            arr.put(obj);
                        }
                    }
                }
            } catch (Exception ignored) {
            }
            return arr.toString();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView != null) {
            webView.evaluateJavascript(
                "(function(){var m=document.getElementById('indie-modal');"
                + "if(m&&!m.classList.contains('hidden')&&typeof closeIndieBriefing==='function'){"
                + "closeIndieBriefing();return 'closed';}return 'none';})();",
                result -> {
                    if ("\"closed\"".equals(result)) {
                        return;
                    }
                    if (webView.canGoBack()) {
                        webView.goBack();
                    } else {
                        finish();
                    }
                }
            );
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyImmersiveMode();
        }
    }

    private void applyImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            );
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
