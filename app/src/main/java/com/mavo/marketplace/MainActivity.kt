package com.mavo.marketplace

import android.os.Bundle
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.content.Context
import android.content.Intent
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFFFFFBF8)
private val Blue = Color(0xFF9250C8)
private val Panel = Color(0xFFFFFFFF)
private val Muted = Color(0xFF8E8799)

data class DemoProduct(val id: String, val en: String, val bn: String, val price: Int, val emoji: String, val seller: String, val category: String, val categoryBn: String, val detail: String, val imageUrl: String = "")
private val demoProducts = listOf(
    DemoProduct("demo-1","Handmade jute bag","হাতে তৈরি পাটের ব্যাগ",650,"👜","Rangpur Crafts","Fashion","ফ্যাশন","দেশীয় পাট দিয়ে তৈরি একটি ব্যবহারযোগ্য ব্যাগ।"),
    DemoProduct("demo-2","Cotton panjabi","সুতি পাঞ্জাবি",1250,"👔","Deshi Wear","Fashion","ফ্যাশন","আরামদায়ক সুতি কাপড়ের পাঞ্জাবি।"),
    DemoProduct("demo-3","Terracotta vase","মাটির ফুলদানি",480,"🏺","Mrittika Studio","Home","ঘর সাজানো","হাতে তৈরি মাটির ফুলদানি।"),
    DemoProduct("demo-4","Wireless earbuds","ওয়্যারলেস ইয়ারবাড",1890,"🎧","Gadget Point","Electronics","ইলেকট্রনিক্স","ওয়্যারলেস অডিও ডিভাইসের ডেমো তালিকা।"),
    DemoProduct("demo-5","Nakshi kantha","নকশি কাঁথা",2200,"🧵","Maa's Stitch","Home","ঘর সাজানো","নকশা করা ঐতিহ্যবাহী কাঁথা।"),
    DemoProduct("demo-6","Organic honey","খাঁটি মধু",550,"🍯","Pure Village","Food","খাবার","৫০০ গ্রামের মধুর ডেমো তালিকা।")
)

