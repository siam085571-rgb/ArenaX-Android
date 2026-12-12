package com.arenax.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.Interceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

private val ComponentActivity.dataStore by preferencesDataStore("arenax_session")
private val TOKEN = stringPreferencesKey("access_token")
private val BG=Color(0xFF080B16); private val PANEL=Color(0xFF141B2D); private val CYAN=Color(0xFF35D7FF); private val TXT=Color(0xFFF4F7FF)
data class AuthBody(val email:String,val password:String,@SerializedName("display_name") val displayName:String?=null)
data class User(val id:Int,@SerializedName("display_name") val name:String,val email:String,val role:String)
data class AuthResult(@SerializedName("access_token") val token:String,val user:User)
data class Tournament(val id:Int,val title:String,val game:String,val mode:String,@SerializedName("date_label") val date:String,@SerializedName("entry_fee_label") val fee:String="৳0",@SerializedName("entry_fee") val entryFee:Int=0,@SerializedName("prize_pool") val prize:Int=0,val status:String,val liveUrl:String="")
data class Notice(val id:Int,val title:String,val body:String)
data class PaymentSettings(val enabled:Boolean,val method_name:String,val receiver_account:String,val instructions:String)
interface Api {
 @POST("api/auth/login") suspend fun login(@Body body:AuthBody):AuthResult
 @POST("api/auth/register") suspend fun register(@Body body:AuthBody):AuthResult
 @GET("api/auth/me") suspend fun me():User
 @GET("api/tournaments") suspend fun tournaments():List<Tournament>
 @GET("api/announcements") suspend fun announcements():List<Notice>
 @GET("api/registrations") suspend fun registrations():List<Map<String,Any?>>
 @GET("api/notifications") suspend fun notifications():List<Map<String,Any?>>
 @POST("api/notifications/read-all") suspend fun readAll():Map<String,Any?>
 @GET("api/payments/settings") suspend fun paymentSettings():PaymentSettings
 @GET("api/payments/mine") suspend fun myPayments():List<Map<String,Any?>>
 @POST("api/payments") suspend fun submitPayment(@Body body:Map<String,Any?>):Map<String,Any?>
 @POST("api/tournaments/{id}/register") suspend fun registerTournament(@Path("id") id:Int):Map<String,Any?>
 @GET("api/teams/invitations") suspend fun invitations():List<Map<String,Any?>>
 @POST("api/teams/invitations/{id}") suspend fun decideInvite(@Path("id") id:Int,@Body body:Map<String,Any?>):Map<String,Any?>
 @GET("api/tournaments/{id}/participants") suspend fun participants(@Path("id") id:Int):List<Map<String,Any?>>
 @GET("api/tournaments/{id}/community") suspend fun community(@Path("id") id:Int):Map<String,Any?>
 @POST("api/tournaments/{id}/teams") suspend fun createTeam(@Path("id") id:Int,@Body body:Map<String,Any?>):Map<String,Any?>
 @POST("api/teams/{id}/invite") suspend fun invite(@Path("id") id:Int,@Body body:Map<String,Any?>):Map<String,Any?>
 @POST("api/tournaments/{id}/chat") suspend fun sendChat(@Path("id") id:Int,@Body body:Map<String,Any?>):Map<String,Any?>
 @PATCH("api/profile") suspend fun updateProfile(@Body body:Map<String,Any?>):User
 @GET("api/leaderboard") suspend fun leaderboard():List<Map<String,Any?>>
 @GET("api/site/community-link") suspend fun communityLink():Map<String,Any?>
 @GET("api/support") suspend fun supportHistory():List<Map<String,Any?>>
 @POST("api/support") suspend fun sendSupport(@Body body:Map<String,Any?>):Map<String,Any?>
 // Admin APIs
 @GET("api/admin/stats") suspend fun adminStats():Map<String,Any?>
 @GET("api/admin/payments") suspend fun adminPayments():List<Map<String,Any?>>
 @PATCH("api/admin/payments/{id}") suspend fun reviewPayment(@Path("id") id:Int,@Body body:Map<String,Any?>):Map<String,Any?>
 @POST("api/admin/tournaments") suspend fun adminCreateTournament(@Body body:Map<String,Any?>):Map<String,Any?>
 @PUT("api/admin/tournaments/{id}") suspend fun adminUpdateTournament(@Path("id") id:Int,@Body body:Map<String,Any?>):Map<String,Any?>
 @POST("api/admin/announcements") suspend fun adminAnnouncement(@Body body:Map<String,Any?>):Map<String,Any?>
 @GET("api/admin/support") suspend fun adminSupport():List<Map<String,Any?>>
 @POST("api/admin/support/{id}") suspend fun adminReply(@Path("id") id:Int,@Body body:Map<String,Any?>):Map<String,Any?>
 @GET("api/admin/payment-settings") suspend fun adminPaymentSettings():PaymentSettings
 @PUT("api/admin/payment-settings") suspend fun savePaymentSettings(@Body body:Map<String,Any?>):Map<String,Any?>
 @PUT("api/admin/community-link") suspend fun saveCommunityLink(@Body body:Map<String,Any?>):Map<String,Any?>
}
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{ArenaXApp()}}}

