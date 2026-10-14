package com.example.inso.ui.crop

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.canhub.cropper.CropImageView
import com.example.inso.R
import java.io.File
import java.io.FileOutputStream

class CropImage : AppCompatActivity() {

    private lateinit var cameraBack: ImageView
    private lateinit var imgCheck: ImageView
    private lateinit var cropImageView: CropImageView

    companion object{
        val CROP_IMAGE_KEY = "uri"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_crop_image)

        cameraBack = findViewById(R.id.camera_back)
        imgCheck = findViewById(R.id.img_check)
        cropImageView = findViewById(R.id.cropImageView)

        cameraBack.setOnClickListener {
            //we send a flag back to MainActivity to retake a pic
            val intent = Intent()
            intent.putExtra("RETAKE_IMAGE", true)
            setResult(RESULT_CANCELED, intent)
            finish()
        }

        val uri = intent.getStringExtra(CROP_IMAGE_KEY)

        cropImageView.setImageUriAsync(Uri.parse(uri))

        imgCheck.setOnClickListener {
            saveCrop()
        }
    }

    private fun saveCrop() {
        try {
            val bitmap = cropImageView.getCroppedImage()
            if (bitmap != null) {
                //create a temporary file in the app's cache directory
                val file = File(cacheDir, "cropped_image.jpg")
                val outputStream = FileOutputStream(file)

                //compress and save the bitmap directly to the file
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                outputStream.flush()
                outputStream.close()

                //pass the FILE PATH back, not the massive byte array
                val intent = Intent()
                intent.putExtra("crop_image_path", file.absolutePath)
                setResult(RESULT_OK, intent)
                finish()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}