package com.mediseen.app.activity

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HealthSteps(private val context: Context) {
    val permissions = setOf(HealthPermission.getReadPermission(StepsRecord::class))
    fun status(): Int = HealthConnectClient.getSdkStatus(context)
    suspend fun sync(store: StepStore): Boolean {
        if (status() != HealthConnectClient.SDK_AVAILABLE) { store.clearHealth(); return false }
        val client = HealthConnectClient.getOrCreate(context)
        if (!client.permissionController.getGrantedPermissions().containsAll(permissions)) {
            store.clearHealth(); return false
        }
        val date = LocalDate.now()
        val start = date.atStartOfDay(ZoneId.systemDefault()).toInstant()
        val end = Instant.now()
        store.beginHealthRead(end)
        try {
            val result = client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(start, end)))
            val total = result[StepsRecord.COUNT_TOTAL]
            if (total != null && total > 0) store.saveHealth(total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), date.toString())
            else store.clearHealth()
        } finally { store.finishHealthRead() }
        return true
    }
}
