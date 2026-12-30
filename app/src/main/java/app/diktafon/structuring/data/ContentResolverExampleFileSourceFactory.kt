package app.diktafon.structuring.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import app.diktafon.structuring.domain.ExampleFileSource
import app.diktafon.structuring.domain.ExampleFileSourceFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

class ContentResolverExampleFileSourceFactory @Inject constructor(
    @ApplicationContext private val context: Context,
) : ExampleFileSourceFactory {

    override fun fromUri(uri: Uri): ExampleFileSource = ContentResolverExampleFileSource(context, uri)
}

private class ContentResolverExampleFileSource(
    private val context: Context,
    private val uri: Uri,
) : ExampleFileSource {

    override val fileName: String?
        get() = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    override fun openInputStream(): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw IOException("Nelze otevřít URI $uri")
}
