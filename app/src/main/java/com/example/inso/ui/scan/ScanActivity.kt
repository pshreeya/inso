package com.example.inso.ui.scan

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.text.method.ScrollingMovementMethod
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.inso.R
import com.example.inso.data.model.IngredientDetails
import com.example.inso.data.model.SafetyRating
import com.example.inso.ui.crop.CropImage
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScanActivity : AppCompatActivity() {

    private val viewModel: ScanViewModel by viewModels { ScanViewModel.Factory }

    private lateinit var heroCard: View
    private lateinit var mascotImage: ImageView
    private lateinit var workingMascot: ImageView
    private lateinit var cameraImage: ImageView
    private lateinit var captureImgBtn: Button
    private lateinit var resultText: TextView

    // Results UI Elements
    private lateinit var resultsSection: View
    private lateinit var summaryMascot: ImageView
    private lateinit var summaryHeadline: TextView
    private lateinit var summaryCounts: TextView
    private lateinit var safeSegment: View
    private lateinit var limitSegment: View
    private lateinit var cautionSegment: View
    private lateinit var ingredientsRecyclerView: RecyclerView
    private lateinit var ingredientAdapter: IngredientAdapter

    private val requestPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) captureImage()
            else Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
        }

    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val uri = viewModel.photoUri
            if (success && uri != null) {
                cropImage.launch(
                    Intent(this, CropImage::class.java).putExtra(CropImage.CROP_IMAGE_KEY, uri)
                )
            }
        }

    private val cropImage =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                RESULT_OK -> result.data?.getStringExtra("crop_image_path")
                    ?.let(viewModel::onImageCropped)
                RESULT_CANCELED ->
                    if (result.data?.getBooleanExtra("RETAKE_IMAGE", false) == true) captureImage()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        heroCard = findViewById(R.id.heroCard)
        mascotImage = findViewById(R.id.mascotImage)
        workingMascot = findViewById(R.id.workingMascot)
        cameraImage = findViewById(R.id.cameraImage)
        captureImgBtn = findViewById(R.id.captureImgBtn)
        resultText = findViewById(R.id.resultText)
        resultText.movementMethod = ScrollingMovementMethod()

        // Initialize Results UI
        resultsSection = findViewById(R.id.resultsSection)
        summaryMascot = findViewById(R.id.summaryMascot)
        summaryHeadline = findViewById(R.id.summaryHeadline)
        summaryCounts = findViewById(R.id.summaryCounts)
        safeSegment = findViewById(R.id.safeSegment)
        limitSegment = findViewById(R.id.limitSegment)
        cautionSegment = findViewById(R.id.cautionSegment)

        ingredientsRecyclerView = findViewById(R.id.ingredientsRecyclerView)
        ingredientAdapter = IngredientAdapter { selectedIngredient ->
            // On ingredient row tap, show the detail bottom sheet
            IngredientDetail.newInstance(selectedIngredient)
                .show(supportFragmentManager, IngredientDetail.TAG)
        }
        ingredientsRecyclerView.layoutManager = LinearLayoutManager(this)
        ingredientsRecyclerView.adapter = ingredientAdapter

        captureImgBtn.setOnClickListener {
            requestPermission.launch(Manifest.permission.CAMERA)
        }

        val scanAnotherBtn = findViewById<Button>(R.id.scanAnotherBtn)
        scanAnotherBtn.setOnClickListener {
            requestPermission.launch(Manifest.permission.CAMERA)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::render) }
                launch {
                    viewModel.preview.collect { bitmap ->
                        if (bitmap != null) {
                            cameraImage.setImageBitmap(bitmap)
                            cameraImage.visibility = View.VISIBLE
                        }
                    }
                }
            }
        }
    }

    private fun render(state: ScanUiState) {
        // Update Mason mascot state
        when (state) {
            ScanUiState.Idle, is ScanUiState.Success -> {
                mascotImage.setImageResource(R.drawable.happy_mascot)
            }
            is ScanUiState.Working -> {
                mascotImage.setImageResource(R.drawable.scanning_mascot)
            }
            is ScanUiState.Error -> {
                mascotImage.setImageResource(R.drawable.thinking_mascot)
            }
        }

        when (state) {
            ScanUiState.Idle -> {
                heroCard.visibility = View.VISIBLE
                workingMascot.visibility = View.GONE
                resultsSection.visibility = View.GONE
                resultText.visibility = View.GONE
            }
            is ScanUiState.Working -> {
                heroCard.visibility = View.GONE
                workingMascot.setImageResource(R.drawable.scanning_mascot)
                workingMascot.visibility = View.VISIBLE
                resultsSection.visibility = View.GONE
                resultText.visibility = View.VISIBLE
                resultText.text = getString(state.step.labelRes)
            }
            is ScanUiState.Error -> {
                heroCard.visibility = View.VISIBLE
                workingMascot.setImageResource(R.drawable.thinking_mascot)
                workingMascot.visibility = View.VISIBLE
                resultsSection.visibility = View.GONE
                resultText.visibility = View.VISIBLE
                resultText.text = state.message ?: getString(state.reason.messageRes)
            }
            is ScanUiState.Success -> {
                heroCard.visibility = View.GONE
                workingMascot.visibility = View.GONE
                resultsSection.visibility = View.VISIBLE
                resultText.visibility = View.GONE
                bindResults(state.ingredients)
            }
        }

        captureImgBtn.isEnabled = state !is ScanUiState.Working
    }

    private fun bindResults(ingredients: List<IngredientDetails>) {
        val safeCount = ingredients.count { it.rating == SafetyRating.SAFE }
        val limitCount = ingredients.count { it.rating == SafetyRating.LIMIT }
        val cautionCount = ingredients.count { it.rating == SafetyRating.CAUTION }

        // Set Headline & Mascot Mood
        if (cautionCount > 0) {
            summaryHeadline.text = "A few to watch"
            summaryMascot.setImageResource(R.drawable.thinking_mascot)
        } else if (limitCount > 0) {
            summaryHeadline.text = "Mostly good"
            summaryMascot.setImageResource(R.drawable.happy_mascot)
        } else {
            summaryHeadline.text = "All good"
            summaryMascot.setImageResource(R.drawable.happy_mascot)
        }

        summaryCounts.text = "$safeCount safe, $limitCount limit, $cautionCount caution"

        // Set Segmented Ratio Bar Weights
        val total = ingredients.size.coerceAtLeast(1).toFloat()
        (safeSegment.layoutParams as LinearLayout.LayoutParams).weight = safeCount / total
        (limitSegment.layoutParams as LinearLayout.LayoutParams).weight = limitCount / total
        (cautionSegment.layoutParams as LinearLayout.LayoutParams).weight = cautionCount / total
        safeSegment.requestLayout()
        limitSegment.requestLayout()
        cautionSegment.requestLayout()

        // Submit list to RecyclerView
        ingredientAdapter.submitList(ingredients)
    }

    private fun captureImage() {
        val file = try {
            createImageFile()
        } catch (e: IOException) {
            Toast.makeText(this, "Couldn't create the photo file", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)
        viewModel.photoUri = uri.toString()
        takePicture.launch(uri)
    }

    private fun createImageFile(): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile("JPEG_${timestamp}_", ".jpg", storageDir)
    }
}
