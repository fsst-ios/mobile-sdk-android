package com.linkforty.sdk.models

import com.squareup.moshi.JsonClass

/**
 * Response from `POST /api/sdk/v1/event`.
 */
@JsonClass(generateAdapter = true)
data class EventResponse(
    /** Server-assigned event id */
    val eventId: String,

    /** Whether the event was accepted */
    val acknowledged: Boolean
)
