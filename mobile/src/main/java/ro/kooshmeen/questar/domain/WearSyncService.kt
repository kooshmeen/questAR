package ro.kooshmeen.questar.domain

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import ro.kooshmeen.questar.GpsConstants
import ro.kooshmeen.questar.RoomConstants

class WearSyncService(private val context: Context) {

    @SuppressLint("VisibleForTests")
    fun sendLocation(lat: Double, lng: Double) {
        val mapRequest = PutDataMapRequest.create(GpsConstants.GPS_DATA_PATH)
        mapRequest.dataMap.putDouble(GpsConstants.KEY_LATITUDE, lat)
        mapRequest.dataMap.putDouble(GpsConstants.KEY_LONGITUDE, lng)
        mapRequest.dataMap.putLong("timestamp", System.currentTimeMillis())
        val request = mapRequest.asPutDataRequest().setUrgent()

        Wearable.getDataClient(context).putDataItem(request)
            .addOnFailureListener { Log.e("WearSyncService", "Failed to send location to watch", it) }
    }

    @SuppressLint("VisibleForTests")
    fun sendHuntStart(huntId: String, hintLat: Double, hintLng: Double, hintText: String) {
        val mapRequest = PutDataMapRequest.create(GpsConstants.HUNT_STATE_PATH)
        mapRequest.dataMap.putBoolean(GpsConstants.KEY_ACTIVE, true)
        mapRequest.dataMap.putString("huntId", huntId)
        mapRequest.dataMap.putDouble(GpsConstants.KEY_LATITUDE, hintLat)
        mapRequest.dataMap.putDouble(GpsConstants.KEY_LONGITUDE, hintLng)
        mapRequest.dataMap.putString("hintText", hintText)
        mapRequest.dataMap.putLong("timestamp", System.currentTimeMillis())
        val request = mapRequest.asPutDataRequest().setUrgent()

        Wearable.getDataClient(context).putDataItem(request)
            .addOnFailureListener { Log.e("WearSyncService", "Failed to send hunt start to watch", it) }
    }

    @SuppressLint("VisibleForTests")
    fun sendHuntEnd() {
        val mapRequest = PutDataMapRequest.create(GpsConstants.HUNT_STATE_PATH)
        mapRequest.dataMap.putBoolean(GpsConstants.KEY_ACTIVE, false)
        mapRequest.dataMap.putLong("timestamp", System.currentTimeMillis())
        val request = mapRequest.asPutDataRequest().setUrgent()

        Wearable.getDataClient(context).putDataItem(request)
            .addOnFailureListener { Log.e("WearSyncService", "Failed to send hunt end to watch", it) }
    }

    @SuppressLint("VisibleForTests")
    fun sendRoomState(active: Boolean, stepLengthMeters: Double) {
        val mapRequest = PutDataMapRequest.create(RoomConstants.ROOM_STATE_PATH)
        mapRequest.dataMap.putBoolean(RoomConstants.KEY_ACTIVE, active)
        mapRequest.dataMap.putDouble(RoomConstants.KEY_STEP_LENGTH, stepLengthMeters)
        // data items only fire on change => without it, an identical second Start is dropped
        mapRequest.dataMap.putLong("timestamp", System.currentTimeMillis())
        val request = mapRequest.asPutDataRequest().setUrgent()

        Wearable.getDataClient(context).putDataItem(request)
            .addOnFailureListener { Log.e("WearSyncService", "Failed to send room state to watch", it) }
    }
}
