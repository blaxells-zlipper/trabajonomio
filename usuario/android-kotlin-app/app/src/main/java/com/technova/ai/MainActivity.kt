package com.technova.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

private const val BASE_URL = "http://10.0.2.2:8081"

private val Navy = Color(0xFF0B1319)
private val Navy2 = Color(0xFF16213E)
private val Blue = Color(0xFF0077FF)
private val Cyan = Color(0xFF00D2FF)
private val Slate = Color(0xFF64748B)
private val SoftBorder = Color(0xFFE2E8F0)
private val RecBg = Color(0xFF0D0D1A)
private val RecCard = Color(0xFF1A1A2E)

data class Product(
    val id: Long,
    val nombre: String,
    val marca: String,
    val categoria: String,
    val precio: Double,
    val stock: Int,
    val imagenUrl: String,
    val descripcion: String?,
    val descuento: Int,
    val destacado: Boolean,
    val disponible: Boolean
)

data class UserSession(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String,
    val token: String?
)

data class CartLine(
    val key: Long,
    val product: Product,
    val quantity: Int,
    val serverItemId: Long? = null
)

data class ChatMessage(
    val role: String,
    val text: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Blue,
                    secondary = Cyan,
                    background = Color.White,
                    surface = Color.White
                )
            ) {
                TechNovaApp()
            }
        }
    }
}

