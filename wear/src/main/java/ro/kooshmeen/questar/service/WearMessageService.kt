package ro.kooshmeen.questar.service

import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import ro.kooshmeen.questar.GpsConstants

class WearMessageService : WearableListenerService() {

    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val map = DataMapItem.fromDataItem(event.dataItem).dataMap
            when (event.dataItem.uri.path) {
                GpsConstants.GPS_DATA_PATH -> Log.d("WearMessageService", "Background GPS update: " +
                    "${map.getDouble(GpsConstants.KEY_LATITUDE, 0.0)}, ${map.getDouble(GpsConstants.KEY_LONGITUDE, 0.0)}")
                GpsConstants.HUNT_STATE_PATH -> Log.d("WearMessageService", "Background hunt state update: " +
                    "huntId=${map.getString("huntId")}")
            }
        }
    }
}
