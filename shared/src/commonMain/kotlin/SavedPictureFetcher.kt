import io.kamel.core.DataSource
import io.kamel.core.Resource
import io.kamel.core.config.ResourceConfig
import io.kamel.core.fetcher.Fetcher
import io.ktor.http.Url
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.io.IOException
import repository.SavedGuides

/** Gives the image library the pictures of kept guides from the device; it loads all others itself. */
internal class SavedPictureFetcher(private val guides: SavedGuides) : Fetcher<Url> {
    override val inputDataKClass = Url::class
    override val source = DataSource.Disk
    override val Url.isSupported get() = guides.hasPicture(toString())

    override fun fetch(data: Url, resourceConfig: ResourceConfig): Flow<Resource<ByteReadChannel>> = flow {
        val bytes = guides.picture(data.toString()) ?: throw IOException("The picture was removed")
        emit(Resource.Success(ByteReadChannel(bytes), source))
    }.flowOn(Dispatchers.Default)
}
