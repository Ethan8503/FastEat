const {initializeApp,applicationDefault}=require('firebase-admin/app');
const {getAuth}=require('firebase-admin/auth');
initializeApp({credential:applicationDefault()});
(async()=>{if(!process.argv[2])throw Error('Indica correo del administrador');const user=await getAuth().getUserByEmail(process.argv[2]);await getAuth().setCustomUserClaims(user.uid,{...user.customClaims,admin:true});console.log('Rol asignado');})().catch(e=>{console.error(e);process.exitCode=1});
