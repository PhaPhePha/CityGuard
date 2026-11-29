package com.hoangpha.cityguard.data.api

import android.content.ContentResolver
import android.net.Uri

import com.hoangpha.cityguard.domain.model.Comment
import com.hoangpha.cityguard.domain.model.IncidentCategory
import com.hoangpha.cityguard.domain.model.Report
import com.hoangpha.cityguard.domain.model.VoteType
import com.hoangpha.cityguard.domain.repository.NewReport
import com.hoangpha.cityguard.domain.repository.ReportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.hoangpha.cityguard.domain.repository.MapReportRepository

class ApiReportRepository(
    private val api: ReportApi,
    private val contentResolver: ContentResolver? = null
) : ReportRepository,MapReportRepository {
    private companion object {
        const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024
        const val MAX_IMAGE_SIDE = 2000
    }
    private val supportedMapTypes = setOf(
        "TRAFFIC_JAM",
        "FLOOD",
        "ROAD_DAMAGE",
        "ROAD_BLOCK",
        "BROKEN_TRAFFIC_LIGHT",
        "FALLEN_TREE"
    )
    override suspend fun getReportsForMap(
        bbox: String?,
        type: String?,
        status: String?
    ): List<Report> {

        val response = api.list(
            bbox = bbox,
            type = type,
            status = status
        )

        if (!response.isSuccessful) {
            error("Report API error: ${response.code()}")
        }

        val body = response.body()
            ?: error("Report API returned empty body")

        if (!body.success) {
            error("Report API request failed")
        }

        val reports = body.data
            ?: error("Report API returned missing data")

        return reports
            .filter { it.type in supportedMapTypes }
            .map(::toDomain)
    }

    override val reports: Flow<List<Report>> = flow { emit(requireReports(api.list()).map(::toDomain)) }

    override fun observeReport(id: String): Flow<Report?> = flow {
        val response = api.detail(id)
        // TV2 tích hợp TV4: chỉ HTTP 404 mới là không tìm thấy; lỗi mạng/5xx đi vào trạng thái lỗi.
        emit(if (response.code() == 404) null else toDomain(requireApiData(response)))
    }

    override suspend fun createReport(newReport: NewReport): Report {
        val imageUrl = newReport.imageUri?.takeIf { it.isNotBlank() }?.let { uploadImage(it) }
        return toDomain(requireReport(api.create(CreateReportDto(
            newReport.requestId, newReport.category.toApiType(), newReport.description, newReport.address,
            newReport.latitude, newReport.longitude, imageUrl
        ))))
    }

    override suspend fun deleteReport(reportId: String) {
        val response = api.delete(reportId)
        if (!response.isSuccessful) error("Không thể xóa báo cáo: HTTP ${response.code()}")
    }

    private suspend fun uploadImage(uriString: String): String {
        val resolver = contentResolver ?: error("Image upload is unavailable")
        val uri = Uri.parse(uriString)
        val mimeType = resolver.getType(uri)
            ?.lowercase()
            ?.takeIf { it.startsWith("image/") }
            ?: error("Tệp đính kèm không phải hình ảnh")
        val prepared = prepareImageForUpload(resolver, uri, mimeType)
        val body = prepared.bytes.toRequestBody(prepared.mimeType.toMediaType())
        val part = MultipartBody.Part.createFormData("file", prepared.filename, body)
        val uploaded = api.uploadImage(part)
        if (!uploaded.isSuccessful) {
            val detail = uploaded.errorBody()?.string()?.take(300).orEmpty()
            error("Upload ảnh thất bại: HTTP ${uploaded.code()}${if (detail.isNotBlank()) " - $detail" else ""}")
        }
        val data = uploaded.body()?.data ?: error("Upload ảnh không trả về dữ liệu")
        return data.imageUrl ?: data.url ?: error("Upload ảnh không trả về URL")
    }

    /** Nén ở máy trước khi gửi để ảnh camera lớn vẫn nằm dưới giới hạn backend. */
    private fun prepareImageForUpload(resolver: ContentResolver, uri: Uri, mimeType: String): PreparedUploadImage {
        val originalBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Không đọc được ảnh đính kèm")
        if (originalBytes.size <= MAX_UPLOAD_BYTES) {
            return PreparedUploadImage(originalBytes, mimeType, "report-image.jpg")
        }
        return PreparedUploadImage(
            bytes = compressImageToMaxBytes(originalBytes, MAX_UPLOAD_BYTES, MAX_IMAGE_SIDE),
            mimeType = "image/jpeg",
            filename = "report-image.jpg"
        )
    }

    override suspend fun vote(reportId: String, type: VoteType) { requireReport(api.vote(reportId, VoteDto(type.name))) }
    override suspend fun addComment(reportId: String, content: String) { requireApiData(api.comment(reportId, CommentRequestDto(content))) }
    override suspend fun deleteComment(commentId: String) {
        val response = api.deleteComment(commentId)
        if (!response.isSuccessful) error("Không thể xóa bình luận: HTTP ${response.code()}")
    }
    // TV2 tích hợp: giữ interface chung của TV4, nhưng đọc đúng endpoint phân trang và gom các trang cho caller cũ.
    override suspend fun myReports(): List<Report> {
        val result = mutableListOf<Report>()
        var page = 0
        do {
            val data = requireApiData(api.mine(page = page++))
            result.addAll(data.items.map(::toDomain))
        } while (data.hasNext)
        return result.distinctBy { it.id }
    }

    private fun requireReport(response: retrofit2.Response<ApiResponse<ReportDto>>): ReportDto {
        return requireApiData(response)
    }
    private fun requireReports(response: retrofit2.Response<ApiResponse<List<ReportDto>>>): List<ReportDto> {
        if (!response.isSuccessful) error("API error ${response.code()}")
        return response.body()?.data ?: error("API returned empty data")
    }
    private fun toDomain(dto: ReportDto) = Report(
        id = dto.id,
        category = dto.type.toCategory(),
        description = dto.description,
        address = dto.addressSnapshot,
        createdAtLabel = dto.createdAt.toRelativeLabel(),
        trustLabel = dto.trustLabel.toTrustLabel(),
        confirmCount = dto.confirmCount,
        noLongerCount = dto.noLongerCount,
        myVote = dto.userVote?.let {
            runCatching {
                VoteType.valueOf(it)
            }.getOrNull()
        },
        imageUri = dto.imageUrl,
        comments = dto.comments.map { comment ->
            Comment(
                id = comment.id,
                authorName = comment.authorName,
                content = comment.content,
                createdAtLabel = comment.createdAt.toRelativeLabel(),
                isOwner = comment.isOwner,
                authorAvatarUrl = comment.authorAvatarUrl
            )
        },
        createdAtMillis = runCatching {
            Instant.parse(dto.createdAt).toEpochMilli()
        }.getOrDefault(0L),
        latitude = dto.latitude,
        longitude = dto.longitude,
        creatorId = dto.creatorId,
        status = dto.status,
        creatorName = dto.creatorName,
        creatorAvatarUrl = dto.creatorAvatarUrl
    )
    private fun String?.toTrustLabel(): String {
        return when (this) {
            "HIGH" -> "Cao"
            "MEDIUM" -> "Trung bình"
            "LOW" -> "Thấp"
            "PENDING_VERIFY", null -> "Đang xác minh"
            else -> this
        }
    }
    private fun String.toCategory() = when (this) { "FLOOD" -> IncidentCategory.FLOODING; "ROAD_DAMAGE", "BROKEN_TRAFFIC_LIGHT" -> IncidentCategory.ROAD_DAMAGE; "ROAD_BLOCK", "FALLEN_TREE" -> IncidentCategory.ROAD_OBSTRUCTION; else -> IncidentCategory.TRAFFIC_JAM }
    private fun IncidentCategory.toApiType() = when (this) { IncidentCategory.FLOODING -> "FLOOD"; IncidentCategory.ROAD_DAMAGE -> "ROAD_DAMAGE"; IncidentCategory.ROAD_OBSTRUCTION -> "ROAD_BLOCK"; IncidentCategory.TRAFFIC_JAM -> "TRAFFIC_JAM" }
    private fun String.toRelativeLabel(): String = runCatching {
        val minutes = ((System.currentTimeMillis() - Instant.parse(this).toEpochMilli()) / 60_000).coerceAtLeast(0)
        when { minutes < 1 -> "Vừa xong"; minutes < 60 -> "$minutes phút trước"; else -> "${minutes / 60} giờ trước" }
    }.getOrDefault("Vừa xong")

}
