package com.example.gifftlyget;

import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;

    EditText nameEditText, emailEditText, usernameEditText, passwordEditText;
    CircleImageView profileImageView;
    TextView changePhotoText;
    Button updateProfileButton, removePhotoButton;

    private String currentUsername;
    private String profileImageBase64 = "";
    private boolean photoChanged = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Get username
        Intent intent = getIntent();
        currentUsername = intent.getStringExtra("username");

        if (currentUsername == null) {
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            currentUsername = prefs.getString("username", null);
        }

        if (currentUsername == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // UI References
        nameEditText = findViewById(R.id.profile_name);
        emailEditText = findViewById(R.id.profile_email);
        usernameEditText = findViewById(R.id.profile_username);
        passwordEditText = findViewById(R.id.profile_password);
        profileImageView = findViewById(R.id.profileImageView);
        changePhotoText = findViewById(R.id.changePhotoText);
        updateProfileButton = findViewById(R.id.update_profile_button);

        // Optional Remove Button (make sure to add it to XML)
        removePhotoButton = findViewById(R.id.removePhotoButton); // You must add this in XML

        loadProfileFromFirebase();

        changePhotoText.setOnClickListener(v -> openImagePicker());

        removePhotoButton.setOnClickListener(v -> {
            profileImageView.setImageResource(R.drawable.baseline_person_24);
            profileImageBase64 = "";
            photoChanged = true;
        });

        updateProfileButton.setOnClickListener(v -> updateUserProfile());

        MaterialToolbar toolbar = findViewById(R.id.profileToolbar);
        toolbar.setTitle("Profile");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // Force white color
        toolbar.setNavigationOnClickListener(v -> finish());

        ImageButton logoutBtn = findViewById(R.id.logoutButton);
        logoutBtn.setOnClickListener(v -> {
            // Your logout logic (e.g., clear SharedPreferences, go to login screen)
            startActivity(new Intent(ProfileActivity.this, LoginActivity.class));
            finish();
        });

    }

    private void loadProfileFromFirebase() {
        DatabaseReference userRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users").child(currentUsername);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String name = snapshot.child("name").getValue(String.class);
                    String email = snapshot.child("email").getValue(String.class);
                    String username = snapshot.child("username").getValue(String.class);
                    String password = snapshot.child("password").getValue(String.class);
                    String imageBase64 = snapshot.child("profileImage").getValue(String.class);

                    if (name != null) nameEditText.setText(name);
                    if (email != null) emailEditText.setText(email);
                    if (username != null) usernameEditText.setText(username);
                    if (password != null) passwordEditText.setText(password);
                    if (imageBase64 != null && !imageBase64.isEmpty()) {
                        byte[] decodedBytes = Base64.decode(imageBase64, Base64.DEFAULT);
                        Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                        profileImageView.setImageBitmap(bitmap);
                        profileImageBase64 = imageBase64; // store for re-upload
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ProfileActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "Select Picture"), PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri imageUri = data.getData();
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                profileImageView.setImageBitmap(bitmap);
                photoChanged = true;

                // Compress & Encode Base64
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 50, baos);
                byte[] imageBytes = baos.toByteArray();
                profileImageBase64 = Base64.encodeToString(imageBytes, Base64.DEFAULT);

            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(this, "Image error", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateUserProfile() {
        String updatedName = nameEditText.getText().toString().trim();
        String updatedEmail = emailEditText.getText().toString().trim();

        if (updatedName.isEmpty() || updatedEmail.isEmpty()) {
            Toast.makeText(this, "Name and Email cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog dialog = new ProgressDialog(this);
        dialog.setMessage("Updating...");
        dialog.setCancelable(false);
        dialog.show();

        DatabaseReference userRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users").child(currentUsername);

        userRef.child("name").setValue(updatedName);
        userRef.child("email").setValue(updatedEmail);

        if (photoChanged) {
            userRef.child("profileImage").setValue(profileImageBase64);
        }

        dialog.dismiss();
        Toast.makeText(this, "Profile updated!", Toast.LENGTH_SHORT).show();
    }
}
