package com.vsevolodganin.clicktrack.share

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.vsevolodganin.clicktrack.multiplatform.R
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SaveFileActivity : ComponentActivity() {
    private val launcher = registerForActivityResult(ActivityResultContracts.CreateDocument(JSON_TYPE)) { target ->
        val source = intent.data
        if (source == null || target == null) finish() else save(source, target)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) launcher.launch(intent.data?.lastPathSegment.orEmpty())
    }

    private fun save(source: Uri, target: Uri) {
        lifecycleScope.launch {
            val isSaved = withContext(Dispatchers.IO) { copy(source, target) }
            if (!isSaved) Toast.makeText(applicationContext, R.string.save_file_failed, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun copy(source: Uri, target: Uri): Boolean = try {
        contentResolver.openInputStream(source)!!.use { input ->
            contentResolver.openOutputStream(target)!!.use { output -> input.copyTo(output) }
        }
        true
    } catch (e: IOException) {
        failed(e)
    } catch (e: RuntimeException) {
        failed(e)
    }

    private fun failed(cause: Exception): Boolean {
        Log.e("SaveFile", "Failed to save a file", cause)
        return false
    }

    private companion object {
        const val JSON_TYPE = "application/json"
    }
}