@Composable fun ArenaXApp(){
 val ctx= LocalContext.current as ComponentActivity; val scope= rememberCoroutineScope(); var token by remember{mutableStateOf<String?>(null)}; var user by remember{mutableStateOf<User?>(null)}; var page by remember{mutableStateOf("home")}; var busy by remember{mutableStateOf(false)}; var message by remember{mutableStateOf("")}; var tournaments by remember{mutableStateOf(emptyList<Tournament>())}; var notices by remember{mutableStateOf(emptyList<Notice>())}
 val api=remember(token){val c=OkHttpClient.Builder().addInterceptor(Interceptor{chain->val r=chain.request().newBuilder().apply{token?.let{header("Authorization","Bearer $it")}}.build();chain.proceed(r)}).build();Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL).client(c).addConverterFactory(GsonConverterFactory.create()).build().create(Api::class.java)}
 suspend fun refresh(){tournaments=api.tournaments();notices=api.announcements()}
 LaunchedEffect(Unit){token=ctx.dataStore.data.first()[TOKEN]}
 LaunchedEffect(token){if(token!=null)try{user=api.me();refresh()}catch(e:Exception){message=e.message?:"Server connection failed"}}
 MaterialTheme(colorScheme=darkColorScheme(primary=CYAN,background=BG,surface=PANEL,onSurface=TXT)){
  Surface(Modifier.fillMaxSize(),color=BG){if(token==null)AuthScreen(busy,message,{email,pw,name,reg->scope.launch{busy=true;message="";try{val a=if(reg)api.register(AuthBody(email,pw,name))else api.login(AuthBody(email,pw));token=a.token;user=a.user;ctx.dataStore.edit{it[TOKEN]=a.token};refresh()}catch(e:Exception){message=errText(e)};busy=false}})
  else Column(Modifier.fillMaxSize()){
   Row(Modifier.fillMaxWidth().background(PANEL).padding(16.dp),verticalAlignment=Alignment.CenterVertically){Text("Arena",fontSize=25.sp,fontWeight=FontWeight.Black,color=TXT);Text("X",fontSize=25.sp,fontWeight=FontWeight.Black,color=CYAN);Spacer(Modifier.weight(1f));Text(user?.name?:"Player",color=TXT)}
   LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal=14.dp)){
    item{Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("home" to "Home","events" to "Tournaments","notice" to "Notices","more" to "More").forEach{(k,l)->FilterChip(selected=page==k,onClick={page=k},label={Text(l)})}}}
    when(page){
     "home"->{item{Text("YOUR ESPORTS ARENA",color=CYAN,fontWeight=FontWeight.Bold);Text("Compete. Connect. Win.",color=TXT,fontSize=25.sp,fontWeight=FontWeight.ExtraBold);Section("Featured tournaments")};items(tournaments.take(5)){TournamentCard(it){if(it.liveUrl.isNotBlank())openUrl(ctx,it.liveUrl)else{page="events"}}};item{Section("Latest notices")};items(notices.take(3)){NoticeCard(it)} }
     "events"->{item{Section("TOURNAMENTS");Text("Upcoming • Live • Completed",color=Color.LightGray)};items(tournaments){t->TournamentCard(t){page="event_${t.id}"}}}
     "notice"->{item{Section("ANNOUNCEMENTS")};items(notices){NoticeCard(it)}}
     "more"->{item{Section("PLAYER HUB")};item{MenuButton("💳  Payments", "payments"){page="payments"}};item{MenuButton("👥  Team invitations", "teams"){page="teams"}};item{MenuButton("🔔  Notifications", "notifications"){page="notifications"}};item{MenuButton("💬  Support", "support"){page="support"}};item{MenuButton("🏆  Leaderboard", "leaderboard"){page="leaderboard"}};item{MenuButton("▶ YouTube Community", "community"){page="community"}};item{MenuButton("👤  Profile", "profile"){page="profile"}};if(user?.role=="admin"){item{Section("ADMIN CONTROL")};item{MenuButton("Admin dashboard", "admin"){page="admin"}}}}
     "profile"->{item{ProfilePanel(user!!,{name->scope.launch{try{user=api.updateProfile(mapOf("display_name" to name));message="Profile updated"}catch(e:Exception){message=errText(e)}}},{scope.launch{ctx.dataStore.edit{it.remove(TOKEN)};token=null;user=null;page="home"}})}}
     "payments"->{item{PaymentsPanel(api,{message=it})}}
     "teams"->{item{TeamPanel(api,{message=it})}}
     "notifications"->{item{NotificationPanel(api,{message=it})}}
     "support"->{item{SupportPanel(api,{message=it})}}
     "leaderboard"->{item{LeaderboardPanel(api)}}
     "community"->{item{CommunityLinkPanel(api)}}
     "admin"->{item{AdminPanel(api,tournaments,{message=it},{scope.launch{refresh()}})}}
     else->{val id=page.removePrefix("event_").toIntOrNull();val t=tournaments.firstOrNull{it.id==id};if(t!=null)item{EventPanel(api,t,{message=it},{url->openUrl(ctx,url)})}else item{Text("Tournament not found",color=TXT)}}
    }
   }
   if(message.isNotBlank())Row(Modifier.fillMaxWidth().background(PANEL).padding(9.dp),verticalAlignment=Alignment.CenterVertically){Text(message,color=if(message.contains("fail",true)||message.contains("error",true))Color(0xFFFF9292) else CYAN,modifier=Modifier.weight(1f),fontSize=12.sp);TextButton(onClick={message=""}){Text("OK")}}
  }}
 }
}

