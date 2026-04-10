package com.example.gifftlyget;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class WishlistAdapter extends RecyclerView.Adapter<WishlistAdapter.WishlistViewHolder> {

    private Context context;
    private List<Item> wishlistItems;
    private List<String> requestStatuses;
    private String currentUsername;

    private List<Request> requestList;

    public WishlistAdapter(Context context, List<Item> wishlistItems, List<Request> requestList, String currentUsername) {
        this.context = context;
        this.wishlistItems = wishlistItems;
        this.requestList = requestList;
        this.currentUsername = currentUsername;
    }

    @NonNull
    @Override
    public WishlistViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_card_layout2, parent, false);
        return new WishlistViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WishlistViewHolder holder, int position) {
        Item item = wishlistItems.get(position);
        Request request = requestList.get(position); // ✅ Get full request object
        String status = request.getStatus();

        holder.title.setText(item.getTitle());
        holder.description.setText(item.getDescription());
        holder.type.setText(item.getType());
        holder.address.setText(item.getAddress());
        holder.location.setText(item.getLatitude() + ", " + item.getLongitude());
        holder.donor.setText("Donated by: " + item.getDonorId());
        holder.status.setText("Status: " + status);

        if (item.getImageBase64() != null && !item.getImageBase64().isEmpty()) {
            byte[] imageBytes = Base64.decode(item.getImageBase64(), Base64.DEFAULT);
            Bitmap decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
            holder.image.setImageBitmap(decodedImage);
        }

        // ✅ Contact Donor
        holder.contactDonorButton.setOnClickListener(v -> {
            Intent intent = new Intent(context, ChatActivity.class);
            intent.putExtra("currentUser", currentUsername);
            intent.putExtra("otherUser", item.getDonorId());
            context.startActivity(intent);
        });

        // Set tooltip for contact button (✅ Place here)
        ViewCompat.setTooltipText(holder.contactDonorButton, "Contact Donor");

        holder.directionsButton.setOnClickListener(v -> {
            double lat = item.getLatitude();
            double lng = item.getLongitude();
            String uri = "http://maps.google.com/maps?daddr=" + lat + "," + lng;

            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            intent.setPackage("com.google.android.apps.maps");

            if (intent.resolveActivity(context.getPackageManager()) != null) {
                context.startActivity(intent);
            } else {
                Toast.makeText(context, "Google Maps not found", Toast.LENGTH_SHORT).show();
            }
        });

        // Set tooltip for contact button (✅ Place here)
        ViewCompat.setTooltipText(holder.directionsButton, "Get Direction");


        // ✅ Remove Request Button
        holder.removeRequestButton.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Remove Request")
                    .setMessage("Are you sure you want to remove this request?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        String requestId = request.getRequestId();
                        if (requestId != null) {
                            DatabaseReference requestRef = FirebaseDatabase
                                    .getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                                    .getReference("requests")
                                    .child(requestId);

                            requestRef.removeValue()
                                    .addOnSuccessListener(unused -> {
                                        Toast.makeText(context, "Request removed", Toast.LENGTH_SHORT).show();
                                        wishlistItems.remove(position);
                                        requestList.remove(position);
                                        notifyItemRemoved(position);
                                    })
                                    .addOnFailureListener(e ->
                                            Toast.makeText(context, "Failed to remove request", Toast.LENGTH_SHORT).show());
                        }
                    })
                    .setNegativeButton("No", null)
                    .show();
        });
        // Set tooltip for contact button (✅ Place here)
        ViewCompat.setTooltipText(holder.removeRequestButton, "Cancel Request");
    }


    @Override
    public int getItemCount() {
        return wishlistItems.size();
    }

    public static class WishlistViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView title, description, type, location, donor, status, address;
        ImageButton contactDonorButton,directionsButton, removeRequestButton;

        public WishlistViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.cardItemImage);
            title = itemView.findViewById(R.id.cardItemTitle);
            description = itemView.findViewById(R.id.cardItemDescription);
            type = itemView.findViewById(R.id.cardItemType);
            address = itemView.findViewById(R.id.cardItemAddress);
            location = itemView.findViewById(R.id.cardItemLocation);
            donor = itemView.findViewById(R.id.itemDonor);
            status = new TextView(itemView.getContext()); // You can make this a real TextView in your layout
            contactDonorButton = itemView.findViewById(R.id.cardContactDonorButton);
            directionsButton = itemView.findViewById(R.id.cardDirectionsButton);
            removeRequestButton = itemView.findViewById(R.id.cardRemoveRequestButton);

            // Optional: add status below donor
            ((ViewGroup) donor.getParent()).addView(status);
        }
    }
}
