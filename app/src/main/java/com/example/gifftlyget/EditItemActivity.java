package com.example.gifftlyget;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class EditItemActivity extends AppCompatActivity {

    private EditText editTitle, editDescription;
    private Spinner spinnerType;
    private ImageView imageView;
    private Button btnSave;

    private Item currentItem;
    private DatabaseReference itemRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_item);

        editTitle = findViewById(R.id.editTitle);
        editDescription = findViewById(R.id.editDescription);
        spinnerType = findViewById(R.id.spinnerType);
        imageView = findViewById(R.id.imageView);
        btnSave = findViewById(R.id.btnSave);

        // ✅ Only rely on Serializable Item
        currentItem = (Item) getIntent().getSerializableExtra("item");

        if (currentItem == null || currentItem.getItemId() == null) {
            Toast.makeText(this, "Failed to load item details", Toast.LENGTH_SHORT).show();
            finish(); // prevent crash
            return;
        }

        Log.d("EditItem", "✅ Loaded item: " + currentItem.getTitle());
        Log.d("EditItem", "✅ Item ID: " + currentItem.getItemId());

        // ✅ Prefill form with existing data
        editTitle.setText(currentItem.getTitle());
        editDescription.setText(currentItem.getDescription());

        // Spinner selection (optional)
        String[] itemTypes = getResources().getStringArray(R.array.item_types); // example: in strings.xml
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, itemTypes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(adapter);
        if (currentItem.getType() != null) {
            int position = adapter.getPosition(currentItem.getType());
            if (position >= 0) spinnerType.setSelection(position);
        }

        if (currentItem.getImageBase64() != null) {
            byte[] decoded = Base64.decode(currentItem.getImageBase64(), Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
            imageView.setImageBitmap(bitmap);
        }

        btnSave.setOnClickListener(v -> saveUpdatedItem());

        MaterialToolbar toolbar = findViewById(R.id.editItemToolbar);
        toolbar.setTitle("Edit Advertisement");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // Force white color
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void saveUpdatedItem() {
        String updatedTitle = editTitle.getText().toString().trim();
        String updatedDesc = editDescription.getText().toString().trim();
        String updatedType = spinnerType.getSelectedItem().toString();

        // ✅ Update item in "items" node
        itemRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("items")
                .child(currentItem.getItemId());

        itemRef.child("title").setValue(updatedTitle);
        itemRef.child("description").setValue(updatedDesc);
        itemRef.child("type").setValue(updatedType);

        // ✅ Also update any request referencing this item
        DatabaseReference requestRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("requests");

        requestRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    for (DataSnapshot requestSnapshot : userSnapshot.getChildren()) {
                        Request request = requestSnapshot.getValue(Request.class);
                        if (request != null && request.getItemId() != null && request.getItemId().equals(currentItem.getItemId())) {
                            requestSnapshot.getRef().child("title").setValue(updatedTitle);
                            requestSnapshot.getRef().child("description").setValue(updatedDesc);
                            requestSnapshot.getRef().child("type").setValue(updatedType);
                        }
                    }
                }

                // ✅ Only navigate back after all updates
                Toast.makeText(EditItemActivity.this, "Item updated!", Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(EditItemActivity.this, HomeActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish(); // optional, but safe to close this activity
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("EditItem", "Failed to update linked requests: " + error.getMessage());
                Toast.makeText(EditItemActivity.this, "Failed to update requests", Toast.LENGTH_SHORT).show();
            }
        });
    }
}