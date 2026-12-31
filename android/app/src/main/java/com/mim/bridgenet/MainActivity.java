package com.mim.bridgenet;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private OfflineVoiceEngine engine;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        engine = new OfflineVoiceEngine(this);
        getBridge().getWebView().addJavascriptInterface(
                new BridgeNetJsInterface(engine), "BridgeNetNative");
    }
}
