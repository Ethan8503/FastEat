
package com.fasteat.itq

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("orders", "Pedidos", NotificationManager.IMPORTANCE_HIGH))
        val configured = FirebaseApp.initializeApp(this) != null
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary=Color(0xFFB74700), secondary=Color(0xFF795548))) {
            Surface(Modifier.fillMaxSize()) { if(configured) EatApp(this) else Column(Modifier.padding(24.dp)) { Text("FastEat", style=MaterialTheme.typography.headlineLarge); Text("Falta google-services.json. Consulta README.md para configurar Firebase.") } }
        } }
    }
}
data class Food(val id:String, val name:String, val description:String, val cents:Long, val photo:String, val category:String, val available:Boolean)
data class Order(val id:String, val status:String, val total:Long, val summary:String)
fun money(cents:Long) = "$" + String.format(java.util.Locale.US,"%.2f",cents/100.0)

@Composable fun EatApp(ctx: Context) {
    val auth = remember { FirebaseAuth.getInstance() }; val db = remember { FirebaseFirestore.getInstance() }
    var uid by remember { mutableStateOf(auth.currentUser?.uid) }; var admin by remember { mutableStateOf(false) }; var ready by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }; var pass by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Menú") }; var foods by remember { mutableStateOf(emptyList<Food>()) }; var orders by remember { mutableStateOf(emptyList<Order>()) }
    val cart = remember { mutableStateMapOf<String,Int>() }; var busy by remember { mutableStateOf(false) }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { msg = "Permiso actualizado. Presiona confirmar nuevamente." }
    DisposableEffect(Unit) { val listener = FirebaseAuth.AuthStateListener { uid=it.currentUser?.uid }; auth.addAuthStateListener(listener); onDispose { auth.removeAuthStateListener(listener) } }
    LaunchedEffect(uid) {
        ready=false; admin=false; cart.clear(); foods=emptyList(); orders=emptyList(); tab="Menú"
        val user=uid
        if(user!=null) auth.currentUser?.getIdToken(true)?.addOnSuccessListener { token ->
if(uid==user) { admin=token.claims["admin"]==true; ready=true
    FirebaseMessaging.getInstance().token.addOnSuccessListener { t -> db.collection("users").document(user).set(mapOf("token" to t), com.google.firebase.firestore.SetOptions.merge()) }
    if(Build.VERSION.SDK_INT>=33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
}
}?.addOnFailureListener { msg=it.localizedMessage ?: "Error de sesión" }
}
DisposableEffect(uid,ready,admin) {
    val user=uid
    if(user==null || !ready) onDispose {} else {
        val a=db.collection("menu_items").addSnapshotListener { s,e -> if(e!=null) msg=e.message ?: "Error de menú" else foods=s?.documents?.map { d -> Food(d.id,d.getString("nombre")?:"",d.getString("descripcion")?:"",d.getLong("precio_centavos")?:0,d.getString("foto_url")?:"",d.getString("categoria")?:"",d.getBoolean("disponible")?:false) } ?: emptyList() }
        val q=if(admin) db.collection("ordenes") else db.collection("ordenes").whereEqualTo("usuario_id",user)
        val b=q.addSnapshotListener { snapshot, error ->
            if (error != null) {
                msg = error.message ?: "Error de pedidos"
            } else if (snapshot != null) {
                // Un cambio MODIFIED indica que el pedido ya existía: no avisa por pedidos antiguos al iniciar sesión.
                if (!admin) {
                    snapshot.documentChanges.forEach { change ->
                        if (change.type == DocumentChange.Type.MODIFIED &&
                            change.document.getString("estatus") == "listo" &&
                            !snapshot.metadata.isFromCache) {
                            mostrarAvisoPedidoListo(ctx, change.document.id)
                        }
                    }
                }
                orders = snapshot.documents.sortedByDescending { it.getTimestamp("timestamp") }
                    .map { d -> Order(d.id, d.getString("estatus") ?: "", d.getLong("total_centavos") ?: 0, d.getString("resumen") ?: "") }
            }
        }
        onDispose { a.remove(); b.remove() }
    }
}
Column(Modifier.fillMaxSize().padding(16.dp)) {
    Text("FastEat · ITQ", style=MaterialTheme.typography.headlineMedium, color=MaterialTheme.colorScheme.primary)
    if(msg.isNotBlank()) Text(msg, color=MaterialTheme.colorScheme.primary)
    if(uid==null) {
        OutlinedTextField(email,{email=it},label={Text("Correo")},singleLine=true)
        OutlinedTextField(pass,{pass=it},label={Text("Contraseña")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
        Button(onClick={auth.signInWithEmailAndPassword(email.trim(),pass).addOnFailureListener { msg=it.message?:"Error" }}) { Text("Iniciar sesión") }
        OutlinedButton(onClick={auth.createUserWithEmailAndPassword(email.trim(),pass).addOnFailureListener { msg=it.message?:"Error" }}) { Text("Registrarme") }
    } else if(!ready) { Text("Cargando sesión…"); TextButton(onClick={auth.signOut()}){Text("Salir")} } else {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text(if(admin) "Cafetería" else "Estudiante"); TextButton(onClick={auth.signOut();msg=""}) {Text("Salir")} }
        Row { (if(admin) listOf("Menú","Pedidos") else listOf("Menú","Carrito","Pedidos")).forEach { t -> TextButton(onClick={tab=t;msg=""}) { Text(t) } } }
        when(tab) {
            "Menú" -> Column(Modifier.weight(1f)) {
                if(admin) FoodEditor(db){msg=it}
                LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) { items(foods.filter { admin || it.available },key={it.id}) { f -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    val imagenLocal = if (f.id == "hamburguesa_01") R.drawable.hamburguesa else null
                    if (imagenLocal != null || (f.photo.isNotBlank() && f.photo != "vacio")) {
                        AsyncImage(model=imagenLocal ?: f.photo,contentDescription=f.name,modifier=Modifier.fillMaxWidth().height(150.dp))
                    }
                    Text(f.name,style=MaterialTheme.typography.titleLarge); Text("${f.category} · ${money(f.cents)}"); Text(f.description)
                    if(admin) Text("ID: ${f.id}"); if(admin) Row { TextButton(onClick={db.collection("menu_items").document(f.id).update("disponible",!f.available).addOnFailureListener{msg=it.message?:"Error"}}){Text(if(f.available) "Ocultar" else "Activar")}; TextButton(onClick={db.collection("menu_items").document(f.id).delete().addOnFailureListener{msg=it.message?:"Error"}}){Text("Eliminar")} } else Button(onClick={cart[f.id]=((cart[f.id]?:0)+1).coerceAtMost(20)}) {Text("Agregar · ${cart[f.id]?:0}")}
                } } } }
            }
            "Carrito" -> {
                val selected=foods.filter { (cart[it.id]?:0)>0 && it.available }; val total=selected.sumOf { it.cents*(cart[it.id]?:0) }
                LazyColumn(Modifier.weight(1f)) { items(selected,key={it.id}) { f -> Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text("${f.name} × ${cart[f.id]}"); TextButton(onClick={cart[f.id]=((cart[f.id]?:1)-1).coerceAtLeast(0)}){Text("Quitar")} } } }
                Text("Total: ${money(total)}")
                Button(enabled=selected.isNotEmpty()&&!busy,onClick={
                    if(ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION)) else {
                        busy=true
                        try { LocationServices.getFusedLocationProviderClient(ctx).getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY,CancellationTokenSource().token).addOnSuccessListener { loc ->
                            if(loc==null) {busy=false;msg="No se obtuvo GPS. Activa ubicación."} else db.collection("config").document("campus").get().addOnSuccessListener { config ->
                                val lat=config.getDouble("lat"); val lng=config.getDouble("lng"); val distance=FloatArray(1)
                                if(lat==null || lng==null) {busy=false;msg="Configura las coordenadas del campus."} else {
                                    Location.distanceBetween(loc.latitude,loc.longitude,lat,lng,distance)
                                    if(distance[0]>3000) {busy=false;msg="Debes estar a menos de 3 km del campus."} else {
                                        val user=uid
                                        if(user==null){busy=false;msg="Sesión cerrada"} else db.collection("ordenes").add(mapOf("usuario_id" to user,"items" to selected.map{mapOf("id" to it.id,"nombre" to it.name,"cantidad" to cart[it.id],"precio_centavos" to it.cents)},"total_centavos" to total,"resumen" to selected.joinToString { "${it.name} x${cart[it.id]}" },"estatus" to "recibido","timestamp" to FieldValue.serverTimestamp())).addOnSuccessListener {cart.clear();busy=false;tab="Pedidos";msg="Pedido recibido"}.addOnFailureListener{busy=false;msg=it.message?:"Error"}
                                    }
                                }
                            }.addOnFailureListener{busy=false;msg=it.message?:"Error de configuración"}
                        }.addOnFailureListener{busy=false;msg=it.message?:"Error GPS"} } catch(e:SecurityException){busy=false;msg="Permiso de ubicación requerido"}
                    }
                }) {Text(if(busy) "Verificando…" else "Confirmar pedido")}
            }
            "Pedidos" -> LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) { items(orders,key={it.id}) { o -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text("Pedido ${o.id.takeLast(6)} · ${o.status}"); Text(o.summary); Text(money(o.total)); if(admin) { val next=mapOf("recibido" to "preparando","preparando" to "listo","listo" to "entregado")[o.status]; if(next!=null) Button(onClick={db.collection("ordenes").document(o.id).update("estatus",next).addOnFailureListener{msg=it.message?:"Error"}}){Text("Marcar $next")} } } } } }
        }
    }
}
}

