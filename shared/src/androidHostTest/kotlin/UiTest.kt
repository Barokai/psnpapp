import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import io.kamel.core.DataSource
import io.kamel.core.Resource
import io.kamel.core.config.KamelConfig
import io.kamel.core.config.ResourceConfig
import io.kamel.core.config.takeFrom
import io.kamel.core.fetcher.Fetcher
import io.kamel.image.config.LocalKamelConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.utils.io.ByteReadChannel
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.flow
import kotlinx.io.IOException
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Shows parts of the app on a made-up phone, without a device. Its pictures come from [Pictures], not the internet. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h900dp")
abstract class UiTest {
    private val activity = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
            initFilesPath(app)
            NetworkClient.newClient = { HttpClient(MockEngine { Site.answer(this, it) }) }
            // On a phone, the settings library does this itself when the app starts.
            val settings = Class.forName("com.russhwolf.settings.SettingsInitializer")
            settings.getMethod("create", Context::class.java)
                .invoke(settings.getDeclaredConstructor().apply { isAccessible = true }.newInstance(), app)
        }
    }
    protected val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(activity).around(compose)

    protected fun isShown(text: String) = compose.onNodeWithText(text).assertIsDisplayed()

    /** For what appears once a page or picture is loaded. */
    protected fun waitFor(matcher: SemanticsMatcher) =
        compose.waitUntil(10_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    protected fun waitFor(text: String) = waitFor(hasText(text))

    protected fun show(content: @Composable () -> Unit) = compose.setContent {
        val default = LocalKamelConfig.current
        val config = KamelConfig {
            takeFrom(default)
            fetcher(Pictures)
        }
        CompositionLocalProvider(LocalKamelConfig provides config, content = content)
    }
}

/** The website that the app sees in UI tests. */
object Site {
    /** The content of the pages by path, with the query if that matters. Others are missing. */
    var pages = emptyMap<String, String>()
    var isOnline = true

    internal fun answer(scope: MockRequestHandleScope, request: HttpRequestData): HttpResponseData {
        if (!isOnline) throw IOException("no route to host")
        val page = pages[request.url.run { "$encodedPath?$encodedQuery" }] ?: pages[request.url.encodedPath]
        return if (page != null) scope.respond(page) else scope.respond("", HttpStatusCode.NotFound)
    }
}

/** Wide pictures for all addresses, except for those with "broken" in them. */
private object Pictures : Fetcher<Url> {
    private val png = ByteArrayOutputStream().also {
        Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
    }.toByteArray()

    override val inputDataKClass = Url::class
    override val source = DataSource.Memory
    override val Url.isSupported get() = true
    override fun fetch(data: Url, resourceConfig: ResourceConfig) = flow<Resource<ByteReadChannel>> {
        if ("broken" in data.toString()) throw IOException("No picture")
        emit(Resource.Success(ByteReadChannel(png), source))
    }
}
