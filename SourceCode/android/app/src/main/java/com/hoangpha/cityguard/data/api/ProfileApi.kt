package com.hoangpha.cityguard.data.api
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

data class ProfileSummaryDto(
    val id: Long, val username: String, val email: String, val displayName: String,
    val avatarUrl: String?, val role: String, val reportCount: Long, val confirmedReports: Long
)
data class PageDto<T>(
    val items: List<T>, val page: Int, val size: Int,
    val totalElements: Long, val totalPages: Int, val hasNext: Boolean
)
interface ProfileApi {
    // Summary phẳng: username/email/displayName/avatarUrl/role/reportCount/confirmedReports.
    @GET("api/v1/me/summary")
    suspend fun summary(): Response<ApiResponse<ProfileSummaryDto>>
    @GET("api/v1/me/reports")
    suspend fun reports(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
        @Query("status") status: String? = null
    ): Response<ApiResponse<PageDto<ReportDto>>>

    @Multipart
    @POST("api/v1/me/avatar")
    suspend fun updateAvatar(
        @Part file: MultipartBody.Part
    ): Response<ApiResponse<ProfileSummaryDto>>

    @GET("api/v1/me/votes")
    suspend fun votes(@Query("voteType") voteType: String? = null): Response<ApiResponse<List<ReportDto>>>
}