@Composable fun FoodEditor(db:FirebaseFirestore, message:(String)->Unit) {
    var name by remember{mutableStateOf("")}; var desc by remember{mutableStateOf("")}; var price by remember{mutableStateOf("")}; var category by remember{mutableStateOf("")}; var id by remember{mutableStateOf("")}; var photo by remember{mutableStateOf("")}; var uploading by remember{mutableStateOf(false)}; var expanded by remember{mutableStateOf(false)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){ uri -> if(uri!=null){ uploading=true; val ref=FirebaseStorage.getInstance().reference.child("menu/${java.util.UUID.randomUUID()}"); ref.putFile(uri).continueWithTask { task -> if(!task.isSuccessful) throw task.exception ?: IllegalStateException("Error de subida"); ref.downloadUrl }.addOnSuccessListener{photo=it.toString();uploading=false}.addOnFailureListener{uploading=false;message(it.message?:"Error de foto")} } }
    TextButton(onClick={expanded=!expanded}){Text(if(expanded) "Cerrar editor" else "Agregar / editar producto")}
    if(expanded){ Column(Modifier.heightIn(max=300.dp).then(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()))) {
        OutlinedTextField(id,{id=it},label={Text("ID existente para editar (opcional)")}); OutlinedTextField(name,{name=it},label={Text("Nombre")}); OutlinedTextField(desc,{desc=it},label={Text("Descripción e ingredientes")}); OutlinedTextField(price,{price=it},label={Text("Precio MXN")}); OutlinedTextField(category,{category=it},label={Text("Categoría")}); OutlinedTextField(photo,{photo=it},label={Text("URL de foto")}); TextButton(onClick={picker.launch("image/*")}){Text("Subir foto")}
        Button(enabled=!uploading,onClick={ val cents=price.toBigDecimalOrNull()?.movePointRight(2)?.toLong(); if(name.isBlank()||cents==null||cents<=0||id.contains('/')) message("Verifica nombre, precio e ID") else { val ref=if(id.isBlank()) db.collection("menu_items").document() else db.collection("menu_items").document(id.trim()); ref.set(mapOf("nombre" to name,"descripcion" to desc,"precio_centavos" to cents,"categoria" to category,"foto_url" to photo,"disponible" to true)).addOnSuccessListener{message("Guardado: ${ref.id}");expanded=false}.addOnFailureListener{message(it.message?:"Error")} } }){Text("Guardar")}
    } }
}



// Aviso local: requiere que la app esté ejecutándose y escuchando cambios de Firestore.
private fun mostrarAvisoPedidoListo(ctx: Context, pedidoId: String) {
    if (Build.VERSION.SDK_INT >= 33 &&
        ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val manager = ctx.getSystemService(NotificationManager::class.java)
    val notification = android.app.Notification.Builder(ctx, "orders")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("FastEat · ¡Tu pedido está listo!")
        .setContentText("Tu pedido está listo para recoger en la cafetería del ITQ.")
        .setAutoCancel(true)
        .build()
    manager.notify(pedidoId.hashCode(), notification)
}
