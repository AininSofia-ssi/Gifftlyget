package com.example.gifftlyget;



//import static com.example.gifftlyget.ItemAdapter.EDIT_ITEM_REQUEST_CODE;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.gifftlyget.databinding.ActivityHomeBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;


public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;
    private String currentUsername;
    private RecyclerView recyclerView;
    private ItemAdapter itemAdapter;
    private List<Item> itemList;
    private DatabaseReference databaseReference;
    public static final int EDIT_ITEM_REQUEST_CODE = 123;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        BottomNavigationView bottomNav = binding.bottomNavigationView;

        // ✅ Setup Notification Channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "notif_channel",
                    "Status Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        // ✅ Ask for notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
        }

        // ✅ Retrieve current username
        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        currentUsername = sharedPreferences.getString("username", null);
        Log.d("HomeActivity", "Retrieved username from prefs: " + currentUsername);

        if (currentUsername == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        } else {
            showNotificationBadgeIfUnread(currentUsername);
        }

        // ✅ Setup RecyclerView
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        itemList = new ArrayList<>();
        itemAdapter = new ItemAdapter(this, itemList);
        recyclerView.setAdapter(itemAdapter);

        TextView textGreeting = findViewById(R.id.textGreeting);
        DatabaseReference userRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users").child(currentUsername);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String name = snapshot.child("name").getValue(String.class);
                    if (name != null) {
                        textGreeting.setText("Hello, " + name + " !");
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeActivity", "Failed to load full name", error.toException());
            }
        });

        // ✅ Load donor's own items
        databaseReference = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("items");
        loadUserItems();

        // ✅ Setup bottom nav background
        bottomNav.setBackground(null);
        bottomNav.setBackgroundColor(ContextCompat.getColor(this, R.color.verydarkgreen));

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.home) {
                return true; // Already on home
            }

            Intent intent = null;

            if (id == R.id.favourite) {
                intent = new Intent(this, WishlistActivity.class);
            } else if (id == R.id.additem) {
                intent = new Intent(this, UploadItemActivity.class);
            } else if (id == R.id.notification) {
                binding.bottomNavigationView.removeBadge(R.id.notification);
                intent = new Intent(this, NotificationActivity.class);
            } else if (id == R.id.profile) {
                intent = new Intent(this, ProfileActivity.class);
            }

            if (intent != null) {
                intent.putExtra("username", currentUsername);
                startActivity(intent);
            }
            return true;
        });
    }

    private void showNotificationBadgeIfUnread(String username) {
        DatabaseReference notifRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("notifications").child(username);

        notifRef.orderByChild("read").equalTo(false)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        int count = (int) snapshot.getChildrenCount();
                        BadgeDrawable badge = binding.bottomNavigationView.getOrCreateBadge(R.id.notification);
                        if (count > 0) {
                            badge.setVisible(true);
                            badge.setNumber(count);
                        } else {
                            binding.bottomNavigationView.removeBadge(R.id.notification);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e("HomeActivity", "Failed to read notifications", error.toException());
                    }
                });
    }

    private void loadUserItems() {
        databaseReference.orderByChild("donorId").equalTo(currentUsername)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        itemList.clear();
                        for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                            Item item = dataSnapshot.getValue(Item.class);
                            // ✅ Set the itemId from Firebase key
                            if (item != null) {
                                item.setItemId(dataSnapshot.getKey()); // 🔥 this is critical
                                itemList.add(item);
                                Log.d("HomeActivity", "Loaded item with ID: " + dataSnapshot.getKey());

                            }
                        }
                        itemAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(HomeActivity.this, "Failed to load items", Toast.LENGTH_SHORT).show();
                    }
                });

        // 🔎 Explore button
        View exploreButton = findViewById(R.id.exploreButton);
        exploreButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, ExploreItemsActivity.class);
            intent.putExtra("username", currentUsername);
            startActivity(intent);
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == EDIT_ITEM_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            String returnedUsername = data.getStringExtra("username");
            if (returnedUsername != null) {
                currentUsername = returnedUsername;
                Log.d("HomeActivity", "Username returned from edit: " + currentUsername);
            }
            loadUserItems(); // ✅ reload updated items
        }
    }


}
