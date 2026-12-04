package ro.kooshmeen.questar.data.local

import android.content.Context
import ro.kooshmeen.questar.data.model.InertialFix
import ro.kooshmeen.questar.data.model.PdrStep
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Saves a tracking run as a CSV in Android/data/<package>/files/room_logs, for measurement purposes */
class RoomLogWriter(private val context: Context) {

    fun write(steps: List<PdrStep>, stepLengthMeters: Double, fixes: List<InertialFix>): List<File> {
        val dir = context.getExternalFilesDir(LOG_DIR) ?: File(context.filesDir, LOG_DIR)
        dir.mkdirs()
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

        val pdrFile = File(dir, "room_${timestamp}_pdr.csv")
        pdrFile.bufferedWriter().use { out ->
            out.appendLine("step,timestamp_ms,x_m,y_m,heading_deg,step_length_m")
            for (step in steps) {
                out.appendLine("${step.index},${step.timestampMs},${step.x},${step.y},${step.headingDeg},$stepLengthMeters")
            }
        }
        val inertialFile = File(dir, "room_${timestamp}_inertial.csv")
        inertialFile.bufferedWriter().use { out ->
            out.appendLine("fix,timestamp_ms,x_cm,y_cm,z_cm")
            for (fix in fixes) {
                out.appendLine("${fix.index},${fix.timestampMs},${fix.xCm},${fix.yCm},${fix.zCm}")
            }
        }
        return listOf(pdrFile, inertialFile)
    }

    private companion object {
        const val LOG_DIR = "room_logs"
    }
}
