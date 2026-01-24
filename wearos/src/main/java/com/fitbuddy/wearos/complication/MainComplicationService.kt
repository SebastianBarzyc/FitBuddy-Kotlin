package com.fitbuddy.wearos.complication

import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService

class MainComplicationService : SuspendingComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        // Tu wpisz logikę pobierania danych
        return null
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        // Dane testowe
        return null
    }
}
