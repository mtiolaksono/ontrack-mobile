package com.sdadev.ontrack

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegisterActivity : AppCompatActivity() {

    private lateinit var imgProfile: ImageView
    private var cameraImageUri: Uri? = null

    private val pickFromPhotoPicker =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { imgProfile.setImageURI(it) }
        }

    private val getContent =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { imgProfile.setImageURI(it) }
        }

    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) cameraImageUri?.let { imgProfile.setImageURI(it) }
        }

    private val requestMultiplePermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            pendingAction?.invoke()
            pendingAction = null
        }

    private var pendingAction: (() -> Unit)? = null

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sys.left, sys.top, sys.right, sys.bottom); insets
        }

        imgProfile = findViewById(R.id.imgProfile)
        imgProfile.setOnClickListener { showPickerDialog() }
    }

    private fun showPickerDialog() {
        val items = arrayOf("Kamera", "Galeri")
        AlertDialog.Builder(this)
            .setTitle("Pilih Sumber Foto")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> chooseCamera()
                    1 -> chooseGallery()
                }
            }.show()
    }

    private fun chooseCamera() {
        val needed = mutableListOf<String>()
        if (!isGranted(Manifest.permission.CAMERA)) {
            needed += Manifest.permission.CAMERA
        }

        if (needed.isNotEmpty()) {
            pendingAction = { launchCamera() }
            requestMultiplePermissions.launch(needed.toTypedArray())
        } else {
            launchCamera()
        }
    }

    private fun chooseGallery() {
        if (Build.VERSION.SDK_INT >= 33) {
            pickFromPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            val needRead = !isGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
            if (needRead) {
                pendingAction = { launchLegacyGallery() }
                requestMultiplePermissions.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
            } else {
                launchLegacyGallery()
            }
        }
    }

    private fun launchCamera() {
        cameraImageUri = createImageUri()
        cameraImageUri?.let { uri ->
            takePicture.launch(uri)
        }
    }

    private fun launchLegacyGallery() {
        getContent.launch("image/*")
    }

    private fun createImageUri(): Uri? {
        val time = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val imagesDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val image = File(imagesDir, "IMG_${time}.jpg")
        return FileProvider.getUriForFile(this, "${packageName}.fileprovider", image)
    }

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}
