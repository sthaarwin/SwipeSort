package com.sthaarwin.swipesort

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val viewModel: PhotoReviewViewModel = viewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions(),
            ) {
                viewModel.initialize(contentResolver, this@MainActivity, hasPhotoAccess())
            }
            val trashLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult(),
            ) { result ->
                viewModel.onTrashRequestResult(result.resultCode, hasPhotoAccess())
            }
            val requestPhotoAccess = remember {
                {
                    permissionLauncher.launch(requiredPhotoPermissions())
                }
            }
            val requestTrash = remember {
                {
                    val intentSender = viewModel.createTrashRequest(contentResolver)
                    if (intentSender != null) {
                        trashLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    }
                }
            }

            LaunchedEffect(Unit) {
                viewModel.initialize(contentResolver, this@MainActivity, hasPhotoAccess())
            }

            SwipeSortApp(
                state = state,
                onRequestPhotoAccess = requestPhotoAccess,
                onRefresh = { viewModel.refreshPhotos(hasPhotoAccess()) },
                onKeep = viewModel::keepCurrent,
                onTrash = viewModel::trashCurrent,
                onUndo = viewModel::undo,
                onRemovePending = viewModel::removePending,
                onRequestTrash = requestTrash,
                onShowPending = viewModel::showPending,
                onShowPhotos = viewModel::showPhotos,
            )
        }
    }

    private fun hasPhotoAccess(): Boolean {
        val permissions = requiredPhotoPermissions()
        return permissions.any { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requiredPhotoPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}
