package co.uk.yourislam.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val launchHome = Runnable {
        if (!isFinishing && !isDestroyed) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 27, 25)
        window.navigationBarColor = android.graphics.Color.rgb(9, 27, 25)
        val splash = ImageView(this).apply {
            setImageResource(R.drawable.yourislam_splash)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "YourIslam — Connect to your Masjid"
        }
        setContentView(splash)
        handler.postDelayed(launchHome, 2500L)
    }

    override fun onDestroy() {
        handler.removeCallbacks(launchHome)
        super.onDestroy()
    }
}
