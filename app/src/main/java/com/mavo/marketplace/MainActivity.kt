package com.mavo.marketplace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF071426)
private val Blue = Color(0xFF1677FF)
private val Ink = Color(0xFF14243B)

data class DemoProduct(val title: String, val titleBn: String, val price: String, val emoji: String, val seller: String)
private val demoProducts = listOf(
    DemoProduct("Handmade jute bag", "হাতে তৈরি পাটের ব্যাগ", "৳650", "👜", "Rangpur Crafts"),
    DemoProduct("Cotton panjabi", "সুতি পাঞ্জাবি", "৳1,250", "👔", "Deshi Wear"),
    DemoProduct("Terracotta vase", "মাটির ফুলদানি", "৳480", "🏺", "Mrittika Studio"),
    DemoProduct("Wireless earbuds", "ওয়্যারলেস ইয়ারবাড", "৳1,890", "🎧", "Gadget Point")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MavoApp() }
    }
}

@Composable
private fun MavoApp() {
    var bangla by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf("Home") }
    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Navy, surface = Color(0xFF10233D))) {
        Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0B1B33), contentColor = Color.White) {
                    listOf("Home", "Explore", "Sell", "Inbox", "Profile").forEach { tab ->
                        val icon = when (tab) {
                            "Home" -> Icons.Default.Home
                            "Explore" -> Icons.Default.Explore
                            "Sell" -> Icons.Default.Store
                            "Inbox" -> Icons.Default.Mail
                            else -> Icons.Default.Person
                        }
                        NavigationBarItem(
                            selected = selected == tab,
                            onClick = { selected = tab },
                            icon = { Icon(icon, contentDescription = tab) },
                            label = { Text(if (bangla) mapOf("Home" to "হোম", "Explore" to "এক্সপ্লোর", "Sell" to "বিক্রি", "Inbox" to "ইনবক্স", "Profile" to "প্রোফাইল").getValue(tab) else tab) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color.White, indicatorColor = Blue, unselectedIconColor = Color.LightGray, selectedTextColor = Color.White, unselectedTextColor = Color.LightGray)
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("MAVO", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                        Text("MADE FOR BANGLADESH.", color = Color(0xFF8EBEFF), fontSize = 9.sp, letterSpacing = 1.5.sp)
                    }
                    TextButton(onClick = { bangla = !bangla }) { Text(if (bangla) "EN" else "বাংলা", color = Color.White) }
                }
                Text(if (bangla) "দেশের পণ্য, দেশের মানুষের জন্য।" else "Local finds. Made for you.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text(if (bangla) "বাংলাদেশের বিক্রেতাদের পণ্য এক জায়গায় খুঁজে নিন।" else "Discover products from independent sellers across Bangladesh.", color = Color(0xFFB7C7DC), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp, bottom = 18.dp))
                OutlinedTextField(value = "", onValueChange = {}, enabled = false, placeholder = { Text(if (bangla) "পণ্য খুঁজুন" else "Search products") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Text(if (bangla) "জনপ্রিয় পণ্য" else "Popular products", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp, modifier = Modifier.padding(vertical = 16.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(demoProducts) { product ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF10233D)), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp)) {
                                Box(Modifier.fillMaxWidth().height(92.dp).background(Color(0xFF1B3B60), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                    Text(product.emoji, fontSize = 42.sp)
                                }
                                Text(if (bangla) product.titleBn else product.title, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                                Text(product.price, color = Color(0xFF77B7FF), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
                                Text(product.seller, color = Color(0xFF9AABC1), fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
                            }
                        }
                    }
                }
                Text(if (bangla) "এটি প্রাথমিক অ্যাপ শেল—লাইভ পণ্য ও কেনাকাটার জন্য ব্যাকএন্ড সংযোগ বাকি।" else "Starter app shell. Backend integration is still required for live commerce.", color = Color(0xFF8194AE), fontSize = 10.sp, modifier = Modifier.padding(vertical = 12.dp))
            }
        }
    }
}
