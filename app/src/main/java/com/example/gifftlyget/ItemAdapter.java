package com.example.gifftlyget;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button; // ✅ Add this import
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.List;



public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ItemViewHolder> {

    private final List<Item> itemList;
    private final Context context;

    private String currentUsername; // can be null

    public static final int EDIT_ITEM_REQUEST_CODE = 123;

    // Constructor for views that don't need currentUsername (like HomeActivity)
    public ItemAdapter(Context context, List<Item> itemList) {
        this.context = context;
        this.itemList = itemList;
        this.currentUsername = null;
    }

    // Constructor for views that need currentUsername (like WishlistActivity)
    public ItemAdapter(Context context, List<Item> itemList, String currentUsername) {
        this.context = context;
        this.itemList = itemList;
        this.currentUsername = currentUsername;
    }

    public static class ItemViewHolder extends RecyclerView.ViewHolder {
        ImageView itemImage;
        TextView itemTitle, itemDescription, itemType, itemLocation, itemAddress;

        ImageButton btnEditItem, viewRequestsButton, btnDeleteItem;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            itemImage = itemView.findViewById(R.id.cardItemImage);
            itemTitle = itemView.findViewById(R.id.cardItemTitle);
            itemDescription = itemView.findViewById(R.id.cardItemDescription);
            itemType = itemView.findViewById(R.id.cardItemType);
            itemAddress = itemView.findViewById(R.id.cardItemAddress);
            itemLocation = itemView.findViewById(R.id.cardItemLocation);
            viewRequestsButton = itemView.findViewById(R.id.cardViewRequestsButton); // ✅ Link button
            btnEditItem = itemView.findViewById(R.id.btnEditItem);
            btnDeleteItem = itemView.findViewById(R.id.btnDeleteItem);


        }
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_card_layout, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        Item item = itemList.get(position);

        holder.itemTitle.setText(item.getTitle());
        holder.itemDescription.setText(item.getDescription());
        holder.itemType.setText(item.getType());
        holder.itemAddress.setText(item.getAddress());
        holder.itemLocation.setText(String.format("Location: %.4f, %.4f", item.getLatitude(), item.getLongitude()));

        if (item.getImageBase64() != null && !item.getImageBase64().isEmpty()) {
            byte[] decodedBytes = Base64.decode(item.getImageBase64(), Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
            holder.itemImage.setImageBitmap(bitmap);
        } else {
            holder.itemImage.setImageResource(R.drawable.baseline_add_photo_alternate_24);
        }

        // ✅ Handle View Requests button click
        holder.viewRequestsButton.setOnClickListener(v -> {
            Intent intent = new Intent(context, RequestsForItemActivity.class);
            intent.putExtra("itemId", item.getItemId()); // Make sure itemId is set in Firebase
            context.startActivity(intent);
        });

        // Set tooltip for view request button (✅ Place here)
        ViewCompat.setTooltipText(holder.viewRequestsButton, "View Request");


        holder.btnEditItem.setOnClickListener(v -> {
            Log.d("ItemAdapter", "Edit button clicked for item: " + item.getTitle());
            Log.d("ItemAdapter", "Sending itemId: " + item.getItemId());

            if (item.getItemId() == null) {
                Log.e("ItemAdapter", "itemId is null! Cannot edit item.");
                Toast.makeText(context, "Cannot edit item. itemId is missing.", Toast.LENGTH_SHORT).show();
                return;
            }
            AppCompatActivity activity = (AppCompatActivity) context;
            Intent intent = new Intent(context, EditItemActivity.class);
            intent.putExtra("itemId", item.getItemId());
            intent.putExtra("item", item); // Item must implement Serializable
            activity.startActivityForResult(intent, 123); // any request code
        });
        // Set tooltip for edit item button (✅ Place here)
        ViewCompat.setTooltipText(holder.btnEditItem, "Edit Item");


        holder.btnDeleteItem.setOnClickListener(v -> {
            if (position < 0 || position >= itemList.size()) return;

            new AlertDialog.Builder(v.getContext())
                    .setTitle("Remove Item")
                    .setMessage("Are you sure you want to remove this item from advertisement?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        String itemId = item.getItemId();
                        if (itemId != null) {
                            // 1. Remove the item from Firebase "items"
                            DatabaseReference itemRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                                    .getReference("items").child(itemId);

                            itemRef.removeValue()
                                    .addOnSuccessListener(aVoid -> {
                                        // 2. Remove all requests related to this item
                                        DatabaseReference requestsRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                                                .getReference("requests");

                                        requestsRef.orderByChild("itemId").equalTo(itemId)
                                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                                    @Override
                                                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                                                        for (DataSnapshot requestSnap : snapshot.getChildren()) {
                                                            requestSnap.getRef().removeValue(); // delete each request
                                                        }
                                                        Toast.makeText(v.getContext(), "Item and related requests removed", Toast.LENGTH_SHORT).show();
                                                    }

                                                    @Override
                                                    public void onCancelled(@NonNull DatabaseError error) {
                                                        Toast.makeText(v.getContext(), "Failed to delete requests: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                                                    }
                                                });

                                        // 3. Remove from adapter list and update RecyclerView
                                        //itemList.remove(position);
                                        //notifyItemRemoved(position);
                                       // notifyItemRangeChanged(position, itemList.size());
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(context, "Failed to delete item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    });
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        // Set tooltip for delete item button (✅ Place here)
        ViewCompat.setTooltipText(holder.btnDeleteItem, "Delete Item");

    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }
}
