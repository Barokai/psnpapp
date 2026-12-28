package com.psnp.app

import AppSettings
import NetworkClient
import Session
import android.app.Application
import android.content.Context
import initFilesPath
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import lastProfile
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The app for a user who is signed in to a made-up website. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
abstract class AppTest {
    protected val app: Application = RuntimeEnvironment.getApplication()

    @Before
    fun signIn() {
        initFilesPath(app)
        // Robolectric does not run the initializer that gives the settings their context.
        val settings = Class.forName("com.russhwolf.settings.SettingsInitializer")
        settings.getMethod("create", Context::class.java)
            .invoke(settings.getDeclaredConstructor().apply { isAccessible = true }.newInstance(), app)
        NetworkClient.newClient = {
            HttpClient(
                MockEngine { request ->
                    val content = site(request.url.encodedPath)
                    if (content != null) respond(content) else respond("", HttpStatusCode.NotFound)
                }
            )
        }
        AppSettings.sessionCookies = "a=b"
    }

    @After
    fun signOut() {
        lastProfile.onChange = {}
        Session.signOut()
        site = { null }
    }

    protected companion object {
        /** The content of the website by path, or null for a missing page. The app keeps its client between tests. */
        @Volatile
        var site: (String) -> ByteArray? = { null }
    }
}
