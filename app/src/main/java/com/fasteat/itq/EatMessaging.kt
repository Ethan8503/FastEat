package com.fasteat.itq
import android.app.Notification
import android.app.NotificationManager
import android.Manifest
import android.content.pm.PackageManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
class EatMessaging: FirebaseMessagingService() {
 override fun onNewToken(token:String) { FirebaseAuth.getInstance().currentUser?.uid?.let { FirebaseFirestore.getInstance().collection("users").document(it).set(mapOf("token" to token),SetOptions.merge()) } }
 override fun onMessageReceived(message:RemoteMessage) {
  if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return
  val n=Notification.Builder(this,"orders").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(message.notification?.title?:"FastEat").setContentText(message.notification?.body?:"Tu pedido está listo").setAutoCancel(true).build()
  getSystemService(NotificationManager::class.java).notify(1,n)
 }
}
