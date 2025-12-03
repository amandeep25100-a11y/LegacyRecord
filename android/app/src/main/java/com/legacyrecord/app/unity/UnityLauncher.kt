package com.legacyrecord.app.unity

import android.content.Intent
import com.legacyrecord.app.ui.Memory
import org.json.JSONObject

/**
 * Helper for launching Unity VR from Android
 */
object UnityLauncher {
    
    /**
     * Launch Unity VR with a specific memory
     */
    fun launchVRExperience(activity: android.app.Activity, memory: Memory) {
        val intent = Intent().apply {
            // Unity activity should be registered with this action
            action = "com.legacyrecord.vr.LAUNCH"
            
            // Pass memory data as JSON
            val memoryJson = JSONObject().apply {
                put("id", memory.id)
                put("type", memory.type)
                put("filename", memory.filename)
                put("timestamp", memory.timestamp)
                put("transcription", memory.transcription ?: "")
                put("latitude", memory.latitude ?: 0.0)
                put("longitude", memory.longitude ?: 0.0)
            }.toString()
            
            putExtra("memory_json", memoryJson)
        }
        
        try {
            activity.startActivity(intent)
        } catch (e: Exception) {
            // Unity app not installed or not configured
            android.widget.Toast.makeText(
                activity,
                "Unity VR not available. Please install the VR module.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
    
    /**
     * Launch Unity VR in timeline mode (all memories)
     */
    fun launchVRTimeline(activity: android.app.Activity) {
        val intent = Intent().apply {
            action = "com.legacyrecord.vr.LAUNCH"
            putExtra("mode", "timeline")
        }
        
        try {
            activity.startActivity(intent)
        } catch (e: Exception) {
            android.widget.Toast.makeText(
                activity,
                "Unity VR not available. Please install the VR module.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
}
