package com.example.gifftlyget;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;


import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button; // ✅ Add this import
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChatActivity extends AppCompatActivity {

    private String currentUser, otherUser;
    private List<Message> messageList;
    private MessageAdapter adapter;
    private DatabaseReference messageRef;
    private Context context;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        Log.d("ChatActivity", "ChatActivity started");

        // ✅ Correct: extract AND assign to fields
        currentUser = getIntent().getStringExtra("currentUser");
        otherUser = getIntent().getStringExtra("otherUser");

        TextView textUsername = findViewById(R.id.textUsername);
        ImageView imageProfile = findViewById(R.id.imageProfile);

        DatabaseReference userRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users").child(otherUser);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String name = snapshot.child("username").getValue(String.class); // ✅ match your node
                    if (name != null) {
                        textUsername.setText(otherUser);
                    }

                    String base64Image = snapshot.child("profileImage").getValue(String.class); // ✅ match your node
                    if (base64Image != null && !base64Image.isEmpty()) {
                        try {
                            byte[] decodedBytes = Base64.decode(base64Image, Base64.DEFAULT);
                            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                            imageProfile.setImageBitmap(bitmap);
                        } catch (Exception e) {
                            Log.e("ChatActivity", "Error decoding profile image", e);
                            imageProfile.setImageResource(R.drawable.baseline_person_24); // fallback
                        }
                    } else {
                        imageProfile.setImageResource(R.drawable.baseline_person_24); // fallback if empty
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ChatActivity", "Failed to load user data", error.toException());
            }
        });


        Log.d("ChatActivity", "Sender ID: " + currentUser);
        Log.d("ChatActivity", "Receiver ID: " + otherUser);

        // ✅ Optional: validate
        if (currentUser == null || otherUser == null) {
            Toast.makeText(this, "Missing chat info", Toast.LENGTH_SHORT).show();
            return;
        }

        String chatId = getChatId(currentUser, otherUser);
        messageRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("messages").child(chatId);

        RecyclerView recyclerView = findViewById(R.id.chatRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        messageList = new ArrayList<>();
        adapter = new MessageAdapter(this, messageList, currentUser); // ✅ Pass current user
        recyclerView.setAdapter(adapter);

        EditText input = findViewById(R.id.messageEditText);
        ImageButton sendBtn = findViewById(R.id.sendButton);

        sendBtn.setOnClickListener(v -> {
            String msg = input.getText().toString().trim();
            if (!msg.isEmpty()) {
                String id = messageRef.push().getKey();
                Message message = new Message(currentUser, otherUser, msg, System.currentTimeMillis());
                messageRef.child(id).setValue(message).addOnSuccessListener(aVoid -> {
                    input.setText("");
                    sendNotificationToUser(otherUser, currentUser, msg); // 🔔
                });
            }
        });

        messageRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                messageList.clear();
                for (DataSnapshot snap : snapshot.getChildren()) {
                    Message m = snap.getValue(Message.class);
                    messageList.add(m);
                }
                adapter.notifyDataSetChanged();
                recyclerView.scrollToPosition(messageList.size() - 1);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ChatActivity", "Failed to load messages", error.toException());
            }
        });

        ImageButton videoCallButton = findViewById(R.id.videoCallButton);
        listenForIncomingCalls(currentUser);
        videoCallButton.setOnClickListener(v -> {
            Intent intent = new Intent(ChatActivity.this, VideocallActivity.class);
            intent.putExtra("currentUser", currentUser);
            intent.putExtra("otherUser", otherUser);
            intent.putExtra("isCaller", true);
            startActivity(intent);
        });

        MaterialToolbar toolbar = findViewById(R.id.chatToolbar);

        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); //  Force white color
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private String getChatId(String user1, String user2) {
        return (user1.compareTo(user2) < 0) ? user1 + "_" + user2 : user2 + "_" + user1;
    }

    private void listenForIncomingCalls(String currentUser) {
        DatabaseReference callRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("videoCalls");

        callRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot callSnapshot : snapshot.getChildren()) {
                    FirebaseRingingManager.VideoCallRequest call = callSnapshot.getValue(FirebaseRingingManager.VideoCallRequest.class);

                    if (call != null
                            && call.status != null
                            && call.receiver != null
                            && call.status.equals("ringing")
                            && call.receiver.equals(currentUser)) {

                        new AlertDialog.Builder(ChatActivity.this)
                                .setTitle("Incoming Video Call")
                                .setMessage("From: " + call.caller)
                                .setCancelable(false)
                                .setPositiveButton("Accept", (dialog, which) -> {
                                    Intent intent = new Intent(ChatActivity.this, VideocallActivity.class);
                                    intent.putExtra("currentUser", currentUser);
                                    intent.putExtra("otherUser", call.caller);
                                    intent.putExtra("isCaller", false);
                                    startActivity(intent);

                                    FirebaseRingingManager.getVideoCallRef(call.caller, call.receiver)
                                            .child("status").setValue("accepted");
                                })
                                .setNegativeButton("Reject", (dialog, which) -> {
                                    FirebaseRingingManager.endCall(call.caller, call.receiver);
                                })
                                .show();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ChatActivity", "Error listening for calls: " + error.getMessage());
            }
        });
    }

    private void sendNotificationToUser(String receiverId, String senderId, String messageText) {
        DatabaseReference notifRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("notifications").child(receiverId);

        String notifId = notifRef.push().getKey();
        if (notifId != null) {
            Map<String, Object> notifData = new HashMap<>();
            notifData.put("title", "New Message");
            notifData.put("message", senderId + ": " + messageText);
            notifData.put("timestamp", new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date()));
            notifData.put("from", senderId);
            notifData.put("read", false);

            notifRef.child(notifId).setValue(notifData)
                    .addOnSuccessListener(aVoid ->
                            Log.d("Notification", "Message notification sent to " + receiverId))
                    .addOnFailureListener(e ->
                            Log.e("Notification", "Failed to send message notification", e));
        }
    }
}
