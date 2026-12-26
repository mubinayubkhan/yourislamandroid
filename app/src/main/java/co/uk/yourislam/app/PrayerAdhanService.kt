package co.uk.yourislam.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class PrayerAdhanService:Service() {
    private var player:MediaPlayer?=null
    override fun onCreate(){super.onCreate();val manager=getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26 && manager.getNotificationChannel(CHANNEL)==null)manager.createNotificationChannel(NotificationChannel(CHANNEL,"Adhan playback",NotificationManager.IMPORTANCE_LOW).apply{setSound(null,null)})
    }
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        val notification:Notification=NotificationCompat.Builder(this,CHANNEL).setSmallIcon(R.mipmap.ic_yourislam).setContentTitle("YourIslam").setContentText("Playing Adhan").setOngoing(true).build()
        startForeground(7102,notification)
        try {
            player?.release()
            player=MediaPlayer.create(this,R.raw.qibla_adhan)?.apply{setOnCompletionListener{stopSelf();it.release();player=null};start()}
            if(player==null)stopSelf()
        }catch(_:Exception){stopSelf()}
        return START_NOT_STICKY
    }
    override fun onDestroy(){player?.release();player=null;super.onDestroy()}
    override fun onBind(intent:Intent?):IBinder?=null
    companion object {
        private const val CHANNEL="yourislam_adhan_playback"
        fun start(context:Context){try{val i=Intent(context,PrayerAdhanService::class.java);if(Build.VERSION.SDK_INT>=26)context.startForegroundService(i)else context.startService(i)}catch(_:Exception){}}
    }
}