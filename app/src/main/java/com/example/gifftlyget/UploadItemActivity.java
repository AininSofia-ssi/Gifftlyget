package com.example.gifftlyget;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class UploadItemActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;

    private ImageView itemImageView;
    private Button selectImageButton, next1Button;
    private EditText itemTitleEditText;

    private Uri selectedImageUri;
    private String encodedImage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_item);

        itemImageView = findViewById(R.id.itemImageView);
        next1Button = findViewById(R.id.next1Button);
        itemTitleEditText = findViewById(R.id.itemTitle);

        itemImageView.setOnClickListener(v -> openImagePicker());

        next1Button.setOnClickListener(v -> {
            String title = itemTitleEditText.getText().toString().trim();

            if (title.isEmpty() || encodedImage == null) {
                Toast.makeText(this, "Please select an image and enter a title", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create item object to pass to next activity
            Item item = new Item();
            item.setTitle(title);
            item.setImageBase64(encodedImage);
            String username = getIntent().getStringExtra("username");


            Intent intent = new Intent(UploadItemActivity.this, UploadItemActivity2.class);
            intent.putExtra("item", item); // item must be Serializable
            intent.putExtra("username", username);
            startActivity(intent);


        });

        MaterialToolbar toolbar = findViewById(R.id.uploadToolbar);
        toolbar.setTitle("Gift Item");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // Force white color
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            selectedImageUri = data.getData();
            itemImageView.setImageURI(selectedImageUri);

            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), selectedImageUri);
                encodedImage = encodeImage(bitmap);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private String encodeImage(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos);
        byte[] imageBytes = baos.toByteArray();
        return Base64.encodeToString(imageBytes, Base64.DEFAULT);
    }
}
