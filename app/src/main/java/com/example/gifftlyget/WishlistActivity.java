package com.example.gifftlyget;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class WishlistActivity extends AppCompatActivity {

    private RecyclerView wishlistRecyclerView;
    private WishlistAdapter wishlistAdapter;
    private List<Item> wishlistItems;

    // Define status list
    private List<Request> requestList = new ArrayList<>();

    private Map<String, String> itemStatusMap = new HashMap<>();

    private String currentUsername;
    private DatabaseReference requestsRef, itemsRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wishlist);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        currentUsername = prefs.getString("username", null);
        if (currentUsername == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        wishlistRecyclerView = findViewById(R.id.wishlistRecyclerView);
        wishlistRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        wishlistItems = new ArrayList<>();

        //requestStatuses = new ArrayList<>(); // ✅ Add this line

        FirebaseDatabase database = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app");
        requestsRef = database.getReference("requests");
        itemsRef = database.getReference("items");

        loadWishlistItems();


        wishlistAdapter = new WishlistAdapter(this, wishlistItems, requestList, currentUsername);
        wishlistRecyclerView.setAdapter(wishlistAdapter);

        MaterialToolbar toolbar = findViewById(R.id.wishlistToolbar);

        toolbar.setTitle("My Wishlists");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // ✅ Force white color
        toolbar.setNavigationOnClickListener(v -> finish());


    }

    private void loadWishlistItems() {
        requestsRef.orderByChild("receiverId").equalTo(currentUsername)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot requestSnapshot) {
                        wishlistItems.clear();
                        requestList.clear(); // 👈 clear previous
                        for (DataSnapshot reqSnap : requestSnapshot.getChildren()) {
                            Request request = reqSnap.getValue(Request.class);
                            if (request != null && request.getItemId() != null) {
                                request.setRequestId(reqSnap.getKey()); // Set the key!
                                itemsRef.child(request.getItemId())
                                        .addListenerForSingleValueEvent(new ValueEventListener() {
                                            @Override
                                            public void onDataChange(@NonNull DataSnapshot itemSnap) {
                                                Item item = itemSnap.getValue(Item.class);
                                                if (item != null) {
                                                    wishlistItems.add(item);
                                                    requestList.add(request); // Store the full request
                                                    wishlistAdapter.notifyDataSetChanged();
                                                }
                                            }

                                            @Override
                                            public void onCancelled(@NonNull DatabaseError error) {
                                                Toast.makeText(WishlistActivity.this, "Error loading item", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                            }
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(WishlistActivity.this, "Error loading wishlist", Toast.LENGTH_SHORT).show();
                    }
                });
    }

}
