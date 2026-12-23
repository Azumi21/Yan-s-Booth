package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class DriveFileDto(
    val id: String,
    val name: String,
    val mimeType: String? = null,
    val webViewLink: String? = null,
    val webContentLink: String? = null,
)

@JsonClass(generateAdapter = true)
data class DriveFileListResponse(
    val files: List<DriveFileDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CreateFolderRequest(
    val name: String,
    val mimeType: String = "application/vnd.google-apps.folder",
    val parents: List<String>? = null,
)

@JsonClass(generateAdapter = true)
data class PermissionRequest(
    val role: String = "reader",
    val type: String = "anyone",
)

@JsonClass(generateAdapter = true)
data class PermissionResponse(
    val id: String? = null,
    @Json(name = "role") val role: String? = null,
)

interface DriveApiService {

    @GET("drive/v3/files")
    suspend fun searchFiles(
        @Header("Authorization") bearerToken: String,
        @Query("q") query: String,
        @Query("fields") fields: String = "files(id,name,mimeType,webViewLink,webContentLink)",
        @Query("spaces") spaces: String = "drive",
    ): Response<DriveFileListResponse>

    @POST("drive/v3/files")
    suspend fun createFolder(
        @Header("Authorization") bearerToken: String,
        @Body body: CreateFolderRequest,
        @Query("fields") fields: String = "id,name,mimeType,webViewLink",
    ): Response<DriveFileDto>

    @Multipart
    @POST("upload/drive/v3/files?uploadType=multipart&fields=id,name,webViewLink,webContentLink")
    suspend fun uploadMultipart(
        @Header("Authorization") bearerToken: String,
        @Part("metadata") metadata: RequestBody,
        @Part media: MultipartBody.Part,
    ): Response<DriveFileDto>

    @POST("drive/v3/files/{fileId}/permissions")
    suspend fun createPermission(
        @Header("Authorization") bearerToken: String,
        @Path("fileId") fileId: String,
        @Body body: PermissionRequest = PermissionRequest(),
    ): Response<PermissionResponse>

    companion object {
        private const val BASE_URL = "https://www.googleapis.com/"

        fun create(): DriveApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(DriveApiService::class.java)
        }
    }
}
