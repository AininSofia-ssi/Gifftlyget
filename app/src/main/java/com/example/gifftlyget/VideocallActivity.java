package com.example.gifftlyget;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import im.zego.zegoexpress.ZegoExpressEngine;
import im.zego.zegoexpress.callback.IZegoDestroyCompletionCallback;
import im.zego.zegoexpress.callback.IZegoEventHandler;
import im.zego.zegoexpress.constants.ZegoPlayerState;
import im.zego.zegoexpress.constants.ZegoPublisherState;
import im.zego.zegoexpress.constants.ZegoRoomStateChangedReason;
import im.zego.zegoexpress.constants.ZegoScenario;
import im.zego.zegoexpress.constants.ZegoStreamQualityLevel;
import im.zego.zegoexpress.constants.ZegoUpdateType;
import im.zego.zegoexpress.entity.ZegoCanvas;
import im.zego.zegoexpress.entity.ZegoEngineProfile;
import im.zego.zegoexpress.entity.ZegoRoomConfig;
import im.zego.zegoexpress.entity.ZegoStream;
import im.zego.zegoexpress.entity.ZegoUser;

import android.content.pm.PackageManager;
import android.util.Log;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.core.content.ContextCompat;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import android.Manifest;

import com.google.android.material.appbar.MaterialToolbar;


public class VideocallActivity extends AppCompatActivity {

    private static final long APP_ID = 684152042;
    private static final String APP_SIGN = "edbc4566a8072ad1a3682cd032140cf1f9353658e06b290ced1a493c72caa84d";

    private String currentUser;
    private String otherUser;
    private boolean isCaller;
    private String roomId;

    private TextureView previewView;
    private TextureView remoteView;
    private ZegoExpressEngine engine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_videocall);

        currentUser = sanitizeForZego(getIntent().getStringExtra("currentUser"));
        otherUser = sanitizeForZego(getIntent().getStringExtra("otherUser"));

        currentUser = getIntent().getStringExtra("currentUser");
        otherUser = getIntent().getStringExtra("otherUser");
        isCaller = getIntent().getBooleanExtra("isCaller", false);
        roomId = generateRoomId(currentUser, otherUser);

        previewView = findViewById(R.id.previewView);
        remoteView = findViewById(R.id.remoteView);

        Log.d("ZEGOCALL", "onCreate: isCaller = " + isCaller);
        Log.d("ZEGOCALL", "currentUser = " + currentUser);
        Log.d("ZEGOCALL", "otherUser = " + otherUser);
        Log.d("ZEGOCALL", "roomId = " + roomId);

        checkPermissions();

        ImageButton startButton = findViewById(R.id.startButton);
        ImageButton stopButton = findViewById(R.id.stopButton);

        startButton.setOnClickListener(v -> {
            if (isCaller) {
                FirebaseRingingManager.sendCallRequest(currentUser, otherUser);
            }
            startCall();
        });

        stopButton.setOnClickListener(v -> {
            FirebaseRingingManager.endCall(currentUser, otherUser);
            stopCall();
        });

        MaterialToolbar toolbar = findViewById(R.id.videocallToolbar);
        toolbar.setTitle("Video Call");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // Force white color
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void checkPermissions() {
        String[] permissions = {Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO};
        List<String> toRequest = new ArrayList<>();
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(perm);
            }
        }
        if (!toRequest.isEmpty()) {
            ActivityCompat.requestPermissions(this, toRequest.toArray(new String[0]), 101);
        }
    }

    private String generateRoomId(String user1, String user2) {
        return (user1.compareTo(user2) < 0) ? user1 + "_" + user2 : user2 + "_" + user1;
    }

    private void startCall() {
        // Avoid creating engine multiple times
        if (engine != null) {
            Log.w("ZEGOCALL", "Engine already created.");
            return;
        }

        ZegoEngineProfile profile = new ZegoEngineProfile();
        profile.appID = APP_ID;
        profile.appSign = APP_SIGN;
        profile.application = getApplication();
        profile.scenario = ZegoScenario.GENERAL;

        engine = ZegoExpressEngine.createEngine(profile, null);
        setEventHandler();

        ZegoUser user = new ZegoUser(currentUser);

        ZegoRoomConfig config = new ZegoRoomConfig();
        config.isUserStatusNotify = true;

        Log.d("ZEGOCALL", "Trying to loginRoom: " + roomId + " as " + currentUser);
        engine.loginRoom(roomId, user, config, (errorCode, data) -> {
            if (errorCode == 0) {
                Log.d("ZEGOCALL", "Login success!");

                // Caller publishes and previews
                if (isCaller) {
                    ZegoCanvas localCanvas = new ZegoCanvas(previewView);
                    engine.startPreview(localCanvas);
                    engine.startPublishingStream(currentUser + "_stream");
                }

            } else {
                Log.e("ZEGOCALL", "Login failed: " + errorCode);
                Toast.makeText(this, "Login failed: " + errorCode, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String sanitizeForZego(String input) {
        return input.replaceAll("[^a-zA-Z0-9_\\-]", "_");  // replaces all unsafe characters with _
    }


    private void setEventHandler() {
        engine.setEventHandler(new IZegoEventHandler() {
            @Override
            public void onRoomStreamUpdate(String roomID, ZegoUpdateType updateType,
                                           ArrayList<ZegoStream> streamList, JSONObject extendedData) {
                Log.d("ZEGOCALL", "onRoomStreamUpdate: " + updateType + ", streams: " + streamList.size());

                if (updateType == ZegoUpdateType.ADD && !streamList.isEmpty()) {
                    ZegoCanvas remoteCanvas = new ZegoCanvas(remoteView);
                    engine.startPlayingStream(otherUser + "_stream", remoteCanvas);

                    // Recipient also publishes after seeing the stream added
                    if (!isCaller) {
                        ZegoCanvas localCanvas = new ZegoCanvas(previewView);
                        engine.startPreview(localCanvas);
                        engine.startPublishingStream(currentUser + "_stream");
                    }
                }

                if (updateType == ZegoUpdateType.DELETE) {
                    engine.stopPlayingStream(otherUser + "_stream");
                }
            }

            @Override
            public void onRoomUserUpdate(String roomID, ZegoUpdateType updateType,
                                         ArrayList<ZegoUser> userList) {
                Log.d("ZEGOCALL", "onRoomUserUpdate: " + updateType + ", users: " + userList.size());
            }
        });
    }

    private void stopCall() {
        if (engine != null) {
            engine.stopPublishingStream();
            engine.stopPreview();
            engine.logoutRoom();

            ZegoExpressEngine.destroyEngine(() -> {
                engine = null;
                Log.d("ZEGOCALL", "Engine destroyed");
                Toast.makeText(VideocallActivity.this, "Call ended", Toast.LENGTH_SHORT).show();
            });
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        FirebaseRingingManager.endCall(currentUser, otherUser);
        stopCall();
    }
}