@Composable
fun TechNovaApp() {
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var recommendations by remember { mutableStateOf<List<Product>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var user by remember { mutableStateOf<UserSession?>(null) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Todas") }
    var brand by remember { mutableStateOf("Todas") }
    var loginOpen by remember { mutableStateOf(false) }
    var registerOpen by remember { mutableStateOf(false) }
    var cartOpen by remember { mutableStateOf(false) }
    var userMenuOpen by remember { mutableStateOf(false) }
    var profileOpen by remember { mutableStateOf(false) }
    var ordersOpen by remember { mutableStateOf(false) }
    var chatOpen by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Product?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    val cart = remember { mutableStateListOf<CartLine>() }
    val chatMessages = remember {
        mutableStateListOf(
            ChatMessage("assistant", "Hola, soy TechNova AI. Te ayudo a encontrar laptops, perifericos o accesorios segun tu presupuesto.")
        )
    }
    val scope = rememberCoroutineScope()

    fun loadAll() {
        scope.launch {
            loading = true
            products = Api.products()
            recommendations = Api.recommendations(user?.id)
            loading = false
        }
    }

    LaunchedEffect(user?.id) {
        products = Api.products()
        recommendations = Api.recommendations(user?.id)
        user?.let { cart.replaceWith(Api.cart(it.id)) }
        loading = false
    }

    val filtered = products.filter { p ->
        (category == "Todas" || p.categoria == category) &&
            (brand == "Todas" || p.marca == brand) &&
            (query.isBlank() || p.nombre.contains(query, ignoreCase = true) || p.marca.contains(query, ignoreCase = true))
    }
    val categories = listOf("Todas") + products.map { it.categoria }.distinct().sorted()
    val brands = listOf("Todas") + products.map { it.marca }.distinct().sorted()

    fun addToCart(product: Product) {
        val currentUser = user
        scope.launch {
            if (currentUser != null) {
                Api.addCart(currentUser.id, product.id)
                cart.replaceWith(Api.cart(currentUser.id))
            } else {
                val index = cart.indexOfFirst { it.product.id == product.id }
                if (index >= 0) cart[index] = cart[index].copy(quantity = cart[index].quantity + 1)
                else cart.add(CartLine(product.id, product, 1))
            }
            toast = "${product.nombre} agregado al carrito"
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = Color.White,
        bottomBar = {
            MobileNav(
                count = cart.sumOf { it.quantity },
                onHome = {},
                onCart = { cartOpen = true },
                onLogin = { if (user == null) loginOpen = true },
                onUserMenu = { if (user == null) loginOpen = true else userMenuOpen = true },
                user = user
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    HeaderMobile(
                        user = user,
                        query = query,
                        onQuery = { query = it },
                        onLogin = { loginOpen = true },
                        onCart = { cartOpen = true },
                        cartCount = cart.sumOf { it.quantity }
                    )
                }
                item { HeroMobile() }
                item {
                    RecommendationsSection(
                        products = recommendations,
                        user = user,
                        onAdd = ::addToCart,
                        onDetail = { detail = it }
                    )
                }
                item {
                    CatalogFilters(
                        categories = categories,
                        brands = brands,
                        category = category,
                        brand = brand,
                        onCategory = { category = it },
                        onBrand = { brand = it },
                        onClear = { category = "Todas"; brand = "Todas"; query = "" }
                    )
                }
                item {
                    Text(
                        text = "Nuestros Productos",
                        color = Navy,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 14.dp)
                    )
                }
                if (loading) {
                    item { LoadingBlock("Cargando productos...") }
                } else {
                    item {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.height(((filtered.size.coerceAtLeast(1) + 1) / 2 * 335).dp),
                            userScrollEnabled = false,
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)
                        ) {
                            items(filtered) { product ->
                                ProductCard(product, onAdd = ::addToCart, onDetail = { detail = product })
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }

            toast?.let {
                ToastBar(it, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
            }
            FloatingChatButton(
                onClick = { chatOpen = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 92.dp)
            )
        }
    }

    if (loginOpen) {
        LoginDialog(
            onClose = { loginOpen = false },
            onRegister = { loginOpen = false; registerOpen = true },
            onLogin = { email, password ->
                scope.launch {
                    val result = Api.login(email, password)
                    if (result != null) {
                        user = result
                        cart.replaceWith(Api.cart(result.id))
                        loginOpen = false
                        toast = "Hola, ${result.nombre}"
                        loadAll()
                    } else {
                        toast = "Credenciales incorrectas"
                    }
                }
            }
        )
    }

    if (registerOpen) {
        RegisterDialog(
            onClose = { registerOpen = false },
            onLogin = { registerOpen = false; loginOpen = true },
            onRegister = { body ->
                scope.launch {
                    if (Api.register(body)) {
                        registerOpen = false
                        loginOpen = true
                        toast = "Cuenta creada. Ahora inicia sesion."
                    } else {
                        toast = "No se pudo registrar"
                    }
                }
            }
        )
    }

    if (cartOpen) {
        CartSheet(
            lines = cart,
            user = user,
            onClose = { cartOpen = false },
            onChange = { line, qty ->
                scope.launch {
                    if (user != null && line.serverItemId != null) {
                        if (qty <= 0) Api.deleteCart(line.serverItemId) else Api.updateCart(line.serverItemId, qty)
                        cart.replaceWith(Api.cart(user!!.id))
                    } else {
                        if (qty <= 0) cart.remove(line) else cart[cart.indexOf(line)] = line.copy(quantity = qty)
                    }
                }
            },
            onCheckout = {
                toast = if (user == null) "Inicia sesion para finalizar la compra" else "Checkout disponible desde la web y listo para ampliar aqui"
            }
        )
    }

    if (userMenuOpen && user != null) {
        UserMenuSheet(
            user = user!!,
            onClose = { userMenuOpen = false },
            onProfile = { userMenuOpen = false; profileOpen = true },
            onOrders = { userMenuOpen = false; ordersOpen = true },
            onLogout = {
                user = null
                cart.clear()
                userMenuOpen = false
                toast = "Sesion cerrada"
                loadAll()
            }
        )
    }

    if (profileOpen && user != null) {
        ProfileDialog(user = user!!, onClose = { profileOpen = false })
    }

    if (ordersOpen && user != null) {
        OrdersSheet(user = user!!, onClose = { ordersOpen = false })
    }

    if (chatOpen) {
        ChatSheet(
            messages = chatMessages,
            onClose = { chatOpen = false },
            onSend = { text ->
                scope.launch {
                    chatMessages.add(ChatMessage("user", text))
                    val response = Api.chat(text)
                    chatMessages.add(ChatMessage("assistant", response))
                }
            }
        )
    }

    detail?.let { product ->
        ProductDetailDialog(
            product = product,
            onClose = { detail = null },
            onAdd = { addToCart(product) }
        )
    }
}

@Composable
fun HeaderMobile(
    user: UserSession?,
    query: String,
    onQuery: (String) -> Unit,
    onLogin: () -> Unit,
    onCart: () -> Unit,
    cartCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Navy)
            .statusBarsPadding()
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.technova_logo),
                contentDescription = "TechNova AI",
                modifier = Modifier.size(48.dp).clip(CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Text("TechNova ", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text("AI", color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.weight(1f))
            if (user == null) {
                TextButton(onClick = onLogin) {
                    Text("Cuenta", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box {
                IconButton(onClick = onCart) {
                    Text("Carrito", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (cartCount > 0) {
                    Text(
                        text = cartCount.toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                            .background(Color(0xFFFF4757), CircleShape)
                    )
                }
            }
        }
        if (user != null) {
            Text("Hola, ${user.nombre}", color = Color(0xFF94A3B8), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            leadingIcon = { Text("Buscar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            placeholder = { Text("Buscar productos...", color = Color.White.copy(alpha = 0.55f)) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.14f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedIndicatorColor = Blue,
                unfocusedIndicatorColor = Color.White.copy(alpha = 0.20f)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun HeroMobile() {
    Box(Modifier.fillMaxWidth().height(520.dp)) {
        Image(
            painter = painterResource(R.drawable.hero_section1),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(Color(0xF20D1A1F), Color(0xBF0D1A1F), Color(0x400D1A1F))))
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(26.dp)
        ) {
            Text(
                "BIENVENIDO A TECHNOVA AI!",
                color = Color(0xFFA0AEC0),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "TECNOLOGIA EN TUS MANOS",
                color = Color.White,
                fontSize = 44.sp,
                lineHeight = 48.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(64.dp))
            GradientButton("VER PRODUCTOS", Modifier.fillMaxWidth(0.75f)) {}
        }
    }
}

@Composable
fun RecommendationsSection(products: List<Product>, user: UserSession?, onAdd: (Product) -> Unit, onDetail: (Product) -> Unit) {
    if (products.isEmpty()) return
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(RecBg, Color(0xFF12122A))))
            .padding(vertical = 30.dp)
    ) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (user == null) "Los mas populares" else "Recomendados para ti, ${user.nombre}",
                color = Color(0xFFE2E8F0),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (user != null) {
                Text(
                    "Personalizado",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))), RoundedCornerShape(100.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp)) {
            items(products) { product ->
                RecommendationCard(product, onAdd, onDetail)
            }
        }
    }
}

@Composable
fun RecommendationCard(product: Product, onAdd: (Product) -> Unit, onDetail: (Product) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = RecCard),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.width(190.dp).border(1.dp, Color(0x266366F1), RoundedCornerShape(12.dp))
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Color(0xFF0F0F1F)).clickable { onDetail(product) }) {
            ProductImage(product, Modifier.fillMaxSize().padding(10.dp))
            if (product.descuento > 0) Badge("-${product.descuento}%", Color(0xFFEF4444), Modifier.align(Alignment.TopStart).padding(8.dp))
            if (product.destacado) Badge("Destacado", Color(0xFFEAB308), Modifier.align(Alignment.TopEnd).padding(8.dp), textColor = Color.Black)
        }
        Column(Modifier.padding(14.dp)) {
            Text(product.marca, color = Color(0xFF6366F1), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(product.nombre, color = Color(0xFFE2E8F0), maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onDetail(product) })
            Text("S/. ${product.precio.formatMoney()}", color = Color(0xFFA5F3FC), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onAdd(product) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(38.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) { Text("Agregar", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                IconButton(
                    onClick = {},
                    modifier = Modifier.size(38.dp).background(Color(0x1FEF4444), RoundedCornerShape(8.dp))
                ) { Text("♥", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogFilters(
    categories: List<String>,
    brands: List<String>,
    category: String,
    brand: String,
    onCategory: (String) -> Unit,
    onBrand: (String) -> Unit,
    onClear: () -> Unit
) {
    Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 20.dp, vertical = 22.dp)) {
        Text("Filtros", color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterMenu("Categoria", category, categories, onCategory)
            FilterMenu("Marca", brand, brands, onBrand)
            OutlinedButton(onClick = onClear, shape = RoundedCornerShape(8.dp)) {
                Text("Limpiar", color = Slate, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterMenu(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.width(170.dp).menuAnchor()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach {
                DropdownMenuItem(text = { Text(it) }, onClick = { onSelect(it); expanded = false })
            }
        }
    }
}

@Composable
fun ProductCard(product: Product, onAdd: (Product) -> Unit, onDetail: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, SoftBorder, RoundedCornerShape(16.dp))
    ) {
        ProductImage(product, Modifier.fillMaxWidth().height(150.dp).padding(16.dp).clickable(onClick = onDetail))
        Column(Modifier.padding(16.dp)) {
            Text(product.nombre, color = Color(0xFF0F172A), fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable(onClick = onDetail))
            Text(product.marca, color = Slate, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp))
            Text("S/. ${product.precio.formatMoney()}", color = Color(0xFF0F172A), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
            Text("Stock: ${product.stock}", color = Color(0xFF94A3B8), fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
            if (product.descuento > 0) {
                Text(
                    "-${product.descuento}%",
                    color = Color(0xFFEF4444),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp).background(Color(0xFFFEE2E2), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onAdd(product) },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(42.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) { Text("Agregar", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                IconButton(
                    onClick = {},
                    modifier = Modifier.size(42.dp).border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                ) { Text("♥", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun ProductDetailDialog(product: Product, onClose: () -> Unit, onAdd: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { GradientButton("Agregar al carrito", Modifier.fillMaxWidth(), onAdd) },
        dismissButton = { TextButton(onClick = onClose) { Text("Cerrar", color = Slate) } },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        title = {
            Column {
                ProductImage(product, Modifier.fillMaxWidth().height(210.dp))
                Spacer(Modifier.height(12.dp))
                Text(product.marca.uppercase(), color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(product.nombre, color = Navy, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column {
                Text("S/. ${product.precio.formatMoney()}", color = Navy, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(product.descripcion ?: "Producto tecnologico de TechNova AI.", color = Slate, modifier = Modifier.padding(top = 8.dp))
                Text("Stock: ${product.stock}", color = Color(0xFF94A3B8), modifier = Modifier.padding(top = 8.dp))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartSheet(
    lines: List<CartLine>,
    user: UserSession?,
    onClose: () -> Unit,
    onChange: (CartLine, Int) -> Unit,
    onCheckout: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Color.White) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.86f)) {
            Row(
                Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(RecCard, Navy2))).padding(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mi Carrito", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Text("X", color = Color(0xFF8899BB), fontWeight = FontWeight.Bold) }
            }
            if (lines.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Tu carrito esta vacio", color = Color(0xFFAAAAAA))
                }
            } else {
                LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(lines, key = { it.key }) { line ->
                        CartLineCard(line, onChange)
                    }
                }
                val total = lines.sumOf { it.product.precio * it.quantity }
                Column(Modifier.fillMaxWidth().border(1.dp, DividerDefaults.color).padding(22.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total:", color = RecCard, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("S/. ${total.formatMoney()}", color = Blue, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton(if (user == null) "Iniciar sesion para pagar" else "Proceder al pago", Modifier.fillMaxWidth(), onCheckout)
                }
            }
        }
    }
}

@Composable
fun CartLineCard(line: CartLine, onChange: (CartLine, Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFFAFAFA), RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFF0F0F0), RoundedCornerShape(12.dp)).padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        ProductImage(line.product, Modifier.size(74.dp).clip(RoundedCornerShape(8.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(line.product.nombre, color = RecCard, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("S/. ${line.product.precio.formatMoney()}", color = Color(0xFF12A05E), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                QtyButton("-") { onChange(line, line.quantity - 1) }
                Text(line.quantity.toString(), color = RecCard, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
                QtyButton("+") { onChange(line, line.quantity + 1) }
            }
        }
        IconButton(onClick = { onChange(line, 0) }) { Text("Borrar", color = Color(0xFFC0392B), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun LoginDialog(onClose: () -> Unit, onRegister: () -> Unit, onLogin: (String, String) -> Unit) {
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        title = { Text("Iniciar sesion", color = Navy, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column {
                FormField(email, { email = it }, "Correo", KeyboardType.Email)
                FormField(pass, { pass = it }, "Contrasena", KeyboardType.Password, password = true)
                TextButton(onClick = onRegister, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("No tienes cuenta? Crear cuenta", color = Blue, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = { GradientButton("Ingresar", Modifier.fillMaxWidth()) { onLogin(email, pass) } },
        dismissButton = { OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) { Text("Cerrar", color = Slate) } }
    )
}

@Composable
fun RegisterDialog(onClose: () -> Unit, onLogin: () -> Unit, onRegister: (JSONObject) -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var dni by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        title = { Text("Crear cuenta", color = Navy, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FormField(nombre, { nombre = it }, "Nombres")
                FormField(apellidos, { apellidos = it }, "Apellidos")
                FormField(correo, { correo = it }, "Correo", KeyboardType.Email)
                FormField(password, { password = it }, "Contrasena", KeyboardType.Password, true)
                FormField(telefono, { telefono = it }, "Telefono", KeyboardType.Phone)
                FormField(dni, { dni = it }, "DNI", KeyboardType.Number)
                TextButton(onClick = onLogin, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Ya tienes cuenta? Iniciar sesion", color = Blue, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            GradientButton("Registrarse", Modifier.fillMaxWidth()) {
                onRegister(JSONObject().apply {
                    put("nombre", nombre)
                    put("apellidos", apellidos)
                    put("correo", correo)
                    put("password", password)
                    put("telefono", telefono)
                    put("dni", dni)
                    put("fechaNacimiento", "2000-01-01")
                })
            }
        },
        dismissButton = { OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) { Text("Cerrar", color = Slate) } }
    )
}

@Composable
fun MobileNav(
    count: Int,
    onHome: () -> Unit,
    onCart: () -> Unit,
    onLogin: () -> Unit,
    onUserMenu: () -> Unit,
    user: UserSession?
) {
    Row(
        Modifier.fillMaxWidth().background(Navy).navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onHome) { Text("Inicio", color = Color.White, fontWeight = FontWeight.Bold) }
        TextButton(onClick = onCart) { Text("Carrito ($count)", color = Color.White, fontWeight = FontWeight.Bold) }
        TextButton(onClick = if (user == null) onLogin else onUserMenu) {
            Text(user?.nombre ?: "Cuenta", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun FloatingChatButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(64.dp)
            .background(Brush.linearGradient(listOf(Blue, Cyan)), CircleShape)
            .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("IA", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text("Chat", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserMenuSheet(
    user: UserSession,
    onClose: () -> Unit,
    onProfile: () -> Unit,
    onOrders: () -> Unit,
    onLogout: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Color.White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).background(Brush.linearGradient(listOf(Cyan, Blue)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(user.nombre.take(1).uppercase(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(user.nombre, color = Navy, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(user.correo, color = Slate, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            MenuAction("Mi perfil", "Ver y revisar tus datos de cuenta", onProfile)
            MenuAction("Mis pedidos", "Ver historial y estado de tus compras", onOrders)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                Text("Cerrar sesion", color = Color(0xFFC0392B), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun MenuAction(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .border(1.dp, SoftBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Text(title, color = Navy, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Slate, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
fun ProfileDialog(user: UserSession, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        title = { Text("Mi perfil", color = Navy, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                Text("Nombre", color = Slate, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(user.nombre, color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("Correo", color = Slate, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(user.correo, color = Navy, fontSize = 16.sp)
                Spacer(Modifier.height(12.dp))
                Text("Rol", color = Slate, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(user.rol.ifBlank { "CLIENTE" }, color = Blue, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = { GradientButton("Cerrar", Modifier.fillMaxWidth(), onClose) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersSheet(user: UserSession, onClose: () -> Unit) {
    var loading by remember { mutableStateOf(true) }
    var orders by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(user.id) {
        loading = true
        orders = Api.orders(user.id)
        loading = false
    }

    ModalBottomSheet(onDismissRequest = onClose, containerColor = Color.White) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.82f)) {
            Row(
                Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(RecCard, Navy2))).padding(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mis pedidos", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Cerrar", color = Color(0xFF8899BB), fontWeight = FontWeight.Bold) }
            }
            if (loading) {
                LoadingBlock("Cargando pedidos...")
            } else if (orders.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No tienes pedidos registrados.", color = Slate)
                }
            } else {
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(orders) { order ->
                        Text(
                            order,
                            color = Navy,
                            modifier = Modifier.fillMaxWidth().border(1.dp, SoftBorder, RoundedCornerShape(12.dp)).padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatSheet(messages: List<ChatMessage>, onClose: () -> Unit, onSend: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Color.White) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.86f)) {
            Row(
                Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Blue, Cyan))).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("TechNova AI", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Asistente de compras", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
                }
                TextButton(onClick = onClose) { Text("Cerrar", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFFF8FAFC)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { message ->
                    ChatBubble(message)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Preguntale a TechNova AI...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        val text = input.trim()
                        if (text.isNotEmpty()) {
                            input = ""
                            onSend(text)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Enviar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Text(
            text = message.text,
            color = if (isUser) Color.White else Navy,
            fontSize = 14.sp,
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .background(if (isUser) Blue else Color.White, RoundedCornerShape(14.dp))
                .border(1.dp, if (isUser) Blue else SoftBorder, RoundedCornerShape(14.dp))
                .padding(12.dp)
        )
    }
}

@Composable
fun ProductImage(product: Product, modifier: Modifier) {
    Image(
        painter = painterResource(imageFor(product.imagenUrl)),
        contentDescription = product.nombre,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        modifier = modifier.height(52.dp).background(Brush.horizontalGradient(listOf(Blue, Cyan)), RoundedCornerShape(10.dp))
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
fun FormField(value: String, onChange: (String) -> Unit, label: String, keyboard: KeyboardType = KeyboardType.Text, password: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = RoundedCornerShape(8.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Blue,
            unfocusedIndicatorColor = Color(0xFFCBD5E1),
            focusedTextColor = Color(0xFF334155),
            unfocusedTextColor = Color(0xFF334155)
        ),
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
    )
}

@Composable
fun QtyButton(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(32.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
        Text(text, color = Color(0xFF444444), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier, textColor: Color = Color.White) {
    Text(
        text,
        color = textColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.background(color, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 3.dp)
    )
}

@Composable
fun ToastBar(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = Color(0xFF0BE0AB),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(bottom = 74.dp).background(Color.Black, RoundedCornerShape(10.dp)).padding(horizontal = 18.dp, vertical = 12.dp)
    )
}

@Composable
fun LoadingBlock(text: String) {
    Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Slate)
    }
}

private fun MutableList<CartLine>.replaceWith(next: List<CartLine>) {
    clear()
    addAll(next)
}

@DrawableRes
private fun imageFor(path: String): Int {
    val normalized = path.substringAfterLast('/').lowercase()
    return when (normalized) {
        "technova-logo.png" -> R.drawable.technova_logo
        "laptop-loq15.jpg" -> R.drawable.laptop_loq15
        "laptop-victus15.jpg" -> R.drawable.laptop_victus15
        "laptop-asus15.jpg" -> R.drawable.laptop_asus15
        "laptop-acer5.jpg" -> R.drawable.laptop_acer5
        "audifono-logitech.jpg" -> R.drawable.audifono_logitech
        "auricular-hyperxcloud.jpg" -> R.drawable.auricular_hyperxcloud
        "audifono-razerkrakenx.jpg" -> R.drawable.audifono_razerkrakenx
        "audifono-razerkrakenv3x.jpg" -> R.drawable.audifono_razerkrakenv3x
        "auricular-bluetoothsony.jpg" -> R.drawable.auricular_bluetoothsony
        "teclado-redragon.jpg" -> R.drawable.teclado_redragon
        "teclado-logitechg213.jpg" -> R.drawable.teclado_logitechg213
        "teclado-razer.jpg" -> R.drawable.teclado_razer
        "mouse-logitechg203.jpg" -> R.drawable.mouse_logitechg203
        "mouse-logitechg502.jpg" -> R.drawable.mouse_logitechg502
        "mouse-deathadder.jpg" -> R.drawable.mouse_deathadder
        "monitor-lg24.jpg" -> R.drawable.monitor_lg24
        "monitor-odysseyg3.jpg" -> R.drawable.monitor_odysseyg3
        "monitor-aoc27.jpg" -> R.drawable.monitor_aoc27
        "ssd-kingstona400.jpg" -> R.drawable.ssd_kingstona400
        "ssd-samsung1tb.jpg" -> R.drawable.ssd_samsung1tb
        "ssd-blue1tb.jpg" -> R.drawable.ssd_blue1tb
        "router-tp-link.jpg" -> R.drawable.router_tplink
        "camara-logitechc920.jpg" -> R.drawable.camara_logitechc920
        "microfono-hyperx.jpg" -> R.drawable.microfono_hyperx
        "laptop-coolerbase.jpg" -> R.drawable.laptop_coolerbase
        "usb-hub3.0.jpg" -> R.drawable.usb_hub30
        "mochila-laptop.jpg" -> R.drawable.mochila_laptop
        else -> R.drawable.technova_logo
    }
}

private object Api {
    suspend fun products(): List<Product> = getArray("/productos").mapJsonProducts()

    suspend fun recommendations(userId: Long?): List<Product> {
        val path = if (userId == null) "/recomendaciones" else "/recomendaciones?usuarioId=$userId"
        return getArray(path).mapJsonProducts()
    }

    suspend fun cart(userId: Long): List<CartLine> = withContext(Dispatchers.IO) {
        val arr = getArray("/carrito/$userId")
        List(arr.length()) { index ->
            val item = arr.getJSONObject(index)
            CartLine(
                key = item.optLong("id"),
                serverItemId = item.optLong("id"),
                quantity = item.optInt("cantidad", 1),
                product = item.getJSONObject("producto").toProduct()
            )
        }
    }

    suspend fun addCart(userId: Long, productId: Long) {
        post("/carrito/agregar", JSONObject().put("usuarioId", userId).put("productoId", productId))
    }

    suspend fun updateCart(itemId: Long, quantity: Int) {
        put("/carrito/actualizar/$itemId", JSONObject().put("cantidad", quantity))
    }

    suspend fun deleteCart(itemId: Long) {
        request("/carrito/eliminar/$itemId", "DELETE", null)
    }

    suspend fun orders(userId: Long): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            val arr = getArray("/pedidos/usuario/$userId")
            List(arr.length()) { index ->
                val order = arr.getJSONObject(index)
                val numero = order.optString("numeroOrden", "Pedido #${order.optLong("id")}")
                val estado = order.optString("estado", "PENDIENTE")
                val total = order.optDouble("total", 0.0).formatMoney()
                "$numero\nEstado: $estado\nTotal: S/. $total"
            }
        }.getOrDefault(emptyList())
    }

    suspend fun chat(message: String): String = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject()
                .put("mensaje", message)
                .put("historial", JSONArray())
            post("/chat/mensaje", body).optString("respuesta", "No pude responder en este momento.")
        }.getOrDefault("Lo siento, no pude conectar con TechNova AI.")
    }

    suspend fun login(email: String, password: String): UserSession? = withContext(Dispatchers.IO) {
        runCatching {
            val obj = post("/usuarios/login", JSONObject().put("correo", email).put("password", password))
            UserSession(
                id = obj.optLong("id"),
                nombre = obj.optString("nombre"),
                correo = obj.optString("correo"),
                rol = obj.optString("rol"),
                token = obj.optString("token", null)
            )
        }.getOrNull()
    }

    suspend fun register(body: JSONObject): Boolean = withContext(Dispatchers.IO) {
        runCatching { post("/usuarios/registro", body); true }.getOrDefault(false)
    }

    private suspend fun getArray(path: String): JSONArray = withContext(Dispatchers.IO) {
        JSONArray(request(path, "GET", null))
    }

    private suspend fun post(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        JSONObject(request(path, "POST", body))
    }

    private suspend fun put(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        JSONObject(request(path, "PUT", body))
    }

    private fun request(path: String, method: String, body: JSONObject?): String {
        val connection = (URL("$BASE_URL$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/json")
            if (body != null) {
                doOutput = true
                OutputStreamWriter(outputStream).use { it.write(body.toString()) }
            }
        }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val text = stream.bufferedReader().use(BufferedReader::readText)
        if (connection.responseCode !in 200..299) error(text)
        return text
    }
}

private fun JSONArray.mapJsonProducts(): List<Product> =
    List(length()) { index -> getJSONObject(index).toProduct() }

private fun JSONObject.toProduct(): Product =
    Product(
        id = optLong("id"),
        nombre = optString("nombre"),
        marca = optString("marca"),
        categoria = optString("categoria"),
        precio = optDouble("precio"),
        stock = optInt("stock"),
        imagenUrl = optString("imagenUrl"),
        descripcion = optString("descripcion").takeIf { it.isNotBlank() && it != "null" },
        descuento = optInt("descuento", 0),
        destacado = optBoolean("destacado", false),
        disponible = optBoolean("disponible", true)
    )

private fun Double.formatMoney(): String = "%,.2f".format(this)
