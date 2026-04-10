package com.example.gifftlyget;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import java.util.Random;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;


public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.RequestViewHolder> {

    private Context context;
    private List<Request> requestList;
    private String currentUsername;


    public RequestAdapter(Context context, List<Request> requestList, String currentUsername) {
        this.context = context;
        this.requestList = requestList;
        this.currentUsername = currentUsername;
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_request_card, parent, false);
        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RequestViewHolder holder, int position) {
        Request request = requestList.get(position);

        holder.receiverUsername.setText("Recipient: " + request.getReceiverId());
        holder.requestStatus.setText("Status: " + request.getStatus());

        // Show pickup date if exists
        holder.pickupDate.setText(
                request.getPickupDateTime() != null && !request.getPickupDateTime().isEmpty()
                        ? "Pickup: " + request.getPickupDateTime()
                        : "Not Set"
        );

        // Approve and Pickup visibility toggle
        // Always show approveButton unless status is "Done"
        holder.approveButton.setVisibility(View.VISIBLE);
        holder.setPickupDateButton.setVisibility(View.GONE); // default

        String status = request.getStatus();

        if ("Approved".equalsIgnoreCase(status)) {
            holder.setPickupDateButton.setVisibility(View.VISIBLE);
            holder.approveButton.setEnabled(true); // allow updating to "Done"
        } else if ("Done".equalsIgnoreCase(status)) {
            holder.approveButton.setEnabled(false); // disable after completed
            holder.approveButton.setText("Status Completed");
        } else {
            holder.approveButton.setEnabled(true);
        }

        // Approve request
        if ("Done".equalsIgnoreCase(status)) {
            holder.approveButton.setText("Status Completed");
        } else {
            holder.approveButton.setText("Change Status");
        }

        holder.approveButton.setOnClickListener(v -> {
            PopupMenu popupMenu = new PopupMenu(context, holder.approveButton);
            popupMenu.getMenu().add("Pending");
            popupMenu.getMenu().add("Approved");
            popupMenu.getMenu().add("Done");

            popupMenu.setOnMenuItemClickListener(menuItem -> {
                String newStatus = menuItem.getTitle().toString();
                int adapterPosition = holder.getAdapterPosition(); // Always use fresh position

                if (adapterPosition == RecyclerView.NO_POSITION) return false;

                if ("Approved".equalsIgnoreCase(newStatus)) {
                    // Allow only one Approved per item
                    FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                            .getReference("requests")
                            .orderByChild("itemId")
                            .equalTo(request.getItemId())
                            .addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot snapshot) {
                                    boolean alreadyApproved = false;

                                    for (DataSnapshot snap : snapshot.getChildren()) {
                                        Request other = snap.getValue(Request.class);
                                        if (other != null && "Approved".equalsIgnoreCase(other.getStatus())
                                                && !other.getRequestId().equals(request.getRequestId())) {
                                            alreadyApproved = true;
                                            break;
                                        }
                                    }

                                    if (alreadyApproved) {
                                        Toast.makeText(context, "Only one recipient can be approved per item.", Toast.LENGTH_SHORT).show();
                                    } else {
                                        updateRequestStatus(request, newStatus, adapterPosition);
                                    }
                                }

                                @Override
                                public void onCancelled(@NonNull DatabaseError error) {
                                    Toast.makeText(context, "Error checking approvals", Toast.LENGTH_SHORT).show();
                                }
                            });
                } else if ("Done".equalsIgnoreCase(newStatus)) {
                    if ("Approved".equalsIgnoreCase(request.getStatus())) {
                        updateRequestStatus(request, newStatus, adapterPosition);
                    } else {
                        Toast.makeText(context, "You can only mark Approved requests as Done", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    // Just update to Pending or anything else
                    updateRequestStatus(request, newStatus, adapterPosition);
                }

                return true;
            });


            popupMenu.show();
        });



        // Message Recipient
        // Message Recipient
        holder.messageRecipientButton.setOnClickListener(v -> {
            if (currentUsername == null || request.getReceiverId() == null) {
                Toast.makeText(context, "Cannot open chat. Missing user info.", Toast.LENGTH_LONG).show();
                return;
            }

            // Debug log (optional for development)
            android.util.Log.d("RequestAdapter", "Opening chat: currentUser=" + currentUsername + ", otherUser=" + request.getReceiverId());

            Intent intent = new Intent(context, ChatActivity.class);
            intent.putExtra("currentUser", currentUsername);
            intent.putExtra("otherUser", request.getReceiverId());
            context.startActivity(intent);
        });


        // Set Pickup Date
        holder.setPickupDateButton.setOnClickListener(v -> {
            if ("Approved".equalsIgnoreCase(request.getStatus())) {
                showDateTimePicker(request, holder.getAdapterPosition());
            } else {
                Toast.makeText(context, "You must approve this request first.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    public static class RequestViewHolder extends RecyclerView.ViewHolder {
        TextView receiverUsername, requestStatus, pickupDate;
        Button approveButton;

        ImageButton messageRecipientButton, setPickupDateButton;

        public RequestViewHolder(@NonNull View itemView) {
            super(itemView);
            receiverUsername = itemView.findViewById(R.id.receiverUsername);
            requestStatus = itemView.findViewById(R.id.requestStatus);
            pickupDate = itemView.findViewById(R.id.pickupDateTextView);
            approveButton = itemView.findViewById(R.id.approveButton);
            setPickupDateButton = itemView.findViewById(R.id.setPickupDateButton);
            messageRecipientButton = itemView.findViewById(R.id.messageRecipientButton);
        }
    }

    private void showDateTimePicker(Request request, int position) {
        Calendar calendar = Calendar.getInstance();

        new DatePickerDialog(context, (view, year, month, day) -> {
            new TimePickerDialog(context, (view1, hourOfDay, minute) -> {
                calendar.set(year, month, day, hourOfDay, minute);

                String formatted = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                        .format(calendar.getTime());

                // Update local model
                request.setPickupDateTime(formatted);
                notifyItemChanged(position);

                // Update Firebase
                FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                        .getReference("requests")
                        .child(request.getRequestId())
                        .child("pickupDateTime")
                        .setValue(formatted)
                        .addOnSuccessListener(aVoid ->
                                Toast.makeText(context, "Pickup date saved", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e ->
                                Toast.makeText(context, "Failed to save pickup date", Toast.LENGTH_SHORT).show());

            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void deleteItemAndRequests(String itemId) {
        // Delete item from Firebase
        FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("items")
                .child(itemId)
                .removeValue()
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(context, "Item deleted", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Failed to delete item", Toast.LENGTH_SHORT).show());

        // Delete all requests related to this item
        FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("requests")
                .orderByChild("itemId")
                .equalTo(itemId)
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            snap.getRef().removeValue();
                        }
                        Toast.makeText(context, "All related requests deleted", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(context, "Failed to delete requests", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateRequestStatus(Request request, String newStatus, int position) {
        FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("requests")
                .child(request.getRequestId())
                .child("status")
                .setValue(newStatus)
                .addOnSuccessListener(aVoid -> {
                    request.setStatus(newStatus);
                    notifyItemChanged(position);
                    Toast.makeText(context, "Status updated to " + newStatus, Toast.LENGTH_SHORT).show();

                    // If status is Done, delete item and related requests
                    if ("Done".equalsIgnoreCase(newStatus)) {
                        deleteItemAndRequests(request.getItemId());
                    }

// Show local notification
                    NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "notif_channel")
                            .setSmallIcon(R.drawable.baseline_notification)
                            .setContentTitle("Request Status Updated")
                            .setContentText("Status changed to: " + newStatus)
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setAutoCancel(true);

                    NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                                    == PackageManager.PERMISSION_GRANTED) {
                        manager.notify(new Random().nextInt(), builder.build());
                    } else {
                        Toast.makeText(context, "Please enable notification permissions", Toast.LENGTH_SHORT).show();
                    }

// ✅ Send only ONE proper notification with item title
                    if ("Approved".equalsIgnoreCase(newStatus) || "Done".equalsIgnoreCase(newStatus)) {
                        saveNotification(request.getReceiverId(), request.getItemId(), newStatus);
                    }

                })
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Failed to update status", Toast.LENGTH_SHORT).show());
    }

    private void saveNotification(String toUser, String itemId, String statusTitle) {
        DatabaseReference itemRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("items").child(itemId);

        itemRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String itemTitle = snapshot.child("title").getValue(String.class);
                if (itemTitle == null) itemTitle = "[Unknown Item]";

                String timestamp = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
                String finalMessage = "Your request for \"" + itemTitle + "\" is now " + statusTitle;

                NotificationModel model = new NotificationModel(
                        "Request " + statusTitle,
                        finalMessage,
                        timestamp,
                        false
                );

                String notifId = FirebaseDatabase.getInstance().getReference()
                        .child("notifications").child(toUser).push().getKey();

                FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                        .getReference("notifications")
                        .child(toUser)
                        .child(notifId)
                        .setValue(model);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("Notification", "Failed to fetch item title", error.toException());
            }
        });
    }



}