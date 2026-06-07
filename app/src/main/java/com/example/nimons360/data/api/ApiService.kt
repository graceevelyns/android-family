package com.example.nimons360.data.api

import com.example.nimons360.data.api.dto.BaseResponse
import com.example.nimons360.data.api.dto.CreateFamilyRequest
import com.example.nimons360.data.api.dto.DiscoverFamilyResponse
import com.example.nimons360.data.api.dto.FamilyDetailResponse
import com.example.nimons360.data.api.dto.FamilySummaryResponse
import com.example.nimons360.data.api.dto.JoinFamilyRequest
import com.example.nimons360.data.api.dto.JoinFamilyResponse
import com.example.nimons360.data.api.dto.LeaveFamilyRequest
import com.example.nimons360.data.api.dto.LeaveFamilyResponse
import com.example.nimons360.data.api.dto.LoginData
import com.example.nimons360.data.api.dto.LoginRequest
import com.example.nimons360.data.api.dto.MyFamilyResponse
import com.example.nimons360.data.api.dto.ProfileResponse
import com.example.nimons360.data.api.dto.UpdateProfileRequest
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import com.example.nimons360.data.api.dto.SendFamilyNotificationRequest
import com.example.nimons360.data.api.dto.SendFamilyNotificationResponse
import com.example.nimons360.data.api.dto.SendGreetingRequest
import com.example.nimons360.data.api.dto.SendGreetingResponse
import com.example.nimons360.data.api.dto.SubscribeNotificationRequest
import com.example.nimons360.data.api.dto.SubscribeNotificationResponse
import com.example.nimons360.data.api.dto.UnsubscribeNotificationResponse

interface ApiService {

    @Headers("No-Authentication: true")
    @POST("/api/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<BaseResponse<LoginData>>

    @GET("/api/me")
    suspend fun getProfile(): Response<BaseResponse<ProfileResponse>>

    @PATCH("/api/me")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): Response<BaseResponse<ProfileResponse>>

    @Multipart
    @POST("/api/me/photo")
    suspend fun uploadPhoto(
        @Part photo: MultipartBody.Part
    ): Response<BaseResponse<ProfileResponse>>

    @GET("/api/families")
    suspend fun getAllFamilies(): Response<BaseResponse<List<FamilySummaryResponse>>>

    @GET("/api/me/families")
    suspend fun getMyFamilies(): Response<BaseResponse<List<MyFamilyResponse>>>

    @GET("/api/families/discover")
    suspend fun getDiscoverFamilies(): Response<BaseResponse<List<DiscoverFamilyResponse>>>

    @GET("/api/families/{familyId}")
    suspend fun getFamilyDetail(
        @Path("familyId") familyId: Int
    ): Response<BaseResponse<FamilyDetailResponse>>

    @POST("/api/families")
    suspend fun createFamily(
        @Body request: CreateFamilyRequest
    ): Response<BaseResponse<FamilyDetailResponse>>

    @POST("/api/families/join")
    suspend fun joinFamily(
        @Body request: JoinFamilyRequest
    ): Response<BaseResponse<JoinFamilyResponse>>

    @POST("/api/families/leave")
    suspend fun leaveFamily(
        @Body request: LeaveFamilyRequest
    ): Response<BaseResponse<LeaveFamilyResponse>>

    @POST("/api/notifications/subscribe")
    suspend fun subscribeNotifications(
        @Body request: SubscribeNotificationRequest
    ): Response<BaseResponse<SubscribeNotificationResponse>>

    @POST("/api/notifications/unsubscribe")
    suspend fun unsubscribeNotifications(): Response<BaseResponse<UnsubscribeNotificationResponse>>

    @POST("/api/notifications/send")
    suspend fun sendFamilyNotification(
        @Body request: SendFamilyNotificationRequest
    ): Response<BaseResponse<SendFamilyNotificationResponse>>

    @POST("/api/notifications/greeting")
    suspend fun sendGreeting(
        @Body request: SendGreetingRequest
    ): Response<BaseResponse<SendGreetingResponse>>
}
