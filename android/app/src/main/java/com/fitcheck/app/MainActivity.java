package com.fitcheck.app;

import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import java.io.OutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private final Map<String, OutputStream> videoStreams =
            Collections.synchronizedMap(new HashMap<String, OutputStream>());

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WebView webView = getBridge().getWebView();
        webView.addJavascriptInterface(new FitCheckDownloadBridge(), "FitCheckAndroid");
    }

    private final class FitCheckDownloadBridge {
        @JavascriptInterface
        public synchronized String beginVideo(String name, String mimeType) {
            try {
                Uri uri;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Video.Media.DISPLAY_NAME, name);
                    values.put(MediaStore.Video.Media.MIME_TYPE, mimeType);
                    values.put(MediaStore.Video.Media.RELATIVE_PATH,
                            Environment.DIRECTORY_MOVIES + "/FitCheck");
                    values.put(MediaStore.Video.Media.IS_PENDING, 1);
                    uri = getContentResolver().insert(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
                } else {
                    java.io.File dir = new java.io.File(
                            Environment.getExternalStoragePublicDirectory(
                                    Environment.DIRECTORY_MOVIES),
                            "FitCheck");
                    if (!dir.exists() && !dir.mkdirs()) {
                        return "";
                    }
                    java.io.File file = new java.io.File(dir, name);
                    uri = Uri.fromFile(file);
                    OutputStream legacyStream = new java.io.FileOutputStream(file);
                    videoStreams.put(uri.toString(), legacyStream);
                    return uri.toString();
                }

                if (uri == null) return "";
                OutputStream stream = getContentResolver().openOutputStream(uri, "wa");
                if (stream == null) return "";
                videoStreams.put(uri.toString(), stream);
                return uri.toString();
            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public synchronized boolean appendVideo(String uriString, String base64Chunk) {
            try {
                OutputStream stream = videoStreams.get(uriString);
                if (stream == null) return false;
                stream.write(Base64.decode(base64Chunk, Base64.DEFAULT));
                stream.flush();
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public synchronized boolean finishVideo(String uriString) {
            try {
                OutputStream stream = videoStreams.remove(uriString);
                if (stream == null) return false;
                stream.close();

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Uri uri = Uri.parse(uriString);
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Video.Media.IS_PENDING, 0);
                    getContentResolver().update(uri, values, null, null);
                }
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }
}
