package com.passerelle.app.capture

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.passerelle.app.PasserelleApp
import com.passerelle.app.R
import com.passerelle.app.data.PreferencesRepository
import com.passerelle.app.ocr.TextRecognizer
import com.passerelle.app.translate.OnDeviceTranslator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CaptureService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var callbackRegistered = false

    private val callback = object : MediaProjection.Callback() {
        override fun onStop() {
            callbackRegistered = false
            releaseCapture()
            stopSelfSafely()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val code = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (data == null || code == 0) {
            toast("Autorisation de capture manquante.")
            stopSelfSafely()
            return START_NOT_STICKY
        }

        try {
            val notification: Notification = NotificationCompat.Builder(this, PasserelleApp.CHANNEL_ID)
                .setContentTitle("Passerelle")
                .setContentText("Lecture de l'écran…")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true)
                .build()

            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(
                    1002,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else startForeground(1002, notification)

            val manager = getSystemService(MediaProjectionManager::class.java)
            projection = manager.getMediaProjection(code, data)
            val mp = projection ?: throw IllegalStateException("Projection indisponible")
            mp.registerCallback(callback, handler)
            callbackRegistered = true

            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)

            val imageReader = ImageReader.newInstance(
                metrics.widthPixels, metrics.heightPixels, PixelFormat.RGBA_8888, 2
            )
            reader = imageReader
            display = mp.createVirtualDisplay(
                "passerelle-screen-capture",
                metrics.widthPixels,
                metrics.heightPixels,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader.surface,
                null,
                handler
            )
            handler.postDelayed({ readImage(metrics.widthPixels, metrics.heightPixels) }, 500)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur pendant la capture", e)
            toast("Impossible de capturer l'écran.")
            releaseCapture()
            stopSelfSafely()
        }
        return START_NOT_STICKY
    }

    private fun readImage(width: Int, height: Int) {
        val image = try { reader?.acquireLatestImage() } catch (_: Exception) { null }
        if (image == null) {
            toast("Aucune image lisible. Réessaie.")
            releaseCapture()
            stopSelfSafely()
            return
        }

        val bitmap = try { imageToBitmap(image, width, height) }
        catch (e: Exception) {
            Log.e(TAG, "Conversion image impossible", e)
            null
        } finally {
            image.close()
        }

        releaseCapture()
        if (bitmap == null) {
            toast("Erreur de lecture de l'écran.")
            stopSelfSafely()
            return
        }

        scope.launch {
            try {
                val original = TextRecognizer.recognize(bitmap)
                if (original.isBlank()) {
                    toast("Aucun texte détecté.")
                } else {
                    val language = PreferencesRepository(this@CaptureService).getTargetLanguage()
                    val translated = OnDeviceTranslator.translateIfNeeded(original, language)
                    val output = translated ?: original
                    Toast.makeText(
                        applicationContext,
                        output.take(3500),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "OCR/traduction impossible", e)
                toast("La reconnaissance ou la traduction a échoué.")
            } finally {
                bitmap.recycle()
                stopSelfSafely()
            }
        }
    }

    private fun imageToBitmap(image: Image, width: Int, height: Int): Bitmap {
        val plane = image.planes[0]
        val rowPadding = plane.rowStride - plane.pixelStride * width
        val padded = Bitmap.createBitmap(
            width + rowPadding / plane.pixelStride,
            height,
            Bitmap.Config.ARGB_8888
        )
        return try {
            padded.copyPixelsFromBuffer(plane.buffer)
            Bitmap.createBitmap(padded, 0, 0, width, height)
        } finally {
            padded.recycle()
        }
    }

    private fun releaseCapture() {
        handler.removeCallbacksAndMessages(null)
        runCatching { display?.release() }
        display = null
        runCatching { reader?.close() }
        reader = null
        projection?.let {
            if (callbackRegistered) {
                runCatching { it.unregisterCallback(callback) }
                callbackRegistered = false
            }
            runCatching { it.stop() }
        }
        projection = null
    }

    private fun toast(message: String) {
        handler.post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun stopSelfSafely() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onDestroy() {
        releaseCapture()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PasserelleCapture"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
    }
}
