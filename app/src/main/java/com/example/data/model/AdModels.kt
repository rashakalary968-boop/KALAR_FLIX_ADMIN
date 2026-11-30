package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class AdPlacement(
    val apiValue: String,
    val kuLabel: String,
    val enLabel: String
) {
    HOME_BANNER("home_banner", "بانەری سەرەکی", "Home Banner"),
    IN_FEED_CARD("in_feed_card", "نێوان پۆستەری فیلمەکان", "In-Feed Poster Card"),
    SPONSOR_SECTION("sponsor_section", "بەشی ڕێکلامی کۆمپانیاکان", "Sponsors Section"),
    PRE_ROLL_VIDEO("pre_roll_video", "ڤیدیۆی پێش پەخشکردن", "Pre-Roll Video"),
    MOVIE_DETAIL_BANNER("movie_detail_banner", "بانەری زانیاریی فیلم", "Movie Detail Banner");

    companion object {
        fun fromApi(value: String?): AdPlacement =
            entries.firstOrNull { it.apiValue == value } ?: HOME_BANNER
    }
}

@JsonClass(generateAdapter = true)
data class AdItem(
    val id: String? = null,
    val title: String,
    val description: String? = null,
    @Json(name = "advertiser_name") val advertiserName: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "target_url") val targetUrl: String? = null,
    val placement: String = AdPlacement.HOME_BANNER.apiValue,
    @Json(name = "skip_after_seconds") val skipAfterSeconds: Int? = 5,
    @Json(name = "starts_at") val startsAt: String? = null,
    @Json(name = "ends_at") val endsAt: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    val priority: Int = 0,
    @Json(name = "impressions_count") val impressionsCount: Long = 0L,
    @Json(name = "clicks_count") val clicksCount: Long = 0L,
    @Json(name = "revenue_amount") val revenueAmount: Double? = null,
    val currency: String? = "IQD",
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class AdUpsertPayload(
    val title: String,
    val description: String? = null,
    @Json(name = "advertiser_name") val advertiserName: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "target_url") val targetUrl: String? = null,
    val placement: String,
    @Json(name = "skip_after_seconds") val skipAfterSeconds: Int? = 5,
    @Json(name = "starts_at") val startsAt: String,
    @Json(name = "ends_at") val endsAt: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    val priority: Int = 0,
    @Json(name = "revenue_amount") val revenueAmount: Double? = null,
    val currency: String = "IQD"
)
