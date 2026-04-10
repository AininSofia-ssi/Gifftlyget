package com.example.gifftlyget;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.common.api.Status;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.widget.AutocompleteSupportFragment;
import com.google.android.libraries.places.widget.listener.PlaceSelectionListener;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Arrays;

public class UploadItemActivity3 extends AppCompatActivity implements OnMapReadyCallback {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    private GoogleMap mMap;
    private LatLng selectedLatLng;
    private Button nextButton;

    private Item item;
    private DatabaseReference databaseReference;
    private String currentUsername;
    private FusedLocationProviderClient fusedLocationClient;

    private GoogleMap googleMap;
    private Marker marker;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_item3);

        currentUsername = getIntent().getStringExtra("username");
        item = (Item) getIntent().getSerializableExtra("item");
        item.setDonorId(currentUsername);

        nextButton = findViewById(R.id.next1Button);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        databaseReference = FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("items");

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        nextButton.setOnClickListener(v -> {
            if (selectedLatLng == null) {
                Toast.makeText(this, "Please select a pickup location on the map", Toast.LENGTH_SHORT).show();
                return;
            }

            item.setLatitude(selectedLatLng.latitude);
            item.setLongitude(selectedLatLng.longitude);

            String itemId = databaseReference.push().getKey();
            if (itemId != null) {

                item.setItemId(itemId); // 🔹 Add itemId into the Item object before saving

                databaseReference.child(itemId).setValue(item)
                        .addOnSuccessListener(unused -> {
                            Toast.makeText(this, "Item uploaded successfully!", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(this, UploadItemActivity4.class);
                            intent.putExtra("item", item); // pass the item object
                            startActivity(intent);

                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });

        Places.initialize(getApplicationContext(), "AIzaSyByLJP4mNBdo8yTMGZN33DbIDNakaN6vFU"); // replace with your actual Google API key

        AutocompleteSupportFragment autocompleteFragment = (AutocompleteSupportFragment)
                getSupportFragmentManager().findFragmentById(R.id.autocomplete_fragment);

        autocompleteFragment.setPlaceFields(Arrays.asList(Place.Field.ID, Place.Field.NAME, Place.Field.LAT_LNG, Place.Field.ADDRESS));

        autocompleteFragment.setOnPlaceSelectedListener(new PlaceSelectionListener() {
            @Override
            public void onPlaceSelected(@NonNull Place place) {
                // Save address and coordinates
                String address = place.getAddress();
                LatLng searchedLatLng = place.getLatLng();

                // Move map pin to the searched location
                if (googleMap != null && searchedLatLng != null) {
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(searchedLatLng, 15));
                    marker.setPosition(searchedLatLng); // assuming marker is defined globally
                }

                // Save values to your Item object or SharedPreferences to pass later
                item.setAddress(address);
                item.setLatitude(searchedLatLng.latitude);
                item.setLongitude(searchedLatLng.longitude);
            }

            @Override
            public void onError(@NonNull Status status) {
                Toast.makeText(UploadItemActivity3.this, "Error: " + status.getStatusMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        MaterialToolbar toolbar = findViewById(R.id.uploadToolbar3);
        toolbar.setTitle("Gift Item");
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white)); // ✅ Force white color
        toolbar.setNavigationOnClickListener(v -> finish());

    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableLocationFeatures();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }

        mMap.setOnMapClickListener(latLng -> {
            mMap.clear();
            mMap.addMarker(new MarkerOptions().position(latLng).title("Pickup Location"));
            selectedLatLng = latLng;
        });
    }

    private void enableLocationFeatures() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        mMap.setMyLocationEnabled(true);

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());
                selectedLatLng = userLocation;
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 15f));
                mMap.addMarker(new MarkerOptions().position(userLocation).title("Your Location"));
            } else {
                fallbackToDefaultLocation();
            }
        });
    }

    private void fallbackToDefaultLocation() {
        LatLng defaultLocation = new LatLng(3.1390, 101.6869); // Kuala Lumpur
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLocation, 12f));
        mMap.addMarker(new MarkerOptions().position(defaultLocation).title("Default Location"));
        selectedLatLng = defaultLocation;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            enableLocationFeatures();
        } else {
            Toast.makeText(this, "Location permission is required to use the map", Toast.LENGTH_SHORT).show();
            fallbackToDefaultLocation();
        }
    }
}