class MainActivity : ComponentActivity() {
    private var oauthCallbackUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        oauthCallbackUri = intent?.data
        setContent {
            MavoApp(oauthCallbackUri = oauthCallbackUri, onOAuthCallbackHandled = { oauthCallbackUri = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        oauthCallbackUri = intent.data
    }
}

@Composable
private fun MavoApp(oauthCallbackUri: Uri?, onOAuthCallbackHandled: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mavo_local", Context.MODE_PRIVATE) }
    var bn by remember { mutableStateOf(prefs.getBoolean("bn", true)) }
    var tab by remember { mutableStateOf("Home") }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var saved by remember { mutableStateOf<Set<String>>(prefs.getStringSet("saved", mutableSetOf<String>())?.toSet() ?: emptySet()) }
    var cart by remember { mutableStateOf<Map<String, Int>>(prefs.getString("cart", "")?.split(",")?.mapNotNull { part -> val bits = part.split(":"); if (bits.size == 2) bits[0] to (bits[1].toIntOrNull() ?: 0) else null }?.toMap() ?: emptyMap()) }
    var opened by remember { mutableStateOf<DemoProduct?>(null) }
    var notice by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var districtId by remember { mutableStateOf("") }
    var sellerReviewed by remember { mutableStateOf(false) }
    var sellerSubmitRequested by remember { mutableStateOf(false) }
    var sellerSubmitBusy by remember { mutableStateOf(false) }
    var productName by remember { mutableStateOf("") }
    var productDescription by remember { mutableStateOf("") }
    var productPrice by remember { mutableStateOf("") }
    var productStock by remember { mutableStateOf("1") }
    var productPostType by remember { mutableStateOf("photo") }
    var selectedProductPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedProductVideo by remember { mutableStateOf<Uri?>(null) }
    var productUploadRequested by remember { mutableStateOf(false) }
    var productUploadBusy by remember { mutableStateOf(false) }
    var ownerName by remember { mutableStateOf("") }
    var businessType by remember { mutableStateOf("") }
    var productCategories by remember { mutableStateOf("") }
    var businessDescription by remember { mutableStateOf("") }
    var businessAddress by remember { mutableStateOf("") }
    var upazila by remember { mutableStateOf("") }
    var tradeLicense by remember { mutableStateOf("") }
    var onlinePresence by remember { mutableStateOf("") }
    var fulfillment by remember { mutableStateOf("") }
    var orderCapacity by remember { mutableStateOf("") }
    var returnPolicy by remember { mutableStateOf("") }
    var sellerAgreement by remember { mutableStateOf(false) }
    var authEmail by remember { mutableStateOf(prefs.getString("auth_email", "") ?: "") }
    var authPassword by remember { mutableStateOf("") }
    var accessToken by remember { mutableStateOf(prefs.getString("access_token", "") ?: "") }
    var signedInEmail by remember { mutableStateOf(prefs.getString("signed_email", "") ?: "") }
    var authBusy by remember { mutableStateOf(false) }
    var authSignupMode by remember { mutableStateOf(false) }
    var authLoading by remember { mutableStateOf(false) }
    var loadOrders by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf("") }
    var splashFinished by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(5200)
        splashFinished = true
    }
    var ordersText by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var deliveryPhone by remember { mutableStateOf("") }
    var deliveryDivision by remember { mutableStateOf("") }
    var deliveryDistrict by remember { mutableStateOf("") }
    var deliveryUpazila by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }
    var checkoutRequested by remember { mutableStateOf(false) }
    var checkoutBusy by remember { mutableStateOf(false) }
    var startChatProductId by remember { mutableStateOf("") }
    var activeConversationId by remember { mutableStateOf("") }
    var conversationRows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var messageRows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var chatDraft by remember { mutableStateOf("") }
    var loadConversationsRequested by remember { mutableStateOf(false) }
    var sendMessageRequested by remember { mutableStateOf(false) }

    var catalog by remember { mutableStateOf(demoProducts) }
    var catalogLoading by remember { mutableStateOf(true) }
    var catalogMessage by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val result = runCatching { fetchActiveProducts() }
        val remote = result.getOrNull().orEmpty()
        if (remote.isNotEmpty()) {
            catalog = remote
            catalogMessage = if (bn) "সার্ভার থেকে পণ্য দেখানো হচ্ছে" else "Showing live products from MAVO"
        } else {
            catalog = demoProducts
            catalogMessage = if (result.isFailure) {
                if (bn) "সার্ভার পাওয়া যায়নি—নমুনা পণ্য দেখানো হচ্ছে" else "Server unavailable — showing sample products"
            } else {
                if (bn) "এখনো কোনো সক্রিয় পণ্য নেই—নমুনা পণ্য দেখানো হচ্ছে" else "No active listings yet — showing sample products"
            }
        }
        catalogLoading = false
    }
    LaunchedEffect(saved, cart, bn, accessToken) {
        prefs.edit()
            .putStringSet("saved", saved.toMutableSet())
            .putString("cart", cart.entries.joinToString(",") { "${it.key}:${it.value}" })
            .putBoolean("bn", bn)
            .putString("access_token", accessToken)
            .putString("signed_email", signedInEmail)
            .putString("auth_email", authEmail)
            .apply()
        if (accessToken.isNotBlank()) runCatching { syncBuyerData(accessToken, saved, cart) }
    }
    LaunchedEffect(oauthCallbackUri) {
        val callback = oauthCallbackUri ?: return@LaunchedEffect
        runCatching {
            val callbackError = callback.getQueryParameter("error")
            if (!callbackError.isNullOrBlank()) throw IllegalStateException(callback.getQueryParameter("error_description") ?: callbackError)
            val verifier = prefs.getString("oauth_code_verifier", null)
            val code = callback.getQueryParameter("code")
            if (verifier.isNullOrBlank() || code.isNullOrBlank()) {
                throw IllegalStateException(if (bn) "লগইন কোড পাওয়া যায়নি। আবার চেষ্টা করুন।" else "The sign-in code was missing. Please try again.")
            }
            val session = exchangeGoogleOAuthCode(code, verifier)
            val token = session.optString("access_token")
            if (token.isBlank()) throw IllegalStateException(if (bn) "Google লগইন সম্পন্ন হয়নি।" else "Google sign-in did not return a session.")
            accessToken = token
            signedInEmail = session.optJSONObject("user")?.optString("email").orEmpty()
            if (signedInEmail.isBlank()) signedInEmail = JSONObject(supabaseRequest("GET", "auth/v1/user", null, token)).optString("email")
            authError = ""
            notice = if (bn) "Google দিয়ে লগইন সফল হয়েছে।" else "Signed in with Google successfully."
            prefs.edit().remove("oauth_code_verifier").apply()
        }.onFailure {
            authError = it.message ?: if (bn) "Google লগইন ব্যর্থ হয়েছে।" else "Google sign-in failed."
            prefs.edit().remove("oauth_state").remove("oauth_code_verifier").apply()
        }
        onOAuthCallbackHandled()
    }
    LaunchedEffect(accessToken) {
        if (accessToken.isNotBlank()) {
            val verified = runCatching { supabaseRequest("GET", "auth/v1/user", null, accessToken) }.getOrNull()
            if (verified == null) {
                accessToken = ""
                signedInEmail = ""
            } else signedInEmail = JSONObject(verified).optString("email", signedInEmail)
        }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        selectedProductPhotos = uris.take(5)
        selectedProductVideo = null
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedProductVideo = uri
        selectedProductPhotos = emptyList()
    }
    val locationJson = remember { runCatching { context.assets.open("bangladesh_locations.json").bufferedReader().use { JSONObject(it.readText()) } }.getOrNull() }
    val locationDistricts = remember(locationJson) {
        val array = locationJson?.optJSONArray("districts")
        buildList {
            if (array != null) for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(Triple(item.getString("id"), item.getString("bn"), item.getString("en")))
            }
        }
    }
    val districtUpazilas = remember(locationJson, districtId) {
        val array = locationJson?.optJSONArray("districts")
        val selected = (0 until (array?.length() ?: 0)).firstOrNull { array?.getJSONObject(it)?.optString("id") == districtId }
        val childArray = selected?.let { array?.getJSONObject(it)?.optJSONArray("upazilas") }
        buildList {
            if (childArray != null) for (i in 0 until childArray.length()) {
                val item = childArray.getJSONObject(i)
                add(item.getString("bn") to item.getString("en"))
            }
        }
    }

    val filtered = catalog.filter { p ->
        (p.en + " " + p.bn + " " + p.seller).contains(query, true) &&
        (category == "All" || p.category == category) &&
        (tab != "Wishlist" || saved.contains(p.id))
    }
    LaunchedEffect(authLoading) {
        if (authLoading) {
            runCatching { authenticateEmail(authEmail.trim(), authPassword, authSignupMode) }
                .onSuccess { session ->
                    val token = session.optString("access_token")
                    if (token.isNotBlank()) {
                        accessToken = token
                        signedInEmail = session.optJSONObject("user")?.optString("email").orEmpty().ifBlank { authEmail.trim() }
                        authPassword = ""
                        authError = ""
                        notice = if (bn) "লগইন সফল হয়েছে।" else "Signed in successfully."
                    } else {
                        authError = if (bn) "অ্যাকাউন্ট তৈরি হয়েছে। ইমেইল যাচাই করে লগইন করুন।" else "Account created. Verify your email, then sign in."
                    }
                }
                .onFailure { authError = it.message ?: "Authentication failed." }
            authLoading = false
        }
    }
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFFE98545), secondary = Color(0xFF9250C8), background = Navy, surface = Panel, onBackground = Color(0xFF29243A), onSurface = Color(0xFF29243A))) {
        if (accessToken.isBlank()) {
            if (!splashFinished) MavoSplashScreen(bn = bn)
            else MavoAuthScreen(
                bn = bn,
                email = authEmail,
                onEmailChange = { authEmail = it },
                password = authPassword,
                onPasswordChange = { authPassword = it },
                busy = authLoading,
                error = authError,
                onGoogleClick = {
                    authError = ""
                    runCatching { launchGoogleOAuth(context, prefs) }
                        .onFailure { authError = it.message ?: "Could not start Google sign-in." }
                },
                onEmailLogin = { signup ->
                    authSignupMode = signup
                    authError = ""
                    authLoading = true
                },
                onLanguageChange = { bn = !bn }
            )
        } else {
        Scaffold(containerColor = Navy, bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 10.dp) {
                listOf("Home","Explore","Sell","Inbox","Profile").forEach { name ->
                    val icon = when(name) { "Home" -> Icons.Default.Home; "Explore" -> Icons.Default.Explore; "Sell" -> Icons.Default.Store; "Inbox" -> Icons.Default.Mail; else -> Icons.Default.Person }
                    NavigationBarItem(
                        selected = tab == name,
                        onClick = { tab = name; opened = null },
                        icon = { Icon(icon, contentDescription = name) },
                        label = { Text(if (bn) mapOf("Home" to "হোম","Explore" to "খুঁজুন","Sell" to "বিক্রি","Inbox" to "ইনবক্স","Profile" to "প্রোফাইল").getValue(name) else name, fontWeight = if (tab == name) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Color.White, selectedTextColor = Color(0xFF7B3FA1), indicatorColor = Color(0xFF8B4AB5), unselectedIconColor = Color(0xFF8D8795), unselectedTextColor = Color(0xFF8D8795))
                    )
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Row(
                    Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 17.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Box(Modifier.size(42.dp).background(Brush.linearGradient(listOf(Color(0xFFF18B48), Color(0xFFB044A0), Color(0xFF7545B7))), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Column {
                            Text("MAVO", color = Color(0xFF29243A), fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                            Text(if (bn) "সবার জন্য বাজার" else "MADE FOR BANGLADESH", color = Color(0xFF9250C8), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { tab = "Wishlist"; opened = null }) { Icon(Icons.Default.FavoriteBorder, null, tint = Color(0xFFEC6591)) }
                        IconButton(onClick = { tab = "Cart"; opened = null }) {
                            BadgedBox(badge = { if (cart.values.sum() > 0) Badge { Text(cart.values.sum().toString()) } }) {
                                Icon(Icons.Default.ShoppingBag, null, tint = Color(0xFF33263D))
                            }
                        }
                        TextButton(onClick = { bn = !bn }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text(if (bn) "EN" else "বাং", color = Color(0xFF7541A1), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                when {
                    opened != null -> {
                        val p = opened!!
                        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(onClick = { opened = null }) { Text(if (bn) "← ফিরে যান" else "← Back") }
                            Box(Modifier.fillMaxWidth().height(310.dp).background(Color(0xFFF5ECF7), RoundedCornerShape(26.dp)), contentAlignment = Alignment.Center) {
                                if (p.imageUrl.isNotBlank()) AsyncImage(model = p.imageUrl, contentDescription = p.en, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Text(p.emoji, fontSize = 86.sp)
                                Box(Modifier.align(Alignment.BottomEnd).padding(12.dp).background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(30.dp)).padding(horizontal = 12.dp, vertical = 7.dp)) {
                                    Text(if (bn) "পণ্যের বিস্তারিত" else "PRODUCT DETAILS", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(if (bn) p.bn else p.en, color = Color(0xFF29243A), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text("৳" + p.price, color = Color(0xFF8B4AB5), fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                            Text(if (bn) "পণ্যের বিবরণ" else "Description", color = Color(0xFF29243A), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(if (bn) p.detail else "Product information provided by the seller.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(40.dp).background(Color(0xFFF5ECF7), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Storefront, null, tint = Color(0xFF9250C8)) }
                                    Column(Modifier.padding(start = 10.dp).weight(1f)) {
                                        Text(if (bn) "বিক্রেতা" else "Seller", color = Muted, fontSize = 11.sp)
                                        Text(p.seller, color = Color(0xFF29243A), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { saved = if (saved.contains(p.id)) saved - p.id else saved + p.id }, modifier = Modifier.weight(1f)) { Text(if (saved.contains(p.id)) { if (bn) "সংরক্ষিত" else "Saved" } else { if (bn) "পছন্দে রাখুন" else "Wishlist" }) }
                                Button(onClick = { cart = cart + (p.id to ((cart[p.id] ?: 0) + 1)); notice = if (bn) "কার্টে যোগ হয়েছে (ডিভাইসে)" else "Added to local cart" }, modifier = Modifier.weight(1f)) { Text(if (bn) "কার্টে যোগ করুন" else "Add to cart") }
                            }
                            Text(if (p.id.startsWith("demo-")) { if (bn) "নমুনা পণ্য—এটি দিয়ে অর্ডার করা যাবে না।" else "Sample listing — ordering is not available for this item." } else { if (bn) "সার্ভারের পণ্য। অর্ডার চালু করতে লগইন ও চেকআউট প্রয়োজন।" else "Live listing. Sign-in and checkout are required to order." }, color = Color(0xFFE98545), fontSize = 12.sp)
                            if (!p.id.startsWith("demo-")) {
                                OutlinedButton(enabled = accessToken.isNotBlank(), onClick = { startChatProductId = p.id }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (bn) "বিক্রেতাকে মেসেজ করুন" else "Message seller")
                                }
                            }
                            LaunchedEffect(startChatProductId) {
                                if (startChatProductId.isNotBlank()) {
                                    runCatching {
                                        supabaseRequest("POST", "rest/v1/rpc/start_product_conversation", JSONObject().put("p_product_id", startChatProductId), accessToken)
                                    }.onSuccess { raw ->
                                        activeConversationId = raw.trim().trim('"')
                                        tab = "Inbox"
                                        opened = null
                                        loadConversationsRequested = true
                                    }.onFailure { notice = it.message ?: "Could not start conversation." }
                                    startChatProductId = ""
                                }
                            }
                        }
                    }
                    tab == "Home" || tab == "Explore" || tab == "Wishlist" -> {
                        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                            if (tab == "Wishlist") {
                                Text(if (bn) "পছন্দের পণ্য" else "Wishlist", color = Color(0xFF29243A), fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
                            } else if (tab == "Explore") {
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { query = "" }) {
                                        Text(if (bn) "সব দেখুন" else "Clear", color = Color(0xFF8B4AB5), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            Text(
                                (if (catalogLoading) (if (bn) "পণ্য লোড হচ্ছে…" else "Loading ideas…") else catalogMessage),
                                color = Muted, fontSize = 10.sp, modifier = Modifier.padding(bottom = 9.dp)
                            )
                            if (filtered.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.SearchOff, contentDescription = null, tint = Muted, modifier = Modifier.size(34.dp))
                                        Text(if (bn) "এখনো কোনো পণ্য পাওয়া যায়নি" else "Nothing to show yet", color = Muted)
                                    }
                                }
                            } else {
                                val leftItems = filtered.filterIndexed { index, _ -> index % 2 == 0 }
                                val rightItems = filtered.filterIndexed { index, _ -> index % 2 == 1 }
                                Row(
                                    Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    @Composable
                                    fun FeedColumn(itemsForColumn: List<DemoProduct>, columnOffset: Int) {
                                        LazyColumn(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(15.dp),
                                            contentPadding = PaddingValues(bottom = 24.dp, top = 2.dp)
                                        ) {
                                            items(itemsForColumn, key = { it.id }) { p ->
                                                val originalIndex = filtered.indexOfFirst { it.id == p.id }
                                                val mediaHeight = when ((originalIndex + columnOffset) % 5) {
                                                    0 -> 228.dp
                                                    1 -> 166.dp
                                                    2 -> 198.dp
                                                    3 -> 245.dp
                                                    else -> 182.dp
                                                }
                                                Column(
                                                    Modifier.fillMaxWidth().clickable { opened = p }
                                                ) {
                                                    Box(
                                                        Modifier.fillMaxWidth().height(mediaHeight)
                                                            .background(Color(0xFFF1EAF5), RoundedCornerShape(17.dp))
                                                    ) {
                                                        if (p.imageUrl.isNotBlank()) {
                                                            AsyncImage(
                                                                model = p.imageUrl,
                                                                contentDescription = p.en,
                                                                modifier = Modifier.fillMaxSize(),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        } else {
                                                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                                Text(p.emoji, fontSize = 55.sp)
                                                            }
                                                        }
                                                        IconButton(
                                                            onClick = { saved = if (saved.contains(p.id)) saved - p.id else saved + p.id },
                                                            modifier = Modifier.align(Alignment.TopEnd).padding(5.dp)
                                                                .size(34.dp).background(Color.White.copy(alpha = 0.94f), RoundedCornerShape(50))
                                                        ) {
                                                            Icon(
                                                                if (saved.contains(p.id)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                                contentDescription = if (bn) "পছন্দে রাখুন" else "Save",
                                                                tint = if (saved.contains(p.id)) Color(0xFFE85D86) else Color(0xFF51465B),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                    Column(
                                                        Modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, top = 7.dp, bottom = 2.dp),
                                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Text(
                                                            if (bn) p.bn else p.en,
                                                            color = Color(0xFF29243A),
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.sp,
                                                            maxLines = 2,
                                                            lineHeight = 17.sp
                                                        )
                                                        Text("৳" + p.price, color = Color(0xFF8B4AB5), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                                        Text(p.seller, color = Muted, fontSize = 10.sp, maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    FeedColumn(leftItems, 0)
                                    FeedColumn(rightItems, 1)
                                }
                            }
                        }
                    }
                    tab == "Cart" -> {
                        val total = catalog.sumOf { it.price * (cart[it.id] ?: 0) }
                        Column(Modifier.fillMaxSize().padding(18.dp)) {
                            Text(if (bn) "আপনার কার্ট" else "Your cart", color = Color(0xFF29243A), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            if (cart.isEmpty()) Text(if (bn) "কার্ট খালি। পণ্য থেকে কার্টে যোগ করুন।" else "Cart is empty. Add a product first.", color = Muted, modifier = Modifier.padding(top = 18.dp))
                            else {
                                LazyColumn(Modifier.weight(1f)) {
                                    items(cart.keys.toList()) { id ->
                                        val p = catalog.first { it.id == id }
                                        Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(p.emoji, fontSize = 28.sp)
                                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(if (bn) p.bn else p.en, color = Color(0xFF29243A)); Text("৳" + p.price + " × " + cart[id], color = Muted) }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedButton(onClick = { val n = (cart[id] ?: 1) - 1; cart = if (n <= 0) cart - id else cart + (id to n) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("−") }
                                                Text((cart[id] ?: 0).toString(), color = Color(0xFF29243A), modifier = Modifier.padding(horizontal = 8.dp))
                                                OutlinedButton(onClick = { cart = cart + (id to ((cart[id] ?: 0) + 1)) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("+") }
                                                TextButton(onClick = { cart = cart - id }) { Text(if (bn) "বাদ" else "Remove") }
                                            }
                                        }
                                    }
                                }
                                Text((if (bn) "মোট: ৳" else "Total: ৳") + total, color = Color(0xFF29243A), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                if (accessToken.isBlank()) {
                                    Text(if (bn) "অর্ডার করতে আগে প্রোফাইল থেকে লগইন করুন।" else "Sign in from Profile to place an order.", color = Color(0xFFFFD18A), fontSize = 12.sp)
                                } else {
                                    Text(if (bn) "ক্যাশ অন ডেলিভারি ঠিকানা" else "Cash on delivery address", color = Color(0xFF29243A), fontWeight = FontWeight.Bold)
                                    OutlinedTextField(recipientName, { recipientName = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (bn) "গ্রাহকের নাম" else "Recipient name") }, singleLine = true)
                                    OutlinedTextField(deliveryPhone, { deliveryPhone = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (bn) "মোবাইল নম্বর" else "Phone number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                                    OutlinedTextField(deliveryDivision, { deliveryDivision = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (bn) "বিভাগ" else "Division") }, singleLine = true)
                                    OutlinedTextField(deliveryDistrict, { deliveryDistrict = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (bn) "জেলা" else "District") }, singleLine = true)
                                    OutlinedTextField(deliveryUpazila, { deliveryUpazila = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (bn) "উপজেলা/থানা" else "Upazila / Thana") }, singleLine = true)
                                    OutlinedTextField(deliveryAddress, { deliveryAddress = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (bn) "বাড়ি/রাস্তা/এলাকার ঠিকানা" else "House / road / area address") }, minLines = 2)
                                    Button(
                                        enabled = !checkoutBusy && recipientName.isNotBlank() && deliveryPhone.filter { it.isDigit() }.length >= 11 && deliveryDivision.isNotBlank() && deliveryDistrict.isNotBlank() && deliveryUpazila.isNotBlank() && deliveryAddress.isNotBlank() && cart.keys.all { it.matches(Regex("[0-9a-fA-F-]{36}")) },
                                        onClick = { checkoutRequested = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(if (bn) "ক্যাশ অন ডেলিভারি অর্ডার করুন" else "Place cash on delivery order") }
                                    if (checkoutBusy) CircularProgressIndicator(color = Blue)
                                    LaunchedEffect(checkoutRequested) {
                                        if (checkoutRequested) {
                                            checkoutBusy = true
                                            runCatching {
                                                val user = JSONObject(supabaseRequest("GET", "auth/v1/user", null, accessToken))
                                                val addressPayload = JSONObject().apply {
                                                    put("user_id", user.getString("id"))
                                                    put("recipient_name", recipientName.trim())
                                                    put("phone", deliveryPhone.trim())
                                                    put("division", deliveryDivision.trim())
                                                    put("district", deliveryDistrict.trim())
                                                    put("upazila", deliveryUpazila.trim())
                                                    put("address_line", deliveryAddress.trim())
                                                    put("is_default", true)
                                                }
                                                val addressRaw = supabaseRequest("POST", "rest/v1/addresses", addressPayload, accessToken, "return=representation")
                                                val addressId = org.json.JSONArray(addressRaw).getJSONObject(0).getString("id")
                                                val itemsJson = org.json.JSONArray()
                                                cart.forEach { (productId, quantity) -> itemsJson.put(JSONObject().put("product_id", productId).put("quantity", quantity)) }
                                                val checkoutPayload = JSONObject().put("p_address_id", addressId).put("p_items", itemsJson).put("p_payment_method", "cod")
                                                supabaseRequest("POST", "rest/v1/rpc/create_checkout_orders", checkoutPayload, accessToken)
                                            }.onSuccess {
                                                cart = emptyMap()
                                                notice = if (bn) "অর্ডার সফল হয়েছে! অর্ডার তালিকা প্রোফাইলে দেখুন।" else "Order placed! View your orders in Profile."
                                            }.onFailure {
                                                notice = if (bn) "অর্ডার হয়নি: ${it.message}" else "Order failed: ${it.message}"
                                            }
                                            checkoutBusy = false
                                            checkoutRequested = false
                                        }
                                    }
                                    Text(if (bn) "শুধু ক্যাশ অন ডেলিভারি। অনলাইন পেমেন্ট এখনো চালু হয়নি।" else "Cash on delivery only. Online payments are not enabled yet.", color = Color(0xFFFFD18A), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    tab == "Sell" -> {
                        Column(Modifier.fillMaxSize().background(Color(0xFFF7F4F8)).padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF51266F), Color(0xFF8D3E8C)))).padding(18.dp)) {
                                    Text(if (bn) "MAVO SELLER" else "MAVO SELLER", color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                    Text(if (bn) "আপনার ব্যবসা শুরু হোক MAVO-তে" else "Grow your business with MAVO", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                    Text(if (bn) "দোকানের তথ্য দিন, আবেদন জমা দিন এবং পণ্য প্রকাশ করুন।" else "Add your store details, submit an application and publish products.", color = Color.White.copy(alpha = 0.86f), fontSize = 12.sp)
                                }
                            }
                            Text(if (bn) "বিক্রেতা হওয়ার আবেদন" else "Seller application", color = Color(0xFF29243A), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Text(if (bn) "বিক্রেতা হওয়ার আবেদন" else "Seller application", color = Muted)
                            OutlinedTextField(storeName, { storeName = it; sellerReviewed = false }, label = { Text(if (bn) "দোকানের নাম" else "Store name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(phone, { phone = it; sellerReviewed = false }, label = { Text(if (bn) "মোবাইল নম্বর (01XXXXXXXXX)" else "Mobile number (01XXXXXXXXX)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), singleLine = true)
                            SellerDropdown(if (bn) "জেলা" else "District", district, locationDistricts.map { it.second to it.third }, bn, onSelected = { selected -> districtId = locationDistricts.firstOrNull { it.second == selected || it.third == selected }?.first.orEmpty(); district = locationDistricts.firstOrNull { it.first == districtId }?.second.orEmpty(); upazila = ""; sellerReviewed = false })
                            OutlinedTextField(ownerName, { ownerName = it; sellerReviewed = false }, label = { Text(if (bn) "মালিকের পূর্ণ নাম" else "Owner full name") }, modifier = Modifier.fillMaxWidth())
                            SellerDropdown(if (bn) "ব্যবসার ধরন" else "Business type", businessType, listOf("ব্যক্তিগত বিক্রেতা" to "Individual seller", "নিবন্ধিত ব্যবসা" to "Registered business", "অনলাইন দোকান" to "Online store", "স্থানীয় দোকান/কারখানা" to "Local shop / maker"), bn, onSelected = { businessType = it; sellerReviewed = false })
                            SellerDropdown(if (bn) "পণ্যের ক্যাটাগরি" else "Product category", productCategories, listOf("পোশাক ও ফ্যাশন" to "Clothing & fashion", "ইলেকট্রনিক্স" to "Electronics", "মোবাইল ও অ্যাক্সেসরিজ" to "Mobile & accessories", "খাবার ও কৃষিপণ্য" to "Food & agriculture", "হস্তশিল্প" to "Handicrafts", "ঘর ও আসবাব" to "Home & furniture", "সৌন্দর্য ও ব্যক্তিগত যত্ন" to "Beauty & personal care", "স্বাস্থ্যসামগ্রী" to "Health products", "বই ও স্টেশনারি" to "Books & stationery", "শিশু ও খেলনা" to "Baby & toys", "গয়না ও অ্যাক্সেসরিজ" to "Jewellery & accessories", "অন্যান্য" to "Other"), bn, onSelected = { productCategories = it; sellerReviewed = false })
                            OutlinedTextField(businessDescription, { businessDescription = it; sellerReviewed = false }, label = { Text(if (bn) "ব্যবসা/পণ্যের বিবরণ" else "Business description") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            OutlinedTextField(businessAddress, { businessAddress = it; sellerReviewed = false }, label = { Text(if (bn) "দোকানের পূর্ণ ঠিকানা" else "Full business address") }, modifier = Modifier.fillMaxWidth())
                            SellerDropdown(if (bn) "উপজেলা/থানা" else "Upazila / Thana", upazila, districtUpazilas, bn, enabled = districtId.isNotBlank(), onSelected = { upazila = it; sellerReviewed = false })
                            SellerDropdown(if (bn) "ট্রেড লাইসেন্সের অবস্থা" else "Trade licence status", tradeLicense, listOf("প্রযোজ্য নয়" to "Not applicable", "আছে" to "Available", "আবেদন করেছি" to "Applied", "নেই" to "Not available"), bn, onSelected = { tradeLicense = it; sellerReviewed = false })
                            OutlinedTextField(onlinePresence, { onlinePresence = it; sellerReviewed = false }, label = { Text(if (bn) "ফেসবুক/ওয়েবসাইট লিংক (ঐচ্ছিক)" else "Facebook / website (optional)") }, modifier = Modifier.fillMaxWidth())
                            SellerDropdown(if (bn) "ডেলিভারি পদ্ধতি" else "Delivery method", fulfillment, listOf("নিজে ডেলিভারি" to "Self delivery", "কুরিয়ার" to "Courier", "দুটিই" to "Both"), bn, onSelected = { fulfillment = it; sellerReviewed = false })
                            SellerDropdown(if (bn) "মাসিক অর্ডারের পরিমাণ" else "Monthly order capacity", orderCapacity, listOf("১–১০" to "1–10", "১১–৫০" to "11–50", "৫১–১০০" to "51–100", "১০০+" to "100+"), bn, onSelected = { orderCapacity = it; sellerReviewed = false })
                            OutlinedTextField(returnPolicy, { returnPolicy = it; sellerReviewed = false }, label = { Text(if (bn) "রিটার্ন/অভিযোগ হলে কী করবেন?" else "Return / complaint handling") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = sellerAgreement, onCheckedChange = { sellerAgreement = it; sellerReviewed = false })
                                Text(if (bn) "আমি সঠিক তথ্য দিয়েছি এবং MAVO-এর বিক্রেতা নীতি মানব।" else "I confirm the details and agree to seller rules.", color = Muted, fontSize = 12.sp)
                            }
                            val validPhone = phone.filter { it.isDigit() }.let { it.length == 11 && it.startsWith("01") }
                            val ready = ownerName.isNotBlank() && storeName.isNotBlank() && validPhone && district.isNotBlank() && districtId.isNotBlank() && businessType.isNotBlank() && productCategories.isNotBlank() && businessDescription.isNotBlank() && businessAddress.isNotBlank() && upazila.isNotBlank() && tradeLicense.isNotBlank() && fulfillment.isNotBlank() && orderCapacity.isNotBlank() && returnPolicy.isNotBlank() && sellerAgreement
                            Button(onClick = {
                                sellerReviewed = true
                                if (accessToken.isBlank()) notice = if (bn) "আবেদন জমা দিতে আগে প্রোফাইল থেকে লগইন করুন।" else "Sign in from Profile before submitting."
                                else sellerSubmitRequested = true
                            }, enabled = ready && !sellerSubmitBusy, modifier = Modifier.fillMaxWidth()) { Text(if (bn) "আবেদন জমা দিন" else "Submit application") }
                            LaunchedEffect(sellerSubmitRequested) {
                                if (sellerSubmitRequested) {
                                    sellerSubmitBusy = true
                                    val payload = JSONObject().apply {
                                        put("business_name", storeName.trim())
                                        put("contact_phone", phone.trim())
                                        put("district", locationDistricts.firstOrNull { it.first == districtId }?.third ?: district)
                                        put("owner_full_name", ownerName.trim())
                                        put("business_type", when (businessType) { "নিবন্ধিত ব্যবসা" -> "registered"; "অনলাইন দোকান" -> "online"; "স্থানীয় দোকান/কারখানা" -> "local"; else -> "individual" })
                                        put("product_categories", productCategories)
                                        put("business_description", businessDescription.trim())
                                        put("business_address", businessAddress.trim())
                                        put("upazila", districtUpazilas.firstOrNull { it.first == upazila || it.second == upazila }?.second ?: upazila)
                                        put("trade_license_status", when (tradeLicense) { "আছে" -> "yes"; "আবেদন করেছি" -> "applied"; "নেই" -> "no"; else -> "not_required" })
                                        put("online_presence_url", onlinePresence.trim())
                                        put("fulfillment_method", when (fulfillment) { "নিজে ডেলিভারি" -> "self"; "কুরিয়ার" -> "courier"; else -> "both" })
                                        put("return_policy", returnPolicy.trim())
                                        put("expected_monthly_orders", when (orderCapacity) { "১–১০" -> "1-10"; "১১–৫০" -> "11-50"; "৫১–১০০" -> "51-100"; else -> "100+" })
                                        put("seller_agreement_accepted", sellerAgreement)
                                    }
                                    runCatching { submitSellerApplication(accessToken, payload) }
                                        .onSuccess { notice = if (bn) "আবেদন সার্ভারে জমা হয়েছে। ৳৯৯ যাচাইকরণ ফি এখনো পরিশোধ/যাচাই হয়নি।" else "Application submitted. The ৳99 verification fee is not paid or verified yet." }
                                        .onFailure { notice = if (bn) "আবেদন জমা হয়নি: ${it.message}" else "Submission failed: ${it.message}" }
                                    sellerSubmitBusy = false
                                    sellerSubmitRequested = false
                                }
                            }
                            if (sellerReviewed) {
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(if (bn) "আবেদনের খসড়া" else "Application draft", color = Color(0xFF29243A), fontWeight = FontWeight.Bold)
                                        Text((if (bn) "দোকান: " else "Store: ") + storeName, color = Muted)
                                        Text((if (bn) "মোবাইল: " else "Phone: ") + phone, color = Muted)
                                        Text((if (bn) "জেলা: " else "District: ") + district, color = Muted)
                                        Text(if (bn) "এটি শুধু এই স্ক্রিনে যাচাই করা হয়েছে; সার্ভারে জমা হয়নি।" else "Checked on this screen only; not submitted to the server.", color = Color(0xFFFFD18A), fontSize = 11.sp)
                                    }
                                }
                            }
                            Text(if (bn) "পরবর্তী ধাপে Google লগইন ও সার্ভার সংযোগের পর আবেদন জমা এবং ৳৯৯ যাচাইকরণ ফি যুক্ত হবে। এখন কোনো টাকা কাটা হবে না।" else "Application submission and the ৳99 verification fee will be added after Google sign-in and backend setup. No payment is taken now.", color = Color(0xFFFFD18A), fontSize = 12.sp)
                            Divider(color = Color(0xFFF8F3F8), thickness = 1.dp)
                            Text(if (bn) "দোকানের পণ্য আপলোড" else "Upload a store product", color = Color(0xFF29243A), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(if (bn) "অনুমোদিত Seller অ্যাকাউন্ট ও লগইন প্রয়োজন। ছবি পোস্টে ১–৫টি ছবি অথবা ভিডিও পোস্টে সর্বোচ্চ ৩০ সেকেন্ডের ১টি ভিডিও দিন।" else "Requires an approved seller account and sign-in. Add 1–5 photos or one video up to 30 seconds.", color = Muted, fontSize = 12.sp)
                            OutlinedTextField(productName, { productName = it }, label = { Text(if (bn) "পণ্যের নাম" else "Product name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(productDescription, { productDescription = it }, label = { Text(if (bn) "পণ্যের বিবরণ" else "Description") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            OutlinedTextField(productPrice, { productPrice = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text(if (bn) "দাম (৳)" else "Price (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(productStock, { productStock = it.filter(Char::isDigit) }, label = { Text(if (bn) "স্টক পরিমাণ" else "Stock quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(selected = productPostType == "photo", onClick = { productPostType = "photo"; selectedProductVideo = null }, label = { Text(if (bn) "ছবি পোস্ট" else "Photo post") })
                                FilterChip(selected = productPostType == "video", onClick = { productPostType = "video"; selectedProductPhotos = emptyList() }, label = { Text(if (bn) "ভিডিও পোস্ট" else "Video post") })
                            }
                            if (productPostType == "photo") {
                                OutlinedButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text(if (bn) "ছবি বাছাই করুন (সর্বোচ্চ ৫টি)" else "Choose photos (up to 5)") }
                                Text(if (bn) "নির্বাচিত ছবি: ${selectedProductPhotos.size}" else "Selected photos: ${selectedProductPhotos.size}", color = Muted, fontSize = 12.sp)
                            } else {
                                OutlinedButton(onClick = { videoPicker.launch("video/*") }, modifier = Modifier.fillMaxWidth()) { Text(if (bn) "ভিডিও বাছাই করুন" else "Choose video") }
                                Text(if (selectedProductVideo == null) { if (bn) "কোনো ভিডিও বাছাই হয়নি" else "No video selected" } else { if (bn) "ভিডিও বাছাই হয়েছে" else "Video selected" }, color = Muted, fontSize = 12.sp)
                            }
                            Button(onClick = { productUploadRequested = true }, enabled = !productUploadBusy && productName.isNotBlank() && (productPrice.toDoubleOrNull() ?: 0.0) > 0 && (productStock.toIntOrNull() ?: 0) > 0 && (if (productPostType == "photo") selectedProductPhotos.isNotEmpty() else selectedProductVideo != null), modifier = Modifier.fillMaxWidth()) {
                                if (productUploadBusy) CircularProgressIndicator(color = Color(0xFF29243A), modifier = Modifier.size(18.dp)) else Text(if (bn) "পণ্য আপলোড ও প্রকাশ করুন" else "Upload and publish product")
                            }
                            LaunchedEffect(productUploadRequested) {
                                if (productUploadRequested) {
                                    productUploadBusy = true
                                    runCatching {
                                        if (accessToken.isBlank()) throw IllegalStateException(if (bn) "আগে লগইন করুন।" else "Please sign in first.")
                                        val user = JSONObject(supabaseRequest("GET", "auth/v1/user", null, accessToken))
                                        val userId = user.getString("id")
                                        val storeRaw = supabaseRequest("GET", "rest/v1/stores?select=id&owner_id=eq.$userId&is_active=eq.true&limit=1", null, accessToken)
                                        val storeRows = org.json.JSONArray(storeRaw)
                                        if (storeRows.length() == 0) throw IllegalStateException(if (bn) "আপনার Seller আবেদন অনুমোদিত হয়নি বা দোকান সক্রিয় নয়।" else "Your seller account is not approved or the store is inactive.")
                                        val storeId = storeRows.getJSONObject(0).getString("id")
                                        var videoDuration: Int? = null
                                        if (productPostType == "photo" && selectedProductPhotos.isEmpty()) throw IllegalStateException(if (bn) "কমপক্ষে একটি ছবি বাছাই করুন।" else "Choose at least one photo.")
                                        if (productPostType == "photo" && selectedProductPhotos.size > 5) throw IllegalStateException(if (bn) "সর্বোচ্চ ৫টি ছবি দেওয়া যাবে।" else "Choose no more than five photos.")
                                        if (productPostType == "video") {
                                            val videoUri = selectedProductVideo ?: throw IllegalStateException(if (bn) "একটি ভিডিও বাছাই করুন।" else "Choose one video.")
                                            val retriever = MediaMetadataRetriever()
                                            try {
                                                retriever.setDataSource(context, videoUri)
                                                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                                                if (durationMs !in 1000L..30000L) throw IllegalStateException(if (bn) "ভিডিও ১ থেকে ৩০ সেকেন্ডের মধ্যে হতে হবে।" else "Video must be between 1 and 30 seconds.")
                                                videoDuration = ((durationMs + 999L) / 1000L).toInt()
                                            } finally { retriever.release() }
                                            if (videoDuration == null || videoDuration!! !in 1..30) throw IllegalStateException(if (bn) "ভিডিও ১ থেকে ৩০ সেকেন্ডের মধ্যে হতে হবে।" else "Video must be between 1 and 30 seconds.")
                                        }
                                        val productPayload = JSONObject().apply {
                                            put("store_id", storeId); put("name", productName.trim()); put("description", productDescription.trim())
                                            put("post_type", productPostType); put("selling_price_bdt", productPrice.toDouble()); put("stock_quantity", productStock.toInt()); put("status", "draft")
                                        }
                                        val created = org.json.JSONArray(supabaseRequest("POST", "rest/v1/products", productPayload, accessToken, "return=representation"))
                                        if (created.length() == 0) throw IllegalStateException("Product could not be created.")
                                        val productId = created.getJSONObject(0).getString("id")
                                        val mediaRows = org.json.JSONArray()
                                        if (productPostType == "photo") {
                                            selectedProductPhotos.forEachIndexed { index, uri ->
                                                val url = uploadProductMedia(context, uri, accessToken, userId, productId, index)
                                                mediaRows.put(JSONObject().put("product_id", productId).put("media_url", url).put("media_kind", "photo").put("sort_order", index))
                                            }
                                        } else {
                                            val url = uploadProductMedia(context, selectedProductVideo!!, accessToken, userId, productId, 0)
                                            mediaRows.put(JSONObject().put("product_id", productId).put("media_url", url).put("media_kind", "video").put("sort_order", 0).put("duration_seconds", videoDuration))
                                        }
                                        supabaseRequest("POST", "rest/v1/product_media", mediaRows, accessToken, "return=minimal")
                                        supabaseRequest("PATCH", "rest/v1/products?id=eq.$productId", JSONObject().put("status", "active"), accessToken, "return=minimal")
                                    }.onSuccess {
                                        notice = if (bn) "পণ্য সফলভাবে আপলোড ও প্রকাশ হয়েছে।" else "Product uploaded and published successfully."
                                        productName = ""; productDescription = ""; productPrice = ""; productStock = "1"
                                        selectedProductPhotos = emptyList(); selectedProductVideo = null
                                        catalog = fetchActiveProducts()
                                    }.onFailure { notice = if (bn) "পণ্য আপলোড হয়নি: ${it.message}" else "Product upload failed: ${it.message}" }
                                    productUploadBusy = false
                                    productUploadRequested = false
                                }
                            }
                        }
                    }
                    tab == "Inbox" -> {
                        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (bn) "ইনবক্স" else "Inbox", color = Color(0xFF29243A), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            if (accessToken.isBlank()) {
                                Text(if (bn) "মেসেজ দেখতে ও পাঠাতে প্রোফাইল থেকে লগইন করুন।" else "Sign in from Profile to view and send messages.", color = Muted)
                            } else {
                                OutlinedButton(onClick = { loadConversationsRequested = true }, modifier = Modifier.fillMaxWidth()) { Text(if (bn) "কথোপকথন রিফ্রেশ করুন" else "Refresh conversations") }
                                LaunchedEffect(loadConversationsRequested) {
                                    if (loadConversationsRequested) {
                                        runCatching { supabaseRequest("GET", "rest/v1/conversations?select=id,buyer_id,seller_id,product_id,created_at&order=created_at.desc", null, accessToken) }
                                            .onSuccess { raw ->
                                                val arr = org.json.JSONArray(raw)
                                                conversationRows = (0 until arr.length()).map { arr.getJSONObject(it) }
                                            }.onFailure { notice = it.message ?: "Could not load conversations." }
                                        loadConversationsRequested = false
                                    }
                                }
                                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(conversationRows, key = { it.optString("id") }) { convo ->
                                        val id = convo.optString("id")
                                        Card(Modifier.fillMaxWidth().clickable { activeConversationId = id }, colors = CardDefaults.cardColors(containerColor = if (activeConversationId == id) Color(0xFFFFF1E8) else Panel)) {
                                            Column(Modifier.padding(10.dp)) {
                                                Text(if (bn) "কথোপকথন" else "Conversation", color = Color(0xFF29243A), fontWeight = FontWeight.Bold)
                                                Text(id, color = Muted, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                                if (activeConversationId.isNotBlank()) {
                                    LaunchedEffect(activeConversationId) {
                                        runCatching { supabaseRequest("GET", "rest/v1/messages?select=id,sender_id,body,created_at&conversation_id=eq.$activeConversationId&order=created_at.asc", null, accessToken) }
                                            .onSuccess { raw ->
                                                val arr = org.json.JSONArray(raw)
                                                messageRows = (0 until arr.length()).map { arr.getJSONObject(it) }
                                            }.onFailure { notice = it.message ?: "Could not load messages." }
                                    }
                                    Text(if (bn) "মেসেজ" else "Messages", color = Color(0xFF29243A), fontWeight = FontWeight.Bold)
                                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        messageRows.forEach { msg ->
                                            Text(msg.optString("body"), color = Color(0xFF29243A), modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(10.dp)).padding(9.dp))
                                        }
                                    }
                                    OutlinedTextField(chatDraft, { chatDraft = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (bn) "মেসেজ লিখুন" else "Write a message") }, maxLines = 3)
                                    Button(enabled = chatDraft.isNotBlank() && !sendMessageRequested, onClick = { sendMessageRequested = true }, modifier = Modifier.fillMaxWidth()) { Text(if (bn) "পাঠান" else "Send") }
                                    LaunchedEffect(sendMessageRequested) {
                                        if (sendMessageRequested) {
                                            runCatching {
                                                val user = JSONObject(supabaseRequest("GET", "auth/v1/user", null, accessToken))
                                                val payload = JSONObject().put("conversation_id", activeConversationId).put("sender_id", user.getString("id")).put("body", chatDraft.trim())
                                                supabaseRequest("POST", "rest/v1/messages", payload, accessToken, "return=minimal")
                                            }.onSuccess {
                                                chatDraft = ""
                                                val raw = supabaseRequest("GET", "rest/v1/messages?select=id,sender_id,body,created_at&conversation_id=eq.$activeConversationId&order=created_at.asc", null, accessToken)
                                                val arr = org.json.JSONArray(raw)
                                                messageRows = (0 until arr.length()).map { arr.getJSONObject(it) }
                                            }.onFailure { notice = it.message ?: "Message could not be sent." }
                                            sendMessageRequested = false
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        Column(Modifier.fillMaxSize().padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (bn) "আপনার অ্যাকাউন্ট" else "Your account", color = Color(0xFF29243A), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            if (accessToken.isBlank()) {
                                Text(if (bn) "ইমেইল দিয়ে অ্যাকাউন্ট খুলুন বা লগইন করুন" else "Create an account or sign in with email", color = Muted)
                                OutlinedTextField(authEmail, { authEmail = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Email") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                                OutlinedTextField(authPassword, { authPassword = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(if (bn) "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)" else "Password (at least 6 characters)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(enabled = !authLoading && authEmail.contains("@") && authPassword.length >= 6, onClick = { authSignupMode = false; authLoading = true; authError = "" }, modifier = Modifier.weight(1f)) { Text(if (bn) "লগইন" else "Sign in") }
                                    OutlinedButton(enabled = !authLoading && authEmail.contains("@") && authPassword.length >= 6, onClick = { authSignupMode = true; authLoading = true; authError = "" }, modifier = Modifier.weight(1f)) { Text(if (bn) "নতুন অ্যাকাউন্ট" else "Sign up") }
                                }
                                if (authLoading) CircularProgressIndicator(color = Blue)
                                OutlinedButton(
                                    enabled = !authLoading,
                                    onClick = {
                                        authError = ""
                                        runCatching { launchGoogleOAuth(context, prefs) }
                                            .onFailure { authError = it.message ?: "Could not start Google sign-in." }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (bn) "Google দিয়ে চালিয়ে যান" else "Continue with Google")
                                }
                                if (authError.isNotBlank()) Text(authError, color = Color(0xFFE98545))
                            } else {
                                Text((if (bn) "লগইন করা আছে: " else "Signed in as: ") + signedInEmail, color = Color(0xFF9250C8))
                                Button(enabled = !loadOrders, onClick = { loadOrders = true }, modifier = Modifier.fillMaxWidth()) { Text(if (bn) "আমার অর্ডার দেখুন" else "Load my orders") }
                                LaunchedEffect(loadOrders) {
                                    if (loadOrders) {
                                        runCatching { supabaseRequest("GET", "rest/v1/orders?select=id,status,total_bdt,created_at&order=created_at.desc&limit=20", null, accessToken) }
                                            .onSuccess { raw ->
                                                val arr = org.json.JSONArray(raw)
                                                ordersText = if (arr.length() == 0) (if (bn) "এখনো কোনো অর্ডার নেই।" else "No orders yet.") else buildString {
                                                    for (i in 0 until arr.length()) {
                                                        val order = arr.getJSONObject(i)
                                                        append("• ").append(order.optString("status")).append(" — ৳").append(order.optString("total_bdt")).append("\n")
                                                    }
                                                }
                                            }.onFailure { ordersText = it.message ?: "Could not load orders." }
                                        loadOrders = false
                                    }
                                }
                                if (ordersText.isNotBlank()) Text(ordersText, color = Muted)
                                OutlinedButton(onClick = {
                                    accessToken = ""
                                    signedInEmail = ""
                                    ordersText = ""
                                    prefs.edit().remove("access_token").remove("signed_email").apply()
                                    notice = if (bn) "লগআউট হয়েছে।" else "Signed out."
                                }, modifier = Modifier.fillMaxWidth()) { Text(if (bn) "লগআউট" else "Sign out") }
                            }
                        }
                    }
                }
                if (notice.isNotBlank()) Text(notice, color = Color(0xFF9ED0FF), fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }
        }
    }
}



@Composable
private fun MavoSplashScreen(bn: Boolean) {
    Box(
        Modifier.fillMaxSize().background(Color.White)
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.size(68.dp).background(
                    Brush.linearGradient(listOf(Color(0xFFF18B48), Color(0xFFB044A0), Color(0xFF7545B7))),
                    RoundedCornerShape(21.dp)
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
            }
            Spacer(Modifier.height(9.dp))
            Text("MAVO", color = Color(0xFF29243A), fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text(
                if (bn) "সবার জন্য বাজার" else "A MARKETPLACE FOR EVERYONE",
                color = Color(0xFF9250C8), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(17.dp))
            Text(
                if (bn) "কেনাকাটা ও বিক্রির নতুন অভিজ্ঞতা" else "A new way to shop and sell",
                color = Color(0xFF29243A), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
            )
            Text(
                if (bn) "এক অ্যাপেই পণ্য খুঁজুন, কিনুন এবং নিজের পণ্য বিক্রি করুন।"
                else "Discover products, shop, and sell your own items — all in one app.",
                color = Color(0xFF777181), fontSize = 12.sp, lineHeight = 18.sp,
                modifier = Modifier.padding(top = 5.dp, bottom = 15.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8F3)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Text(
                        if (bn) "MAVO-তে যা যা পাবেন" else "WHAT YOU CAN DO WITH MAVO",
                        color = Color(0xFF7545A0), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold
                    )
                    @Composable
                    fun Feature(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                            Box(
                                Modifier.size(39.dp).background(Color.White, RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = Color(0xFF9250C8), modifier = Modifier.size(21.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(title, color = Color(0xFF29243A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(detail, color = Color(0xFF777181), fontSize = 10.sp, lineHeight = 14.sp)
                            }
                        }
                    }
                    Feature(Icons.Default.Search, if (bn) "সহজে পণ্য খুঁজুন" else "Discover products", if (bn) "বিভিন্ন ধরনের পণ্য এক জায়গায় দেখুন।" else "Explore different products in one place.")
                    Feature(Icons.Default.ShoppingBag, if (bn) "অনলাইনে কেনাকাটা" else "Shop with ease", if (bn) "পণ্যের বিস্তারিত দেখে কার্টে যোগ করুন ও অর্ডার করুন।" else "View details, add items to cart, and place orders.")
                    Feature(Icons.Default.Storefront, if (bn) "নিজের পণ্য বিক্রি" else "Sell your products", if (bn) "বিক্রেতা হওয়ার আবেদন করে নিজের পণ্য প্রকাশ করুন।" else "Apply to become a seller and list your products.")
                    Feature(Icons.Default.FavoriteBorder, if (bn) "পছন্দের তালিকা" else "Your wishlist", if (bn) "ভালো লাগা পণ্য সংরক্ষণ করে রাখুন।" else "Save products you like for later.")
                    Feature(Icons.Default.Mail, if (bn) "ইনবক্স ও চ্যাট" else "Inbox and chat", if (bn) "বিক্রেতার সঙ্গে সরাসরি যোগাযোগ করুন।" else "Contact sellers directly through chat.")
                    Feature(Icons.Default.Person, if (bn) "নিজস্ব প্রোফাইল" else "Personal profile", if (bn) "অ্যাকাউন্ট ও বিক্রির তথ্য এক জায়গায় রাখুন।" else "Keep your account and seller information together.")
                }
            }
            Spacer(Modifier.height(15.dp))
            Text(
                if (bn) "সহজ • সুন্দর • সবার জন্য" else "Simple • Beautiful • For everyone",
                color = Color(0xFF9250C8), fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(color = Color(0xFF9250C8), strokeWidth = 3.dp, modifier = Modifier.size(25.dp))
            Text(if (bn) "MAVO প্রস্তুত হচ্ছে…" else "Getting MAVO ready…", color = Color(0xFF8E8799), fontSize = 11.sp, modifier = Modifier.padding(top = 7.dp, bottom = 8.dp))
        }
    }
}

@Composable
private fun MavoAuthScreen(
    bn: Boolean,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    busy: Boolean,
    error: String,
    onGoogleClick: () -> Unit,
    onEmailLogin: (Boolean) -> Unit,
    onLanguageChange: () -> Unit
) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFFF8F4FC), Color(0xFFF4F1F8), Color(0xFFFFF8F3)))
        )
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onLanguageChange) {
                    Text(if (bn) "English" else "বাংলা", color = Color(0xFF7541A1), fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier.size(88.dp).background(
                    Brush.linearGradient(listOf(Color(0xFFF18B48), Color(0xFFB044A0), Color(0xFF7545B7))),
                    RoundedCornerShape(27.dp)
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text("MAVO", color = Color(0xFF30223D), fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
            Text(if (bn) "সবার জন্য বাজার" else "A MARKETPLACE FOR EVERYONE", color = Color(0xFF8B5AA8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Spacer(Modifier.height(34.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (bn) "স্বাগতম!" else "Welcome!", color = Color(0xFF29243A), fontSize = 29.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (bn) "কেনাকাটা ও বিক্রি শুরু করতে আপনার অ্যাকাউন্টে লগইন করুন।"
                    else "Sign in to your account to start shopping and selling.",
                    color = Color(0xFF827889), fontSize = 14.sp, lineHeight = 21.sp
                )
            }
            Spacer(Modifier.height(24.dp))
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Button(
                        onClick = onGoogleClick,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF29243A))
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(10.dp))
                        Text(if (bn) "Google দিয়ে লগইন করুন" else "Continue with Google", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f), color = Color(0xFFE9E3ED))
                        Text(if (bn) "  অথবা ইমেইল দিয়ে  " else "  OR USE EMAIL  ", color = Color(0xFF9A90A2), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        HorizontalDivider(Modifier.weight(1f), color = Color(0xFFE9E3ED))
                    }
                    OutlinedTextField(
                        value = email, onValueChange = onEmailChange, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text(if (bn) "ইমেইল" else "Email address") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = password, onValueChange = onPasswordChange, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text(if (bn) "পাসওয়ার্ড" else "Password") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = { onEmailLogin(false) },
                        enabled = !busy && email.contains("@") && password.length >= 6,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9250C8))
                    ) {
                        if (busy) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(19.dp))
                        else Text(if (bn) "লগইন করুন" else "Sign in", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { onEmailLogin(true) },
                        enabled = !busy && email.contains("@") && password.length >= 6,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (bn) "নতুন অ্যাকাউন্ট তৈরি করুন" else "Create a new account", color = Color(0xFF7541A1))
                    }
                    if (busy) Text(if (bn) "লগইন হচ্ছে…" else "Signing in…", color = Color(0xFF7541A1), fontSize = 12.sp)
                    if (error.isNotBlank()) Text(error, color = Color(0xFFD65B54), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(if (bn) "নিরাপদ কেনাকাটা • সহজ বিক্রি • MAVO" else "Secure shopping • Simple selling • MAVO", color = Color(0xFF9A90A2), fontSize = 11.sp)
        }
    }
}

private suspend fun submitSellerApplication(token: String, details: JSONObject) {
    val user = JSONObject(supabaseRequest("GET", "auth/v1/user", null, token))
    val userId = user.optString("id")
    if (userId.isBlank()) throw IllegalStateException("Could not identify your signed-in account.")
    details.put("user_id", userId)
    supabaseRequest("POST", "rest/v1/seller_applications", details, token, "return=representation")
}

private suspend fun uploadProductMedia(context: Context, uri: Uri, token: String, userId: String, productId: String, index: Int): String = withContext(Dispatchers.IO) {
    val mime = context.contentResolver.getType(uri) ?: throw IllegalStateException("Could not identify selected media type.")
    val isImage = mime.startsWith("image/")
    val isVideo = mime.startsWith("video/")
    if (!isImage && !isVideo) throw IllegalStateException("Only image or video files are allowed.")
    val extension = when (mime.lowercase()) {
        "image/jpeg" -> "jpg"; "image/png" -> "png"; "image/webp" -> "webp"; "image/gif" -> "gif"
        "video/mp4" -> "mp4"; "video/quicktime" -> "mov"; "video/webm" -> "webm"
        else -> if (isImage) "jpg" else "mp4"
    }
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IllegalStateException("Could not read selected file.")
    val maxBytes = if (isVideo) 50L * 1024L * 1024L else 10L * 1024L * 1024L
    if (bytes.isEmpty() || bytes.size.toLong() > maxBytes) throw IllegalStateException(if (isVideo) "Video must be 50 MB or smaller." else "Each photo must be 10 MB or smaller.")
    val fileName = "${System.currentTimeMillis()}_${index}.$extension"
    val objectPath = "$userId/$productId/$fileName"
    val endpoint = URL("${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/product-media/$objectPath")
    val connection = (endpoint.openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"; connectTimeout = 20000; readTimeout = 60000; doOutput = true
        setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY)
        setRequestProperty("Authorization", "Bearer $token")
        setRequestProperty("Content-Type", mime)
        setRequestProperty("x-upsert", "false")
    }
    try {
        connection.outputStream.use { it.write(bytes) }
        val code = connection.responseCode
        val response = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("Media storage upload failed ($code): $response")
    } finally { connection.disconnect() }
    "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/public/product-media/$objectPath"
}

private const val MAVO_OAUTH_REDIRECT = "com.mavo.marketplace://login-callback"

private fun randomUrlSafeToken(byteCount: Int = 32): String {
    val bytes = ByteArray(byteCount)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
}

private fun launchGoogleOAuth(context: Context, prefs: android.content.SharedPreferences) {
    val verifier = randomUrlSafeToken(32)
    val challengeBytes = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
    val challenge = Base64.encodeToString(challengeBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    prefs.edit().putString("oauth_code_verifier", verifier).apply()
    val authorizeUrl = Uri.parse("${BuildConfig.SUPABASE_URL.trimEnd('/')}/auth/v1/authorize")
        .buildUpon()
        .appendQueryParameter("provider", "google")
        .appendQueryParameter("redirect_to", MAVO_OAUTH_REDIRECT)
        .appendQueryParameter("code_challenge", challenge)
        .appendQueryParameter("code_challenge_method", "s256")
        .build()
    context.startActivity(Intent(Intent.ACTION_VIEW, authorizeUrl))
}

private suspend fun exchangeGoogleOAuthCode(code: String, verifier: String): JSONObject {
    val body = JSONObject().put("auth_code", code).put("code_verifier", verifier)
    return JSONObject(supabaseRequest("POST", "auth/v1/token?grant_type=pkce", body, null))
}

private suspend fun authenticateEmail(email: String, password: String, signup: Boolean): JSONObject {
    val body = JSONObject().put("email", email).put("password", password)
    val path = if (signup) "auth/v1/signup" else "auth/v1/token?grant_type=password"
    return JSONObject(supabaseRequest("POST", path, body, null))
}

private suspend fun syncBuyerData(token: String, wishlist: Set<String>, cart: Map<String, Int>) {
    val user = JSONObject(supabaseRequest("GET", "auth/v1/user", null, token))
    val userId = user.optString("id")
    if (userId.isBlank()) return
    val validWishlist = wishlist.filter { it.matches(Regex("[0-9a-fA-F-]{36}")) }
    if (validWishlist.isNotEmpty()) {
        val rows = org.json.JSONArray()
        validWishlist.forEach { rows.put(JSONObject().put("user_id", userId).put("product_id", it)) }
        supabaseRequest("POST", "rest/v1/wishlists", rows, token, "resolution=merge-duplicates")
    }
    val validCart = cart.filter { it.key.matches(Regex("[0-9a-fA-F-]{36}")) && it.value in 1..99 }
    if (validCart.isNotEmpty()) {
        val rows = org.json.JSONArray()
        validCart.forEach { (id, qty) -> rows.put(JSONObject().put("user_id", userId).put("product_id", id).put("quantity", qty)) }
        supabaseRequest("POST", "rest/v1/cart_items", rows, token, "resolution=merge-duplicates")
    }
}

private suspend fun supabaseRequest(method: String, path: String, body: Any?, token: String?, prefer: String? = null): String = withContext(Dispatchers.IO) {
    val base = BuildConfig.SUPABASE_URL.trimEnd('/')
    val key = BuildConfig.SUPABASE_ANON_KEY
    if (base.isBlank() || key.isBlank()) throw IllegalStateException("Supabase configuration is missing.")
    val connection = (URL("$base/$path").openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = 15000
        readTimeout = 15000
        setRequestProperty("apikey", key)
        setRequestProperty("Authorization", "Bearer ${token ?: key}")
        setRequestProperty("Accept", "application/json")
        if (body != null) {
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        if (prefer != null) setRequestProperty("Prefer", prefer)
    }
    try {
        if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            val detail = runCatching { JSONObject(response).optString("message").ifBlank { JSONObject(response).optString("msg") } }.getOrNull().orEmpty()
            throw IllegalStateException(detail.ifBlank { "MAVO server error ($code)." })
        }
        response
    } finally { connection.disconnect() }
}

private suspend fun fetchActiveProducts(): List<DemoProduct> = withContext(Dispatchers.IO) {
    val base = BuildConfig.SUPABASE_URL.trimEnd('/')
    val key = BuildConfig.SUPABASE_ANON_KEY
    if (base.isBlank() || key.isBlank()) return@withContext emptyList()
    val endpoint = URL("$base/rest/v1/products?select=id,name,description,selling_price_bdt,stores(name),categories(name_en,name_bn),product_media(media_url,media_kind,sort_order)&status=eq.active&order=created_at.desc&limit=100")
    val connection = (endpoint.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12000
        readTimeout = 12000
        setRequestProperty("apikey", key)
        setRequestProperty("Authorization", "Bearer $key")
        setRequestProperty("Accept", "application/json")
    }
    try {
        if (connection.responseCode !in 200..299) throw IllegalStateException("MAVO catalog request failed (${connection.responseCode})")
        val json = connection.inputStream.bufferedReader().use { it.readText() }
        val array = org.json.JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val store = item.optJSONObject("stores")
                val category = item.optJSONObject("categories")
                val catEn = category?.optString("name_en").orEmpty().ifBlank { "Other" }
                val catBn = category?.optString("name_bn").orEmpty().ifBlank { "অন্যান্য" }
                val price = item.optDouble("selling_price_bdt", 0.0).toInt()
                val media = item.optJSONArray("product_media")
                val imageUrl = (0 until (media?.length() ?: 0)).mapNotNull { index -> media?.optJSONObject(index) }
                    .sortedBy { it.optInt("sort_order", 0) }
                    .firstOrNull { it.optString("media_kind") == "photo" }
                    ?.optString("media_url").orEmpty()
                if (price > 0) add(DemoProduct(
                    id = item.getString("id"),
                    en = item.optString("name", "MAVO product"),
                    bn = item.optString("name", "MAVO পণ্য"),
                    price = price,
                    emoji = when { catEn.contains("fashion", true) || catBn.contains("পোশাক") -> "👕"; catEn.contains("food", true) || catBn.contains("খাবার") -> "🥬"; catEn.contains("elect", true) || catBn.contains("ইলেক") -> "📱"; catEn.contains("home", true) || catBn.contains("ঘর") -> "🏠"; else -> "🛍️" },
                    seller = store?.optString("name").orEmpty().ifBlank { "MAVO Seller" },
                    category = catEn, categoryBn = catBn, detail = item.optString("description", ""), imageUrl = imageUrl
                ))
            }
        }
    } finally { connection.disconnect() }
}
@Composable
private fun SellerDropdown(
    label: String,
    selected: String,
    options: List<Pair<String, String>>,
    bn: Boolean,
    enabled: Boolean = true,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.let { if (bn) it.first else it.second }
        ?: if (selected.isBlank()) (if (bn) "নির্বাচন করুন" else "Select an option") else selected
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                Text(selectedLabel, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(if (bn) option.first else option.second) },
                        onClick = { onSelected(option.first); expanded = false }
                    )
                }
            }
        }
    }
}
