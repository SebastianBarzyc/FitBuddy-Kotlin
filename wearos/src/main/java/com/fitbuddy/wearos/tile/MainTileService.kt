package com.fitbuddy.wearos.tile

import android.content.Context
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures

private const val RESOURCES_VERSION = "1"

class MainTileService : TileService() {

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest
    ) = Futures.immediateFuture(
        TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setTileTimeline(createTimeline(requestParams))
            .build()
    )

    private fun createTimeline(
        requestParams: RequestBuilders.TileRequest
    ): TimelineBuilders.Timeline {
        val layout = LayoutElementBuilders.Layout.Builder()
            .setRoot(buildLayout(requestParams, this))
            .build()

        val entry = TimelineBuilders.TimelineEntry.Builder()
            .setLayout(layout)
            .build()

        return TimelineBuilders.Timeline.Builder()
            .addTimelineEntry(entry)
            .build()
    }

    private fun buildLayout(
        requestParams: RequestBuilders.TileRequest,
        context: Context
    ): LayoutElementBuilders.LayoutElement {
        return PrimaryLayout.Builder(requestParams.deviceConfiguration)
            .setContent(
                Text.Builder(context, "Działa!")
                    .build()
            )
            .build()
    }
}