const {onDocumentUpdated}=require('firebase-functions/v2/firestore');
const {initializeApp}=require('firebase-admin/app');
const {getFirestore}=require('firebase-admin/firestore');
const {getMessaging}=require('firebase-admin/messaging');
initializeApp();
exports.orderReady=onDocumentUpdated('ordenes/{id}',async event=>{
 const before=event.data.before.data(), after=event.data.after.data();
 if(before.estatus==='listo'||after.estatus!=='listo')return;
 const user=await getFirestore().doc(`users/${after.usuario_id}`).get();
 if(user.data()?.token) await getMessaging().send({token:user.data().token,notification:{title:'FastEat',body:'Tu pedido está listo para recoger'},android:{priority:'high',notification:{channelId:'orders'}}});
});
