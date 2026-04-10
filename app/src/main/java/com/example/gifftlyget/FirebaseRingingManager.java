package com.example.gifftlyget;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
public class FirebaseRingingManager {

    //private static final String BASE_URL = "https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app";

    public static DatabaseReference getVideoCallRef(String caller, String receiver) {
        String callId = caller + "_" + receiver;
        return FirebaseDatabase.getInstance("https://gifftlyget-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("videoCalls")
                .child(callId);
    }

    public static void sendCallRequest(String caller, String receiver) {
        DatabaseReference ref = getVideoCallRef(caller, receiver);
        ref.setValue(new VideoCallRequest(caller, receiver, "ringing"));
    }

    public static void endCall(String caller, String receiver) {
        DatabaseReference ref = getVideoCallRef(caller, receiver);
        ref.removeValue();
    }

    public static class VideoCallRequest {
        public String caller;
        public String receiver;
        public String status;

        public VideoCallRequest() {} // Required by Firebase

        public VideoCallRequest(String caller, String receiver, String status) {
            this.caller = caller;
            this.receiver = receiver;
            this.status = status;
        }
    }

}
