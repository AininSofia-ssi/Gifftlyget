package com.example.gifftlyget;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class ReportItemActivity extends AppCompatActivity {

    private Spinner reasonSpinner;
    private EditText descriptionEditText;
    private String itemId, itemTitle, itemOwner, currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_item);

        reasonSpinner = findViewById(R.id.reportReasonSpinner);
        descriptionEditText = findViewById(R.id.reportDescriptionEditText);
        Button submitBtn = findViewById(R.id.submitReportButton);

        // Spinner values
        String[] reasons = {"Prohibited Item", "Potential Scam Item", "Offensive Item", "Other"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, reasons);
        reasonSpinner.setAdapter(adapter);

        // Get data from intent
        itemId = getIntent().getStringExtra("itemId");
        itemTitle = getIntent().getStringExtra("itemTitle");
        itemOwner = getIntent().getStringExtra("itemOwner");
        currentUser = getIntent().getStringExtra("currentUser");

        submitBtn.setOnClickListener(v -> {
            String reason = reasonSpinner.getSelectedItem().toString();
            String description = descriptionEditText.getText().toString().trim();

            String reportId = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app").getReference("reports").push().getKey();

            if (reportId != null) {
                Map<String, Object> reportData = new HashMap<>();
                reportData.put("reportId", reportId);
                reportData.put("reportedBy", currentUser);
                reportData.put("itemId", itemId);
                reportData.put("itemTitle", itemTitle);
                reportData.put("itemOwner", itemOwner);
                reportData.put("reason", reason);
                reportData.put("description", description);
                reportData.put("timestamp", System.currentTimeMillis());

                FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                        .getReference("reports")
                        .child(reportId)
                        .setValue(reportData)
                        .addOnSuccessListener(aVoid -> {
                            showReportConfirmationDialog(reason, description);
                        })

                        .addOnFailureListener(e -> {
                            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
            }
        });

        MaterialToolbar toolbar = findViewById(R.id.reportToolbar);
        toolbar.setTitle("Explore Items");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // Force white color
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void showReportConfirmationDialog(String reason, String description) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_report_submitted, null);
        builder.setView(dialogView);
        builder.setCancelable(false);  // prevent dismiss on tap outside

        AlertDialog dialog = builder.create();

        TextView reportDetailsText = dialogView.findViewById(R.id.reportDetailsText);
        Button doneButton = dialogView.findViewById(R.id.doneButton);

        String summary = "Reason: " + reason + "\n\nDescription: " + (description.isEmpty() ? "No details provided." : description);
        reportDetailsText.setText(summary);

        doneButton.setOnClickListener(v -> {
            dialog.dismiss();
            Intent intent = new Intent(ReportItemActivity.this, ExploreItemsActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish(); // finish report screen
        });

        dialog.show();
    }


}
