package com.example.gifftlyget;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.widget.ImageView;
import android.widget.TextView;
import android.content.Intent;
import android.widget.Button;


import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;

public class UploadItemActivity4 extends AppCompatActivity {

    private ImageView itemImageView;
    private TextView itemTitle, itemDescription, itemType, itemLocation, itemDonor, itemAddress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_item4);

        itemImageView = findViewById(R.id.itemImageView);
        itemTitle = findViewById(R.id.itemTitle);
        itemDescription = findViewById(R.id.itemDescription);
        itemType = findViewById(R.id.itemType);
        itemAddress = findViewById(R.id.itemAddress);
        itemLocation = findViewById(R.id.itemLocation);
        itemDonor = findViewById(R.id.itemDonor);

        // Get the item passed from UploadItemActivity3
        Item item = (Item) getIntent().getSerializableExtra("item");
        if (item != null) {
            itemTitle.setText(item.getTitle());
            itemDescription.setText(item.getDescription());
            itemType.setText(item.getType());
            itemAddress.setText(item.getAddress());
            itemLocation.setText(String.format("%.5f, %.5f", item.getLatitude(), item.getLongitude()));
            itemDonor.setText("Donated by: " + item.getDonorId());

            if (item.getImageBase64() != null && !item.getImageBase64().isEmpty()) {
                byte[] decodedBytes = Base64.decode(item.getImageBase64(), Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                itemImageView.setImageBitmap(bitmap);
            } else {
                itemImageView.setImageResource(R.drawable.baseline_add_photo_alternate_24);
            }
        }

        Button doneButton = findViewById(R.id.doneButton);
        doneButton.setOnClickListener(v -> {
            Intent intent = new Intent(UploadItemActivity4.this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            //finish(); // Optional: close UploadItemActivity4 so user can't go back to it
        });

        MaterialToolbar toolbar = findViewById(R.id.uploadToolbar4);
        toolbar.setTitle("Gift Item");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // ✅ Force white color
        toolbar.setNavigationOnClickListener(v -> finish());

    }
}
