package com.example.drawingapp

import android.app.Dialog
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import yuku.ambilwarna.AmbilWarnaDialog
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity(), View.OnClickListener {
    private lateinit var drawingView: DrawingActivity
    private lateinit var brushButton: ImageButton
    private lateinit var redButton: ImageButton
    private lateinit var blueButton: ImageButton
    private lateinit var greenButton: ImageButton
    private lateinit var orangeButton: ImageButton
    private lateinit var blackButton: ImageButton
    private lateinit var undoButton: ImageButton
    private lateinit var colorChange: ImageButton
    private lateinit var saveButton: ImageButton

    private lateinit var galleryButton: ImageButton
    private val openGalleryLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()){
            result -> findViewById<ImageView>(R.id.gallery_image).setImageURI(result.data?.data)
        }
    private val requestPermission: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){
            permission->permission.entries.forEach {
                val permissionName= it.key
                val isGranted=it.value
             if(isGranted && permissionName == android.Manifest.permission.READ_MEDIA_IMAGES){
                 Toast.makeText(this,"Permission Granted",Toast.LENGTH_SHORT).show()
                 val pickIntent= Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                 openGalleryLauncher.launch(pickIntent)
             }
            else{
                if(permissionName == android.Manifest.permission.READ_MEDIA_IMAGES){
                    Toast.makeText(this,"Permission Denied",Toast.LENGTH_SHORT).show()
                }
             }
        }
        }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        redButton=findViewById(R.id.red_color)
        blueButton=findViewById(R.id.blue_color)
        greenButton=findViewById(R.id.green_color)
        orangeButton=findViewById(R.id.orange_color)
        blackButton=findViewById(R.id.black_color)

        undoButton=findViewById(R.id.undo_button)
        colorChange=findViewById(R.id.color_button)
        galleryButton=findViewById(R.id.image_button)
        saveButton=findViewById(R.id.save_button)


        brushButton=findViewById(R.id.brush_button)
        drawingView=findViewById(R.id.drawing_view)
        drawingView.changeBrushSize(23.toFloat())
        brushButton.setOnClickListener {
            showBrushChooseDialog()
        }

        redButton.setOnClickListener(this)
        blueButton.setOnClickListener(this)
        greenButton.setOnClickListener(this)
        orangeButton.setOnClickListener(this)
        blackButton.setOnClickListener(this)
        undoButton.setOnClickListener(this)
        colorChange.setOnClickListener(this)
        galleryButton.setOnClickListener(this)
        saveButton.setOnClickListener(this)


    }
    private fun showBrushChooseDialog(){
        val brushDialog= Dialog(this@MainActivity)
        brushDialog.setContentView(R.layout.seek_bar)
        val seekBarProgress=brushDialog.findViewById<SeekBar>(R.id.seek_bar_scroll)
        val showProgress=brushDialog.findViewById<TextView>(R.id.seekbar_textView)
        seekBarProgress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(
                seekBar: SeekBar,
                progress: Int,
                fromUser: Boolean
            ) {
                drawingView.changeBrushSize(seekBar.progress.toFloat())
                showProgress.text=seekBar.progress.toString()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {

            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {

            }

        })
        brushDialog.show()
    }

    override fun onClick(view: View?) {
        when(view?.id){
            R.id.red_color->{
                drawingView.changeColor("#FF0000")
            }
            R.id.blue_color->{
                drawingView.changeColor("#0000FF")
            }
            R.id.green_color->{
                drawingView.changeColor("#008000")
            }
            R.id.orange_color->{
                drawingView.changeColor("#FFA500")
            }
            R.id.black_color->{
                drawingView.changeColor("#000000")
            }
            R.id.undo_button->{
                drawingView.undoPath()
            }
            R.id.color_button->{
                showColorPickerDialog()
            }
            R.id.image_button->{
                if(ActivityCompat.checkSelfPermission(this,android.Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED){
                    requestStoragePermission()
                }
                else{
                    val pickIntent= Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                    openGalleryLauncher.launch(pickIntent)
                }

            }
            R.id.save_button->{
                val layout=findViewById<FrameLayout>(R.id.linear_l1)
                val bitmap=getBitMapFromView(layout)
                lifecycleScope.launch {
                    saveImage(bitmap)
                }

            }




        }

    }
    private fun showColorPickerDialog(){
        val dialog= AmbilWarnaDialog(this, Color.RED,object: AmbilWarnaDialog.OnAmbilWarnaListener{
            override fun onCancel(dialog: AmbilWarnaDialog?) {

            }

            override fun onOk(dialog: AmbilWarnaDialog?, color: Int) {
                drawingView.changeColor(color)
            }

        })
        dialog.show()

    }
    private fun requestStoragePermission(){
        if(ActivityCompat.shouldShowRequestPermissionRationale(this,
                android.Manifest.permission.READ_MEDIA_IMAGES)){
                showRationalDialog()
        }
        else{
            requestPermission.launch(
                arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES,android.Manifest.permission.WRITE_EXTERNAL_STORAGE))
        }
    }
    private fun showRationalDialog(){
        val builder= AlertDialog.Builder(this)
        builder.setTitle("Storage Permission")
            .setMessage("We need Permission in order to access the internal storage")
            .setPositiveButton(R.string.dialog_yes){
                    _, _ ->  requestPermission.launch(
                arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES,android.Manifest.permission.WRITE_EXTERNAL_STORAGE))
            }
        builder.create().show()

    }
    private fun getBitMapFromView(view: View): Bitmap{
          val bitmap= Bitmap.createBitmap(view.width,view.height, Bitmap.Config.ARGB_8888)
          val canvas= Canvas(bitmap)
          view.draw(canvas)
         return bitmap
    }
    private suspend fun saveImage(bitmap: Bitmap){
        val fileName="Image_${System.currentTimeMillis()}.jpg"
        val values= ContentValues().apply {
             put(MediaStore.Images.Media.DISPLAY_NAME,fileName)
             put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES+"/savedImage")
            put(MediaStore.Images.Media.IS_PENDING,1)
        }

        val resolver=contentResolver
        val uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)

        uri?.let{
            resolver.openOutputStream(it)?.use{
                    out->bitmap.compress(Bitmap.CompressFormat.JPEG,90,out)
            }
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING,0)
        uri?.let{
            resolver.update(it,values,null,null)
        }

            withContext(Dispatchers.Main){
                   Toast.makeText(this@MainActivity,"Image Successfully saved", Toast.LENGTH_LONG).show()
            }



        }





}