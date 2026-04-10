package com.example.gifftlyget;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;

public class UploadItemActivity2 extends AppCompatActivity {

    private EditText itemDescriptionEditText;
    private Spinner itemTypeSpinner;
    private Button nextButton;

    private Item item;  // Item object received from step 1

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_item2);

        // Initialize views
        itemDescriptionEditText = findViewById(R.id.itemDescription);
        itemTypeSpinner = findViewById(R.id.itemTypeSpinner);
        nextButton = findViewById(R.id.next1Button);

        // Setup spinner options
        String[] itemTypes = {"Electronics", "Clothing", "Books", "Furniture", "Others"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, itemTypes);
        itemTypeSpinner.setAdapter(adapter);

        // Get the item object from previous activity
        item = (Item) getIntent().getSerializableExtra("item");

        // Next button logic
        nextButton.setOnClickListener(v -> {
            String description = itemDescriptionEditText.getText().toString().trim();
            String itemType = itemTypeSpinner.getSelectedItem().toString();

            if (description.isEmpty()) {
                Toast.makeText(this, "Please enter a description", Toast.LENGTH_SHORT).show();
                return;
            }

            // Update the existing item object
            item.setDescription(description);
            item.setType(itemType);
            String username = getIntent().getStringExtra("username");

            // Pass the updated item object to the next activity
            Intent intent = new Intent(UploadItemActivity2.this, UploadItemActivity3.class);
            intent.putExtra("username", username);
            intent.putExtra("item", item);
            startActivity(intent);
        });
        MaterialToolbar toolbar = findViewById(R.id.uploadToolbar2);
        toolbar.setTitle("Gift Item");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); //  Force white color
        toolbar.setNavigationOnClickListener(v -> finish());


    }
}