@Composable fun AuthScreen(busy:Boolean,error:String,onSubmit:(String,String,String,Boolean)->Unit){var reg by remember{mutableStateOf(false)};var name by remember{mutableStateOf("")};var email by remember{mutableStateOf("")};var pass by remember{mutableStateOf("")};Column(Modifier.fillMaxSize().background(BG).padding(24.dp),verticalArrangement=Arrangement.Center){Text("ArenaX",fontSize=42.sp,fontWeight=FontWeight.Black,color=CYAN);Text("YOUR ESPORTS ARENA",color=TXT,fontWeight=FontWeight.Bold);Spacer(Modifier.height(25.dp));if(reg)Field("Display name",name,{name=it});Field("Email",email,{email=it},KeyboardType.Email);Field("Password",pass,{pass=it},password=true);if(error.isNotBlank())Text(error,color=Color(0xFFFF9292));Button(onClick={onSubmit(email.trim(),pass,name.trim(),reg)},enabled=!busy&&email.isNotBlank()&&pass.length>=8&&(!reg||name.length>=2),modifier=Modifier.fillMaxWidth()){Text(if(busy)"Please wait…" else if(reg)"Create account" else "Sign in")};TextButton(onClick={reg=!reg}){Text(if(reg)"Already registered? Sign in" else "Create account",color=TXT)}}}
@Composable fun Field(label:String,value:String,onChange:(String)->Unit,type:KeyboardType=KeyboardType.Text,password:Boolean=false){OutlinedTextField(value,onChange,label={Text(label)},modifier=Modifier.fillMaxWidth().padding(vertical=4.dp),keyboardOptions=KeyboardOptions(keyboardType=type),visualTransformation=if(password)PasswordVisualTransformation()else androidx.compose.ui.text.input.VisualTransformation.None,singleLine=true)}
@Composable fun Section(s:String){Spacer(Modifier.height(15.dp));Text(s,color=CYAN,fontSize=19.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(7.dp))}
@Composable fun TournamentCard(t:Tournament,onClick:()->Unit){Card(Modifier.fillMaxWidth().padding(vertical=6.dp).clickable{onClick()},colors=CardDefaults.cardColors(containerColor=PANEL),shape=RoundedCornerShape(17.dp)){Column(Modifier.padding(15.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(t.game.uppercase(),color=CYAN,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Text(t.status.uppercase(),color=if(t.status=="live")Color(0xFFFF7373)else if(t.status=="completed")Color.LightGray else Color(0xFF8CE6B1),fontWeight=FontWeight.Bold,fontSize=11.sp)};Text(t.title,color=TXT,fontSize=19.sp,fontWeight=FontWeight.Bold);Text("${t.mode} • ${t.date}",color=Color.LightGray);Spacer(Modifier.height(8.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Entry: ${t.fee}",color=TXT);Text("Prize: ৳${t.prize}",color=CYAN,fontWeight=FontWeight.Bold)};Text(if(t.status=="completed")"Tournament completed" else if(t.status=="live")"▶ Watch live / Open details" else "View details & join",color=CYAN,modifier=Modifier.padding(top=9.dp))}}}
@Composable fun NoticeCard(n:Notice){Card(Modifier.fillMaxWidth().padding(vertical=5.dp),colors=CardDefaults.cardColors(containerColor=PANEL)){Column(Modifier.padding(14.dp)){Text(n.title,color=CYAN,fontWeight=FontWeight.Bold);Text(n.body,color=TXT)}}}
@Composable fun MenuButton(label:String,tag:String,onClick:()->Unit){Card(Modifier.fillMaxWidth().padding(vertical=4.dp).clickable{onClick()},colors=CardDefaults.cardColors(containerColor=PANEL)){Text(label,Modifier.padding(16.dp),color=TXT,fontWeight=FontWeight.SemiBold)}}
@Composable fun ActionButton(label:String,onClick:()->Unit,enabled:Boolean=true){Button(onClick=onClick,enabled=enabled,modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)){Text(label)}}
fun errText(e:Exception):String{val raw=(e as? retrofit2.HttpException)?.response()?.errorBody()?.string();return raw?.let{try{org.json.JSONObject(it).optString("detail",it)}catch(_:Exception){it}}?:e.message?:"Request failed"}
fun openUrl(ctx:android.content.Context,url:String){try{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}catch(_:Exception){}}

@Composable fun EventPanel(api:Api,t:Tournament,onMessage:(String)->Unit,open:(String)->Unit){
 val scope= rememberCoroutineScope(); var settings by remember{mutableStateOf<PaymentSettings?>(null)};var paymentOpen by remember{mutableStateOf(false)};var trx by remember{mutableStateOf("")};var sender by remember{mutableStateOf("")};var method by remember{mutableStateOf("")};var authorized by remember{mutableStateOf(false)};var teamName by remember{mutableStateOf("")};var chat by remember{mutableStateOf("")};var community by remember{mutableStateOf<Map<String,Any?>?>(null)};var busy by remember{mutableStateOf(false)}
 LaunchedEffect(t.id){try{settings=api.paymentSettings()}catch(_:Exception){};try{community=api.community(t.id)}catch(_:Exception){}}
 Section(t.title);Text("${t.game} • ${t.mode} • ${t.date}",color=TXT);Text("Entry fee: ${t.fee} | Prize: ৳${t.prize}",color=CYAN)
 if(t.status=="live"&&t.liveUrl.isNotBlank())ActionButton("▶ Watch tournament live",{open(t.liveUrl)})
 if(t.status=="completed"||t.status=="cancelled")Text("This tournament is closed. Joining and payment are disabled.",color=Color.LightGray)
 else if(t.entryFee<=0)ActionButton("Join tournament",{scope.launch{busy=true;try{val r=api.registerTournament(t.id);onMessage(r["message"].toString())}catch(e:Exception){onMessage(errText(e))};busy=false}},!busy)
 else ActionButton("Pay entry fee / Register",{paymentOpen=true})
 if(paymentOpen){Section("PAYMENT DETAILS");Text(settings?.instructions?:"Loading payment instructions…",color=TXT);Text("Method: ${settings?.method_name?:"—"} • Receiver: ${settings?.receiver_account?:"—"}",color=CYAN);Field("Payment method",method.ifBlank{settings?.method_name?:""},{method=it});Field("Sender account",sender,{sender=it});Field("Transaction ID",trx,{trx=it});Row(verticalAlignment=Alignment.CenterVertically){Checkbox(authorized,{authorized=it});Text("Payment is authorized by my parent/guardian or account holder",color=TXT,fontSize=12.sp)};ActionButton("Submit payment for admin review",{scope.launch{busy=true;try{val r=api.submitPayment(mapOf("tournament_id" to t.id,"method" to method.ifBlank{settings?.method_name?:"Manual payment"},"sender_account" to sender,"transaction_id" to trx,"guardian_authorized" to authorized));onMessage(r["message"].toString());paymentOpen=false}catch(e:Exception){onMessage(errText(e))};busy=false}},!busy&&trx.length>=5&&authorized&&settings?.enabled==true)}
 Section("TOURNAMENT COMMUNITY");val team=community?.get("team") as? Map<*,*>;if(team!=null){Text("Team: ${team["name"]}",color=CYAN);Text("Members: ${team["members"]}",color=TXT);var targetId by remember{mutableStateOf("")};Field("Invite approved participant User ID",targetId,{targetId=it},KeyboardType.Number);ActionButton("Send team invitation",{scope.launch{try{val r=api.invite((team["id"] as Number).toInt(),mapOf("user_id" to (targetId.toIntOrNull()?:-1)));onMessage(r["message"].toString())}catch(e:Exception){onMessage(errText(e))}}},targetId.toIntOrNull()!=null)}else{Field("Create team name",teamName,{teamName=it});ActionButton("Create team",{scope.launch{busy=true;try{val r=api.createTeam(t.id,mapOf("tournament_id" to t.id,"name" to teamName));onMessage(r["message"].toString());community=api.community(t.id)}catch(e:Exception){onMessage(errText(e))};busy=false}},teamName.length>=2&&!busy)}
 (community?.get("notices") as? List<*>)?.forEach{val n=it as? Map<*,*>;if(n!=null)Text("📢 ${n["title"]}: ${n["body"]}",color=TXT,modifier=Modifier.padding(6.dp))};(community?.get("messages") as? List<*>)?.takeLast(20)?.forEach{val m=it as? Map<*,*>;if(m!=null)Text("${m["user"]}: ${m["body"]}",color=TXT,modifier=Modifier.padding(4.dp))};Field("Write community message",chat,{chat=it});ActionButton("Send chat",{scope.launch{busy=true;try{api.sendChat(t.id,mapOf("body" to chat));chat="";community=api.community(t.id)}catch(e:Exception){onMessage(errText(e))};busy=false}},chat.isNotBlank()&&!busy)
}

@Composable fun PaymentsPanel(api:Api,onMessage:(String)->Unit){var rows by remember{mutableStateOf<List<Map<String,Any?>>>(emptyList())};LaunchedEffect(Unit){try{rows=api.myPayments()}catch(e:Exception){onMessage(errText(e))}};Section("MY PAYMENTS");if(rows.isEmpty())Text("No payment history yet.",color=Color.LightGray);rows.forEach{Text("${it["tournament"]} • ৳${it["amount"]}\n${it["method"]} | TrxID: ${it["transaction_id"]}\nStatus: ${it["status"]} ${it["admin_note"]?:""}",color=TXT,modifier=Modifier.fillMaxWidth().background(PANEL,RoundedCornerShape(12.dp)).padding(12.dp))}}
@Composable fun TeamPanel(api:Api,onMessage:(String)->Unit){val scope= rememberCoroutineScope();var rows by remember{mutableStateOf<List<Map<String,Any?>>>(emptyList())};LaunchedEffect(Unit){try{rows=api.invitations()}catch(e:Exception){onMessage(errText(e))}};Section("TEAM INVITATIONS");if(rows.isEmpty())Text("No pending invitations.",color=Color.LightGray);rows.forEach{r->Text("${r["from"]} invited you to ${r["team"]}",color=TXT);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={scope.launch{try{api.decideInvite((r["id"] as Number).toInt(),mapOf("accept" to true));rows=api.invitations();onMessage("Invitation accepted")}catch(e:Exception){onMessage(errText(e))}}}){Text("Accept")};OutlinedButton(onClick={scope.launch{try{api.decideInvite((r["id"] as Number).toInt(),mapOf("accept" to false));rows=api.invitations()}catch(e:Exception){onMessage(errText(e))}}}){Text("Reject")}}}}
@Composable fun NotificationPanel(api:Api,onMessage:(String)->Unit){val scope= rememberCoroutineScope();var rows by remember{mutableStateOf<List<Map<String,Any?>>>(emptyList())};LaunchedEffect(Unit){try{rows=api.notifications()}catch(e:Exception){onMessage(errText(e))}};Section("NOTIFICATIONS");ActionButton("Mark all as read",{scope.launch{try{api.readAll();rows=api.notifications();onMessage("Notifications marked as read")}catch(e:Exception){onMessage(errText(e))}}});rows.forEach{Text("${it["title"]}\n${it["body"]}",color=TXT,modifier=Modifier.fillMaxWidth().background(PANEL,RoundedCornerShape(10.dp)).padding(12.dp))}}
@Composable fun SupportPanel(api:Api,onMessage:(String)->Unit){val scope= rememberCoroutineScope();var rows by remember{mutableStateOf<List<Map<String,Any?>>>(emptyList())};var body by remember{mutableStateOf("")};LaunchedEffect(Unit){try{rows=api.supportHistory()}catch(e:Exception){onMessage(errText(e))}};Section("SUPPORT CHAT");rows.forEach{Text("${it["sender_role"]}: ${it["body"]}",color=TXT,modifier=Modifier.padding(5.dp))};Field("Write to support",body,{body=it});ActionButton("Send message",{scope.launch{try{api.sendSupport(mapOf("body" to body));body="";rows=api.supportHistory();onMessage("Message sent")}catch(e:Exception){onMessage(errText(e))}}},body.isNotBlank())}
@Composable fun LeaderboardPanel(api:Api){var rows by remember{mutableStateOf<List<Map<String,Any?>>>(emptyList())};LaunchedEffect(Unit){try{rows=api.leaderboard()}catch(_:Exception){}};Section("LEADERBOARD");rows.forEach{Text("#${it["placement"]} ${it["player_name"]} • ${it["points"]} pts • ${it["tournament"]}",color=TXT,modifier=Modifier.padding(7.dp))}}
@Composable fun ProfilePanel(user:User,onSave:(String)->Unit,onLogout:()->Unit){var name by remember{mutableStateOf(user.name)};Section("MY PROFILE");Text("Account: ${user.email}\nRole: ${user.role}",color=TXT);Field("Display name",name,{name=it});ActionButton("Save profile",{onSave(name)},name.length>=2);ActionButton("Sign out",onLogout)}
@Composable fun AdminPanel(api:Api,tournaments:List<Tournament>,onMessage:(String)->Unit,onRefresh:()->Unit){
 val scope= rememberCoroutineScope()
 var stats by remember{mutableStateOf<Map<String,Any?>>(emptyMap())}
 var payments by remember{mutableStateOf<List<Map<String,Any?>>>(emptyList())}
 var support by remember{mutableStateOf<List<Map<String,Any?>>>(emptyList())}
 var title by remember{mutableStateOf("")}; var game by remember{mutableStateOf("Free Fire")}; var mode by remember{mutableStateOf("Squad")}; var date by remember{mutableStateOf("")}; var fee by remember{mutableStateOf("0")}; var prize by remember{mutableStateOf("0")}; var live by remember{mutableStateOf("")}
 var editId by remember{mutableStateOf("")}; var editStatus by remember{mutableStateOf("live")}; var editLive by remember{mutableStateOf("")}; var noticeTitle by remember{mutableStateOf("")}; var noticeBody by remember{mutableStateOf("")}; var payMethod by remember{mutableStateOf("")}; var receiver by remember{mutableStateOf("")}; var instructions by remember{mutableStateOf("")}; var enabled by remember{mutableStateOf(false)}; var communityUrl by remember{mutableStateOf("")}; var replyText by remember{mutableStateOf("")}
 LaunchedEffect(Unit){
  try{stats=api.adminStats();payments=api.adminPayments();support=api.adminSupport();val p=api.adminPaymentSettings();payMethod=p.method_name;receiver=p.receiver_account;instructions=p.instructions;enabled=p.enabled;communityUrl=api.communityLink()["url"]?.toString()?:""}
  catch(e:Exception){onMessage(errText(e))}
 }
 Section("ADMIN DASHBOARD"); Text("Overview: $stats",color=TXT)
 Section("CREATE TOURNAMENT")
 Field("Tournament title",title,{title=it}); Field("Game",game,{game=it}); Field("Mode",mode,{mode=it}); Field("Date label",date,{date=it}); Field("Entry fee (৳)",fee,{fee=it},KeyboardType.Number); Field("Prize pool (৳)",prize,{prize=it},KeyboardType.Number); Field("YouTube Live URL (optional)",live,{live=it})
 ActionButton("Create upcoming tournament",{scope.launch{try{val r=api.adminCreateTournament(mapOf("title" to title,"game" to game,"mode" to mode,"date_label" to date,"entry_fee" to (fee.toIntOrNull()?:0),"prize_pool" to (prize.toIntOrNull()?:0),"status" to "upcoming","live_url" to live));onMessage(r["title"]?.toString()?:"Tournament created");onRefresh()}catch(e:Exception){onMessage(errText(e))}}},title.length>=3&&date.length>=3)
 Section("UPDATE TOURNAMENT STATUS / LIVE LINK")
 Field("Tournament ID",editId,{editId=it},KeyboardType.Number); Field("Status: upcoming / live / completed / cancelled",editStatus,{editStatus=it}); Field("YouTube Live URL",editLive,{editLive=it})
 ActionButton("Save tournament update",{scope.launch{try{val id=editId.toInt();val t=tournaments.firstOrNull{it.id==id}?:throw IllegalArgumentException("Tournament ID not found in current list");api.adminUpdateTournament(id,mapOf("title" to t.title,"game" to t.game,"mode" to t.mode,"date_label" to t.date,"entry_fee" to t.entryFee,"prize_pool" to t.prize,"status" to editStatus,"live_url" to editLive));onMessage("Tournament updated");onRefresh()}catch(e:Exception){onMessage(errText(e))}}},editId.toIntOrNull()!=null&&editStatus in listOf("upcoming","live","completed","cancelled"))
 Section("PUBLISH NOTICE"); Field("Notice title",noticeTitle,{noticeTitle=it}); Field("Notice body",noticeBody,{noticeBody=it})
 ActionButton("Publish notice",{scope.launch{try{api.adminAnnouncement(mapOf("title" to noticeTitle,"body" to noticeBody));onMessage("Announcement published")}catch(e:Exception){onMessage(errText(e))}}},noticeTitle.length>=3&&noticeBody.isNotBlank())
 Section("PAYMENT SETTINGS")
 Row(verticalAlignment=Alignment.CenterVertically){Switch(enabled,{enabled=it});Text("Manual payments enabled",color=TXT)}
 Field("Payment method",payMethod,{payMethod=it}); Field("Receiver account",receiver,{receiver=it}); Field("Instructions",instructions,{instructions=it})
 ActionButton("Save payment settings",{scope.launch{try{api.savePaymentSettings(mapOf("enabled" to enabled,"method_name" to payMethod,"receiver_account" to receiver,"instructions" to instructions));onMessage("Payment settings saved")}catch(e:Exception){onMessage(errText(e))}}},payMethod.length>=2&&instructions.length>=5)
 Section("YOUTUBE COMMUNITY LINK"); Field("Community URL",communityUrl,{communityUrl=it})
 ActionButton("Save community link",{scope.launch{try{api.saveCommunityLink(mapOf("url" to communityUrl));onMessage("Community link saved")}catch(e:Exception){onMessage(errText(e))}}},communityUrl.startsWith("https://"))
 Section("SUPPORT INBOX")
 support.forEach{thread->
  val uid=(thread["user_id"] as? Number)?.toInt()?:0
  Text("${thread["user"]} • ${thread["email"]}",color=CYAN,fontWeight=FontWeight.Bold)
  (thread["messages"] as? List<*>)?.forEach{m->val mm=m as? Map<*,*>;if(mm!=null)Text("${mm["sender_role"]}: ${mm["body"]}",color=TXT,modifier=Modifier.padding(4.dp))}
  Field("Reply to ${thread["user"]}",replyText,{replyText=it})
  ActionButton("Send support reply",{scope.launch{try{api.adminReply(uid,mapOf("body" to replyText));replyText="";support=api.adminSupport();onMessage("Support reply sent")}catch(e:Exception){onMessage(errText(e))}}},replyText.isNotBlank())
 }
 Section("PAYMENT REVIEWS")
 payments.forEach{p->
  Column(Modifier.fillMaxWidth().background(PANEL,RoundedCornerShape(12.dp)).padding(10.dp)){
   Text("${p["user"]} • ${p["tournament"]} • ৳${p["amount"]}",color=TXT,fontWeight=FontWeight.Bold)
   Text("${p["method"]} | ${p["sender_account"]} | TrxID ${p["transaction_id"]}",color=Color.LightGray)
   Text("Status: ${p["status"]}",color=CYAN)
   if(p["status"]=="pending"){
    Row{
     TextButton(onClick={scope.launch{try{api.reviewPayment((p["id"] as Number).toInt(),mapOf("status" to "approved","admin_note" to ""));payments=api.adminPayments();onMessage("Payment approved")}catch(e:Exception){onMessage(errText(e))}}}){Text("Approve")}
     TextButton(onClick={scope.launch{try{api.reviewPayment((p["id"] as Number).toInt(),mapOf("status" to "rejected","admin_note" to "Please contact support"));payments=api.adminPayments();onMessage("Payment rejected")}catch(e:Exception){onMessage(errText(e))}}}){Text("Reject")}
    }
   }
  }
 }
}

@Composable fun CommunityLinkPanel(api:Api){var url by remember{mutableStateOf("")};LaunchedEffect(Unit){try{url=api.communityLink()["url"]?.toString()?:""}catch(_:Exception){}};Section("ARENAX YOUTUBE COMMUNITY");if(url.isNotBlank()){val ctx= LocalContext.current;Text("Join our YouTube community for updates and announcements.",color=TXT);ActionButton("Open YouTube Community",{openUrl(ctx,url)})}else Text("Community link has not been configured yet.",color=Color.LightGray)}
