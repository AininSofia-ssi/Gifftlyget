package com.example.gifftlyget;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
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

import java.util.ArrayList;
import java.util.List;

public class RequestsForItemActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private RequestAdapter requestAdapter;
    private List<Request> requestList;
    private DatabaseReference requestRef;

    private String currentUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_requests_for_item);

        recyclerView = findViewById(R.id.requestsRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        requestList = new ArrayList<>();

        // ✅ Assign to class-level variable
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        currentUsername = prefs.getString("username", null);

        String itemId = getIntent().getStringExtra("itemId");
        if (itemId == null) {
            Toast.makeText(this, "No item ID passed", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        requestRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("requests");

        loadRequestsForItem(itemId);



        requestAdapter = new RequestAdapter(this, requestList, currentUsername);
        recyclerView.setAdapter(requestAdapter);

        MaterialToolbar toolbar = findViewById(R.id.requestsToolbar);
        toolbar.setTitle("Requests");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // Force white color
        toolbar.setNavigationOnClickListener(v -> finish());

    }


    private void loadRequestsForItem(String itemId) {
        requestRef.orderByChild("itemId").equalTo(itemId)
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        requestList.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Request request = snap.getValue(Request.class);
                            if (request != null) {
                                requestList.add(request);
                            }
                        }

                        if (requestList.isEmpty()) {
                            Toast.makeText(RequestsForItemActivity.this,
                                    "No requests found for this item", Toast.LENGTH_SHORT).show();
                        }

                        requestAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(RequestsForItemActivity.this,
                                "Failed to load requests", Toast.LENGTH_SHORT).show();
                        Log.e("RequestsForItem", error.getMessage());
                    }
                });
    }
}
