package com.example.gifftlyget;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import com.example.gifftlyget.Request;

import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;


public class ExploreItemsActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private LatLng currentLocation;
    private String currentUsername;
    private DatabaseReference itemRef, requestRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_explore_items);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        currentUsername = sharedPreferences.getString("username", null);

        itemRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app").getReference("items");
        requestRef = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app").getReference("requests");

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        MaterialToolbar toolbar = findViewById(R.id.exploreToolbar);
        toolbar.setTitle("Explore Items");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // Force white color
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            enableUserLocation();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    private void enableUserLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
            return;
        }

        mMap.setMyLocationEnabled(true);

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                currentLocation = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 15f));
                loadNearbyItems();
            } else {
                Toast.makeText(this, "Unable to get current location", Toast.LENGTH_SHORT).show();
            }
        });

    }

    private void loadNearbyItems() {
        Log.d("ExploreDebug", "Starting loadNearbyItems()");

        itemRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Log.d("ExploreDebug", "Firebase data snapshot received: " + snapshot.getChildrenCount());

                for (DataSnapshot snap : snapshot.getChildren()) {
                    Item item = snap.getValue(Item.class);

                    if (item != null) {
                        item.setItemId(snap.getKey()); // Ensure itemId is available

                        if (item.getDonorId() != null && currentUsername != null) {
                            if (!item.getDonorId().equals(currentUsername)) {
                                LatLng itemLocation = new LatLng(item.getLatitude(), item.getLongitude());

                                // Log item and distance calculation
                                Log.d("DistanceCheck", "Checking item: " + item.getTitle() +
                                        ", Lat: " + item.getLatitude() + ", Lng: " + item.getLongitude());

                                double distance = calculateDistance(currentLocation, itemLocation);
                                Log.d("DistanceCheck", "Distance to " + item.getTitle() + ": " + distance + " km");

                                if (distance <= 5.0) {
                                    Marker marker = mMap.addMarker(new MarkerOptions()
                                            .position(itemLocation)
                                            .title(item.getTitle())
                                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ROSE)));

                                    marker.setTag(item);
                                    Log.d("ExploreDebug", "Marker added for item: " + item.getTitle());
                                } else {
                                    Log.d("ExploreDebug", "Item too far: " + item.getTitle() + " (" + distance + " km)");
                                }
                            } else {
                                Log.d("ExploreDebug", "Skipping own item: " + item.getTitle());
                            }
                        } else {
                            Log.w("ExploreDebug", "Item missing donorId or currentUsername is null");
                        }
                    } else {
                        Log.w("ExploreDebug", "Null item object encountered in snapshot");
                    }
                }

                mMap.setOnMarkerClickListener(marker -> {
                    Item selectedItem = (Item) marker.getTag();
                    if (selectedItem != null) {
                        Log.d("ExploreDebug", "Marker clicked: " + selectedItem.getTitle());
                        showBottomSheetDialog(selectedItem);
                    }
                    return true;
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ExploreDebug", "Firebase onCancelled: " + error.getMessage());
                Toast.makeText(ExploreItemsActivity.this, "Failed to load items", Toast.LENGTH_SHORT).show();
            }
        });
    }



    private double calculateDistance(LatLng start, LatLng end) {
        double lat1 = start.latitude;
        double lon1 = start.longitude;
        double lat2 = end.latitude;
        double lon2 = end.longitude;

        final int R = 6371; // Radius of the Earth in km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private void showBottomSheetDialog(Item item) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.item_bottom_sheet, null);

        ImageView image = view.findViewById(R.id.sheetItemImage);
        TextView title = view.findViewById(R.id.sheetItemTitle);
        TextView desc = view.findViewById(R.id.sheetItemDescription);
        TextView type = view.findViewById(R.id.sheetItemType);
        TextView location = view.findViewById(R.id.sheetItemLocation);
        Button requestBtn = view.findViewById(R.id.sheetRequestButton);

        Button directionsBtn = view.findViewById(R.id.directionsButton); // 👈 Make sure this line exists


        title.setText(item.getTitle());
        desc.setText(item.getDescription());
        type.setText("Type: " + item.getType());
        location.setText(String.format("Location: %.4f, %.4f", item.getLatitude(), item.getLongitude()));

        if (item.getImageBase64() != null && !item.getImageBase64().isEmpty()) {
            byte[] decodedBytes = Base64.decode(item.getImageBase64(), Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
            image.setImageBitmap(bitmap);
        }

        requestBtn.setOnClickListener(v -> {
            requestRef.orderByChild("receiverId").equalTo(currentUsername)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            boolean alreadyRequested = false;
                            for (DataSnapshot snap : snapshot.getChildren()) {
                                Request existing = snap.getValue(Request.class);
                                if (existing != null && item.getItemId().equals(existing.getItemId())) {
                                    alreadyRequested = true;
                                    break;
                                }
                            }
                            if (alreadyRequested) {
                                requestBtn.setText("Requested");
                                requestBtn.setEnabled(false);
                                requestBtn.setBackgroundColor(Color.GRAY);
                            } else {
                                String requestId = requestRef.push().getKey();
                                if (requestId != null) {
                                    Request request = new Request(
                                            requestId,
                                            currentUsername,
                                            item.getItemId(),
                                            "Pending", // Default status
                                            ""         // No pickup date
                                    );

                                    requestRef.child(requestId).setValue(request)
                                            .addOnSuccessListener(aVoid -> {
                                                Toast.makeText(view.getContext(), "Item requested successfully", Toast.LENGTH_SHORT).show();
                                                requestBtn.setText("Requested");
                                                requestBtn.setEnabled(false);
                                                requestBtn.setBackgroundColor(Color.GRAY);
                                                dialog.dismiss();

                                                // ✅ Save notification for the donor
                                                String donorId = item.getDonorId(); // donor's username
                                                String notificationId = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                                                        .getReference("notifications")
                                                        .child(donorId)
                                                        .push()
                                                        .getKey();

                                                if (notificationId != null) {
                                                    Map<String, Object> notifData = new HashMap<>();
                                                    notifData.put("title", "Your item was requested");
                                                    notifData.put("message", currentUsername + " requested your item: " + item.getTitle());
                                                    notifData.put("timestamp", new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date()));
                                                    notifData.put("from", currentUsername);
                                                    notifData.put("itemId", item.getItemId());
                                                    notifData.put("read", false); //PIA TAMBAH

                                                    FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                                                            .getReference("notifications")
                                                            .child(donorId)
                                                            .child(notificationId)
                                                            .setValue(notifData);
                                                }

                                            })
                                            .addOnFailureListener(e ->
                                                    Toast.makeText(view.getContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                                            );
                                }
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Toast.makeText(view.getContext(), "Error checking request", Toast.LENGTH_SHORT).show();
                        }
                    });
        });





        dialog.setContentView(view);
        dialog.show();

        Button reportBtn = view.findViewById(R.id.sheetReportButton);
        reportBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReportItemActivity.class);
            intent.putExtra("itemId", item.getItemId());
            intent.putExtra("itemTitle", item.getTitle());
            intent.putExtra("itemOwner", item.getDonorId());  // If you store username of donor
            intent.putExtra("currentUser", currentUsername);
            startActivity(intent);
            dialog.dismiss(); // dismiss the bottom sheet
        });


        directionsBtn.setOnClickListener(v -> {
            String uri = "http://maps.google.com/maps?daddr=" + item.getLatitude() + "," + item.getLongitude();
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            intent.setPackage("com.google.android.apps.maps");
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            } else {
                Toast.makeText(view.getContext(), "Google Maps not found", Toast.LENGTH_SHORT).show();
            }
        });

        TextView addressView = view.findViewById(R.id.sheetItemAddress);

        if (item.getAddress() != null && !item.getAddress().isEmpty()) {
            addressView.setText("Pickup Address: " + item.getAddress());
        } else {
            addressView.setText("Address not available");
        }


    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            enableUserLocation();
        } else {
            Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
        }
    }
}
