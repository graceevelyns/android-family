package com.example.nimons360.data.api

import com.google.gson.GsonBuilder
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ApiServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var apiService: ApiService

    @Before
    fun setUp() {
        server = MockWebServer()
        apiService = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(
                GsonConverterFactory.create(
                    GsonBuilder().create()
                )
            )
            .build()
            .create(ApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `login posts credentials and parses auth payload`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": {
                "token": "jwt",
                "expiresAt": "2026-03-15T10:00:00Z",
                "user": {
                  "id": 12,
                  "nim": "13522084",
                  "email": "13522084@std.stei.itb.ac.id",
                  "fullName": "Dhafin Fawwaz Ikramullah"
                }
              }
            }
            """.trimIndent()
        )

        val response = apiService.login(
            com.example.nimons360.data.api.dto.LoginRequest(
                email = "13522084@std.stei.itb.ac.id",
                password = "13522084"
            )
        )

        val request = server.takeRequest()
        request.assertMethodPath("POST", "/api/login")
        assertEquals(
            """{"email":"13522084@std.stei.itb.ac.id","password":"13522084"}""",
            request.body.readUtf8()
        )

        val body = response.body()!!.data
        assertTrue(response.isSuccessful)
        assertEquals("jwt", body.token)
        assertEquals("13522084", body.user.nim)
        assertEquals("Dhafin Fawwaz Ikramullah", body.user.fullName)
    }

    @Test
    fun `get profile uses me endpoint and parses profile`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": {
                "id": 12,
                "nim": "13522084",
                "email": "13522084@std.stei.itb.ac.id",
                "fullName": "Dhafin Fawwaz Ikramullah",
                "createdAt": "2026-03-15T10:00:00Z",
                "updatedAt": "2026-03-15T10:00:00Z"
              }
            }
            """.trimIndent()
        )

        val response = apiService.getProfile()

        server.takeRequest().assertMethodPath("GET", "/api/me")
        val profile = response.body()!!.data
        assertEquals("13522084@std.stei.itb.ac.id", profile.email)
        assertEquals("Dhafin Fawwaz Ikramullah", profile.fullName)
    }

    @Test
    fun `update profile patches full name`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": {
                "id": 12,
                "nim": "13522084",
                "email": "13522084@std.stei.itb.ac.id",
                "fullName": "Dhafin Fawwaz Ikramullah",
                "createdAt": "2026-03-15T10:00:00Z",
                "updatedAt": "2026-03-15T10:00:00Z"
              }
            }
            """.trimIndent()
        )

        val response = apiService.updateProfile(
            com.example.nimons360.data.api.dto.UpdateProfileRequest(
                fullName = "Dhafin Fawwaz Ikramullah"
            )
        )

        val request = server.takeRequest()
        request.assertMethodPath("PATCH", "/api/me")
        assertEquals("""{"fullName":"Dhafin Fawwaz Ikramullah"}""", request.body.readUtf8())
        assertEquals("Dhafin Fawwaz Ikramullah", response.body()!!.data.fullName)
    }

    @Test
    fun `get all families parses family summaries`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": [
                {
                  "id": 41,
                  "name": "IF3210 Squad",
                  "iconUrl": "https://mad.labpro.hmif.dev/assets/family_icon_1.png"
                },
                {
                  "id": 42,
                  "name": "IF3210 Squad 2",
                  "iconUrl": "https://mad.labpro.hmif.dev/assets/family_icon_3.png"
                }
              ]
            }
            """.trimIndent()
        )

        val response = apiService.getAllFamilies()

        server.takeRequest().assertMethodPath("GET", "/api/families")
        val families = response.body()!!.data
        assertEquals(2, families.size)
        assertEquals(41, families[0].id)
        assertTrue(families[1].iconUrl.contains("family_icon_3.png"))
    }

    @Test
    fun `get my families parses family code and members`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": [
                {
                  "id": 41,
                  "name": "IF3210 Squad",
                  "iconUrl": "https://mad.labpro.hmif.dev/assets/family_icon_1.png",
                  "familyCode": "ABCDEF",
                  "createdAt": "2026-03-15T10:00:00Z",
                  "updatedAt": "2026-03-15T10:00:00Z",
                  "members": [
                    {
                      "id": 12,
                      "fullName": "Dhafin Fawwaz Ikramullah",
                      "email": "13522084@std.stei.itb.ac.id",
                      "joinedAt": "2026-03-15T10:00:00Z"
                    }
                  ]
                }
              ]
            }
            """.trimIndent()
        )

        val response = apiService.getMyFamilies()

        server.takeRequest().assertMethodPath("GET", "/api/me/families")
        val family = response.body()!!.data.single()
        assertEquals("ABCDEF", family.familyCode)
        assertEquals("2026-03-15T10:00:00Z", family.members.single().joinedAt)
    }

    @Test
    fun `discover families parses masked members`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": [
                {
                  "id": 41,
                  "name": "IF3210 Squad",
                  "iconUrl": "https://api-host/assets/family_icon_1.png",
                  "createdAt": "2026-03-15T10:00:00Z",
                  "members": [
                    {
                      "fullName": "D********* T*********",
                      "email": "********@std.stei.itb.ac.id"
                    }
                  ]
                }
              ]
            }
            """.trimIndent()
        )

        val response = apiService.getDiscoverFamilies()

        server.takeRequest().assertMethodPath("GET", "/api/families/discover")
        val family = response.body()!!.data.single()
        assertEquals("D********* T*********", family.members.single().fullName)
        assertEquals("********@std.stei.itb.ac.id", family.members.single().email)
    }

    @Test
    fun `get family detail parses non member variant`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": {
                "id": 41,
                "name": "IF3210 Squad",
                "iconUrl": "https://mad.labpro.hmif.dev/assets/family_icon_1.png",
                "isMember": false,
                "createdAt": "2026-03-15T10:00:00Z",
                "updatedAt": "2026-03-15T10:00:00Z",
                "members": [
                  {
                    "fullName": "D********* T*********",
                    "email": "********@std.stei.itb.ac.id"
                  }
                ]
              }
            }
            """.trimIndent()
        )

        val response = apiService.getFamilyDetail(41)

        server.takeRequest().assertMethodPath("GET", "/api/families/41")
        val family = response.body()!!.data
        assertFalse(family.isMember)
        assertNull(family.familyCode)
        assertEquals("********@std.stei.itb.ac.id", family.members.single().email)
    }

    @Test
    fun `get family detail parses member variant`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": {
                "id": 41,
                "name": "IF3210 Squad",
                "iconUrl": "https://mad.labpro.hmif.dev/assets/family_icon_1.png",
                "isMember": true,
                "familyCode": "ABC123",
                "createdAt": "2026-03-15T10:00:00Z",
                "updatedAt": "2026-03-15T10:00:00Z",
                "members": [
                  {
                    "fullName": "Dewantoro Triatmojo",
                    "email": "13522011@std.stei.itb.ac.id"
                  }
                ]
              }
            }
            """.trimIndent()
        )

        val response = apiService.getFamilyDetail(41)

        server.takeRequest().assertMethodPath("GET", "/api/families/41")
        val family = response.body()!!.data
        assertTrue(family.isMember)
        assertEquals("ABC123", family.familyCode)
        assertEquals("Dewantoro Triatmojo", family.members.single().fullName)
    }

    @Test
    fun `create family posts name and icon url`() = runBlocking {
        server.enqueueJson(
            """
            {
              "data": {
                "id": 41,
                "name": "IF3210 Squad",
                "iconUrl": "https://mad.labpro.hmif.dev/assets/family_icon_1.png",
                "isMember": true,
                "familyCode": "ABC123",
                "createdAt": "2026-03-15T10:00:00Z",
                "updatedAt": "2026-03-15T10:00:00Z",
                "members": [
                  {
                    "fullName": "Dewantoro Triatmojo",
                    "email": "13522011@std.stei.itb.ac.id"
                  }
                ]
              }
            }
            """.trimIndent()
        )

        val response = apiService.createFamily(
            com.example.nimons360.data.api.dto.CreateFamilyRequest(
                name = "IF3210 Squad",
                iconUrl = "https://mad.labpro.hmif.dev/assets/family_icon_1.png"
            )
        )

        val request = server.takeRequest()
        request.assertMethodPath("POST", "/api/families")
        assertEquals(
            """{"name":"IF3210 Squad","iconUrl":"https://mad.labpro.hmif.dev/assets/family_icon_1.png"}"""
            ,
            request.body.readUtf8()
        )
        assertEquals("ABC123", response.body()!!.data.familyCode)
    }

    @Test
    fun `join family posts family id and family code`() = runBlocking {
        server.enqueueJson("""{"data":{"joined":true}}""")

        val response = apiService.joinFamily(
            com.example.nimons360.data.api.dto.JoinFamilyRequest(
                familyId = 41,
                familyCode = "ABC123"
            )
        )

        val request = server.takeRequest()
        request.assertMethodPath("POST", "/api/families/join")
        assertEquals("""{"familyId":41,"familyCode":"ABC123"}""", request.body.readUtf8())
        assertTrue(response.body()!!.data.joined)
    }

    @Test
    fun `leave family posts family id`() = runBlocking {
        server.enqueueJson("""{"data":{"left":true}}""")

        val response = apiService.leaveFamily(
            com.example.nimons360.data.api.dto.LeaveFamilyRequest(
                familyId = 41
            )
        )

        val request = server.takeRequest()
        request.assertMethodPath("POST", "/api/families/leave")
        assertEquals("""{"familyId":41}""", request.body.readUtf8())
        assertTrue(response.body()!!.data.left)
    }

    @Test
    fun `subscribe notifications posts fcm token`() = runBlocking {
        server.enqueueJson("""{"data":{"subscribed":true}}""")

        val response = apiService.subscribeNotifications(
            com.example.nimons360.data.api.dto.SubscribeNotificationRequest("device-token")
        )

        val request = server.takeRequest()
        request.assertMethodPath("POST", "/api/notifications/subscribe")
        assertEquals("""{"fcmToken":"device-token"}""", request.body.readUtf8())
        assertTrue(response.body()!!.data.subscribed)
    }

    @Test
    fun `unsubscribe notifications posts empty request`() = runBlocking {
        server.enqueueJson("""{"data":{"unsubscribed":true}}""")

        val response = apiService.unsubscribeNotifications()

        server.takeRequest().assertMethodPath("POST", "/api/notifications/unsubscribe")
        assertTrue(response.body()!!.data.unsubscribed)
    }

    @Test
    fun `send family notification posts broadcast payload`() = runBlocking {
        server.enqueueJson("""{"data":{"sent":true}}""")

        val response = apiService.sendFamilyNotification(
            com.example.nimons360.data.api.dto.SendFamilyNotificationRequest(41, "Halo semua!")
        )

        val request = server.takeRequest()
        request.assertMethodPath("POST", "/api/notifications/send")
        assertEquals("""{"familyId":41,"message":"Halo semua!"}""", request.body.readUtf8())
        assertTrue(response.body()!!.data.sent)
    }

    @Test
    fun `send greeting posts member payload`() = runBlocking {
        server.enqueueJson("""{"data":{"delivered":true}}""")

        val response = apiService.sendGreeting(
            com.example.nimons360.data.api.dto.SendGreetingRequest(41, 12, "Good Morning, Dewo!")
        )

        val request = server.takeRequest()
        request.assertMethodPath("POST", "/api/notifications/greeting")
        assertEquals(
            """{"familyId":41,"targetUserId":12,"message":"Good Morning, Dewo!"}""",
            request.body.readUtf8()
        )
        assertTrue(response.body()!!.data.delivered)
    }

    private fun MockWebServer.enqueueJson(body: String) {
        enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(body)
        )
    }

    private fun RecordedRequest.assertMethodPath(expectedMethod: String, expectedPath: String) {
        assertEquals(expectedMethod, method)
        assertEquals(expectedPath, path)
        if (body.size > 0) {
            assertTrue(getHeader("Content-Type")!!.contains("application/json"))
        }
    }
}
