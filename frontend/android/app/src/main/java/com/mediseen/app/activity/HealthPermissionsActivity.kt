package com.mediseen.app.activity

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class HealthPermissionsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MaterialAlertDialogBuilder(this).setTitle("Your step data")
            .setMessage("MediSeen reads today's step total from Health Connect to show existing activity alongside new phone steps. Step data stays on this device and is not sent to our server. Revoke access in Health Connect at any time.")
            .setPositiveButton("Privacy policy") { _, _ ->
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sites.google.com/view/sapappsolutionmediseenpolicy/home"))); finish()
            }.setNegativeButton("Close") { _, _ -> finish() }.setOnCancelListener { finish() }.show()
    }
}
