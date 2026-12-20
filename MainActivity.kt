package com.budgetpro.ai

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

private val Bg = Color(0xFF090D16)
private val Panel = Color(0xFF141B29)
private val Panel2 = Color(0xFF1B2434)
private val Gold = Color(0xFFD8B56D)
private val Green = Color(0xFF4FD1A1)
private val Muted = Color(0xFF98A4B7)
private val White = Color(0xFFF4F6FA)
private val Red = Color(0xFFFF7777)

data class Tx(val title: String, val category: String, val amount: Double, val income: Boolean, val date: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BudgetProApp(this) }
    }
}

@Composable
fun BudgetProApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("budget_pro_ai", Context.MODE_PRIVATE) }
    var salary by remember { mutableStateOf(prefs.getString("salary", "85000") ?: "85000") }
    var transactions by remember { mutableStateOf(listOf(
        Tx("Salaire mensuel", "Revenu", 85000.0, true, "Aujourd'hui"),
        Tx("Courses alimentaires", "Alimentation", 8500.0, false, "Aujourd'hui"),
        Tx("Carburant", "Transport", 3200.0, false, "Hier"),
        Tx("Facture Internet", "Factures", 2500.0, false, "Hier")
    )) }
    var page by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var showSalary by remember { mutableStateOf(false) }
    var showAiSettings by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf(prefs.getString("pin", "") ?: "") }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "https://api.openai.com/v1/chat/completions") ?: "") }
    var apiKey by remember { mutableStateOf(prefs.getString("apikey", "") ?: "") }
    var model by remember { mutableStateOf(prefs.getString("model", "gpt-4o-mini") ?: "gpt-4o-mini") }
    val income = transactions.filter { it.income }.sumOf { it.amount }
    val expenses = transactions.filterNot { it.income }.sumOf { it.amount }
    val balance = income - expenses
    val fmt: (Double) -> String = { "%,.0f DA".format(it).replace(',', ' ') }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Gold, secondary = Green, background = Bg, surface = Panel,
        onBackground = White, onSurface = White
    )) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    val labels = listOf("Accueil", "Opérations", "Tickets", "Budgets", "Prix", "Assistant", "Plus")
                    val icons = listOf(Icons.Default.Dashboard, Icons.Default.SwapHoriz, Icons.Default.ReceiptLong, Icons.Default.PieChart, Icons.Default.CompareArrows, Icons.Default.AutoAwesome, Icons.Default.MoreHoriz)
                    labels.forEachIndexed { i, label ->
                        NavigationBarItem(
                            selected = page == i, onClick = { page = i },
                            icon = { Icon(icons[i], null) }, label = { Text(label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Panel2, unselectedIconColor = Muted, unselectedTextColor = Muted)
                        )
                    }
                }
            }
        ) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("BUDGET PRO", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Intelligence financière", color = Muted, fontSize = 11.sp)
                    }
                    Surface(color = Panel2, shape = CircleShape) {
                        Icon(Icons.Default.NotificationsNone, null, tint = Gold, modifier = Modifier.padding(10.dp).size(20.dp))
                    }
                }
                when (page) {
                    0 -> Dashboard(salary, income, expenses, balance, transactions, fmt, { showSalary = true }, { page = 1 })
                    1 -> Operations(transactions, fmt, { showAdd = true }, { tx -> transactions = transactions - tx })
                    2 -> ReceiptScreen(context, onAdd = { tx -> transactions = listOf(tx) + transactions; page = 1 })
                    3 -> Budgets(expenses, fmt)
                    4 -> PriceCompareScreen(context)
                    5 -> AiScreen(balance, expenses, income, transactions, endpoint, apiKey, model, { showAiSettings = true })
                    else -> MoreScreen(pin, { showSalary = true }, { showAiSettings = true }, { page = 0 })
                }
            }
        }
        if (showAdd) AddTransactionDialog({ showAdd = false }) { tx -> transactions = listOf(tx) + transactions; showAdd = false }
        if (showSalary) InputDialog("Salaire mensuel", salary, "Montant en DA", { showSalary = false }) {
            salary = it; prefs.edit().putString("salary", it).apply(); showSalary = false
        }
        if (showAiSettings) AiSettingsDialog(endpoint, apiKey, model, pin, { showAiSettings = false }) { e, k, m, p ->
            endpoint=e; apiKey=k; model=m; pin=p
            prefs.edit().putString("endpoint",e).putString("apikey",k).putString("model",m).putString("pin",p).apply()
            showAiSettings=false
        }
    }
}

@Composable
fun Header(title: String, subtitle: String) {
    Column(Modifier.padding(top = 8.dp, bottom = 14.dp)) {
        Text(title, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = White)
        Text(subtitle, fontSize = 12.sp, color = Muted)
    }
}
@Composable
fun MoneyCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text(value, color = accent, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }
    }
}
@Composable
fun Dashboard(salary: String, income: Double, expenses: Double, balance: Double, tx: List<Tx>, fmt: (Double)->String, edit:()->Unit, more:()->Unit) {
    Header("Vue d'ensemble", "Votre situation financière en un coup d'œil")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("SOLDE DISPONIBLE", color = Muted, fontSize = 11.sp, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.VerifiedUser, null, tint = Gold, modifier = Modifier.size(18.dp))
                    }
                    Text(fmt(balance), color = White, fontSize = 31.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Salaire configuré : $salary DA", color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = edit) { Text("Modifier", color = Gold) }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MoneyCard("Revenus", fmt(income), Green, Modifier.weight(1f))
                MoneyCard("Dépenses", fmt(expenses), Red, Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Répartition du mois", color = White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    val ratio = if (income > 0) (expenses / income).toFloat().coerceIn(0f,1f) else 0f
                    LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().height(9.dp), color = Gold, trackColor = Panel2)
                    Spacer(Modifier.height(8.dp))
                    Text("${(ratio*100).toInt()} % des revenus consommés", color = Muted, fontSize = 12.sp)
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Dernières opérations", fontWeight = FontWeight.Bold, color = White, modifier = Modifier.weight(1f))
                TextButton(onClick = more) { Text("Tout voir", color = Gold) }
            }
        }
        items(tx.take(4)) { TransactionRow(it, fmt) }
    }
}
@Composable
fun TransactionRow(tx: Tx, fmt: (Double)->String, onDelete:(()->Unit)? = null) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).background(Panel2, CircleShape), contentAlignment = Alignment.Center) {
            Icon(if(tx.income) Icons.Default.TrendingUp else Icons.Default.ShoppingBag, null, tint = if(tx.income) Green else Gold)
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(tx.title, color = White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text("${tx.category} • ${tx.date}", color = Muted, fontSize = 10.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text((if(tx.income) "+" else "−") + fmt(tx.amount), color = if(tx.income) Green else White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            if (onDelete != null) Text("Supprimer", color = Red, fontSize = 10.sp, modifier = Modifier.clickable { onDelete() })
        }
    }
}
@Composable
fun Operations(tx: List<Tx>, fmt:(Double)->String, add:()->Unit, delete:(Tx)->Unit) {
    Header("Opérations", "Suivez chaque mouvement de votre argent")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Historique", color = White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Button(onClick=add, colors=ButtonDefaults.buttonColors(containerColor=Gold, contentColor=Bg)) { Icon(Icons.Default.Add,null); Text("Ajouter") }
    }
    Spacer(Modifier.height(10.dp))
    LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp)) { items(tx) { TransactionRow(it,fmt) { delete(it) } } }
}
@Composable
fun Budgets(expenses: Double, fmt:(Double)->String) {
    Header("Budgets", "Contrôlez vos plafonds de dépenses")
    val cats = listOf("Logement" to 25000.0, "Alimentation" to 18000.0, "Transport" to 9000.0, "Factures" to 7000.0, "Famille" to 10000.0, "Santé" to 5000.0, "Loisirs" to 4000.0, "Épargne" to 12000.0)
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { Card(colors=CardDefaults.cardColors(containerColor=Panel2), shape=RoundedCornerShape(18.dp)) { Column(Modifier.padding(16.dp)) { Text("Budget global indicatif",color=Muted,fontSize=11.sp); Text(fmt(cats.sumOf{it.second}),color=Gold,fontSize=24.sp,fontWeight=FontWeight.Bold); Text("Personnalisez vos enveloppes depuis les paramètres dans une prochaine évolution.",color=Muted,fontSize=11.sp) } } }
        items(cats) { (name, amount) ->
            Card(colors=CardDefaults.cardColors(containerColor=Panel), shape=RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row { Text(name,color=White,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f)); Text(fmt(amount),color=Gold,fontSize=12.sp) }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress={ (expenses/amount).toFloat().coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth().height(6.dp),color=if(expenses>amount) Red else Green,trackColor=Panel2)
                }
            }
        }
    }
}
@Composable
fun AiScreen(balance:Double, expenses:Double, income:Double, tx:List<Tx>, endpoint:String, key:String, model:String, settings:()->Unit) {
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("Bonjour ! Je suis votre assistant financier. Je peux analyser vos dépenses, proposer un budget et vous aider à préparer vos objectifs d'épargne.") }
    var loading by remember { mutableStateOf(false) }
    Header("Assistant IA", "Votre copilote financier personnel")
    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp), modifier=Modifier.weight(1f,false)) {
        item {
            Card(colors=CardDefaults.cardColors(containerColor=Panel2),shape=RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome,null,tint=Gold)
                        Text(" BUDGET AI",color=Gold,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick=settings){Text("Configurer",color=Muted)}
                    }
                    Text(answer,color=White,fontSize=13.sp,lineHeight=19.sp,modifier=Modifier.padding(top=10.dp))
                    if(loading) { Spacer(Modifier.height(10.dp)); LinearProgressIndicator(color=Gold,modifier=Modifier.fillMaxWidth()) }
                }
            }
        }
        item {
            Text("Analyses instantanées",color=White,fontWeight=FontWeight.Bold)
            val local = listOf(
                "Taux de dépenses : ${if(income>0) (expenses/income*100).toInt() else 0}% des revenus.",
                "Solde calculé : ${"%,.0f".format(balance)} DA.",
                if(balance<0) "Attention : vos dépenses dépassent vos revenus." else "Votre solde est positif. Pensez à réserver une part à l'épargne."
            )
            local.forEach { Text("• $it",color=Muted,fontSize=12.sp,modifier=Modifier.padding(vertical=3.dp)) }
        }
        item {
            OutlinedTextField(question,{question=it},modifier=Modifier.fillMaxWidth(),label={Text("Posez une question à votre IA")},placeholder={Text("Comment économiser 10 000 DA ?")},shape=RoundedCornerShape(16.dp),colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Gold,focusedLabelColor=Gold,unfocusedBorderColor=Panel2))
            Button(onClick={
                if(question.isNotBlank() && key.isNotBlank()) {
                    loading=true
                    val q=question
                    thread {
                        val result = callAi(endpoint,key,model,q,balance,expenses,income)
                        android.os.Handler(android.os.Looper.getMainLooper()).post { answer=result; loading=false }
                    }
                } else answer = "Pour utiliser l'IA connectée, ouvrez Configurer et ajoutez votre point d'accès et votre clé API. Les analyses hors ligne restent disponibles."
            },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Gold,contentColor=Bg),enabled=!loading) {
                Icon(Icons.Default.Send,null); Text("  Demander à l'IA")
            }
        }
    }
}
fun callAi(endpoint:String, apiKey:String, model:String, question:String, balance:Double, expenses:Double, income:Double):String {
    return try {
        val conn=URL(endpoint).openConnection() as HttpURLConnection
        conn.requestMethod="POST"; conn.connectTimeout=15000; conn.readTimeout=30000
        conn.setRequestProperty("Content-Type","application/json")
        conn.setRequestProperty("Authorization","Bearer $apiKey")
        conn.doOutput=true
        val system="Tu es un assistant de budget personnel. Réponds en français, clairement, sans inventer. Devise: DZD/DA. Données fournies par l'utilisateur: revenus=${income} DA, dépenses=${expenses} DA, solde=${balance} DA. Ne prétends pas être conseiller financier."
        val body=JSONObject().put("model",model).put("messages",org.json.JSONArray()
            .put(JSONObject().put("role","system").put("content",system))
            .put(JSONObject().put("role","user").put("content",question))).put("temperature",0.4).toString()
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val stream=if(conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val raw=stream.bufferedReader().use{it.readText()}
        if(conn.responseCode !in 200..299) "Erreur du service IA (${conn.responseCode}). Vérifiez la configuration du fournisseur." 
        else JSONObject(raw).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    } catch(e:Exception) { "Connexion IA impossible : ${e.message ?: "erreur inconnue"}. Vérifiez Internet et la configuration." }
}


@Composable
fun ReceiptScreen(context: Context, onAdd: (Tx) -> Unit) {
    var recognizedText by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Courses / Alimentation") }
    var scanMessage by remember { mutableStateOf("Photographie ou sélectionne un ticket pour lire automatiquement son contenu.") }
    var scanning by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scanning = true
            ready = false
            scanMessage = "Lecture du ticket en cours…"
            try {
                val image = InputImage.fromFilePath(context, uri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        recognizedText = result.text
                        val lines = result.text.lines().map { it.trim() }.filter { it.isNotBlank() }
                        merchant = lines.firstOrNull()?.take(50) ?: "Commerce"
                        // Heuristic: detect amount-like values, prioritize lines containing total labels.
                        val totalLine = lines.lastOrNull { line ->
                            val low = line.lowercase()
                            low.contains("total") || low.contains("net à payer") || low.contains("net a payer") ||
                                low.contains("à payer") || low.contains("a payer") || low.contains("amount due")
                        }
                        val candidates = (totalLine?.let { listOf(it) } ?: emptyList()) + lines.asReversed()
                        val numberRegex = Regex("""(?<!\d)(\d{1,3}(?:[ .]\d{3})+(?:[,.]\d{1,2})?|\d+(?:[,.]\d{1,2})?)(?!\d)""")
                        val found = candidates.asSequence().flatMap { line ->
                            numberRegex.findAll(line).map { it.groupValues[1].replace(" ", "").replace(".", "").replace(",", ".") }
                        }.mapNotNull { it.toDoubleOrNull() }.firstOrNull { it > 0.0 && it < 100000000.0 }
                        amount = found?.let { "%.2f".format(java.util.Locale.US, it) } ?: ""
                        val all = result.text.lowercase()
                        category = when {
                            listOf("superette", "supermarch", "epicerie", "épicerie", "aliment", "lait", "pain").any { it in all } -> "Courses / Alimentation"
                            listOf("pharm", "para", "médicament", "medicament").any { it in all } -> "Santé"
                            listOf("station", "carburant", "essence", "diesel").any { it in all } -> "Transport"
                            listOf("restaurant", "café", "cafe", "snack").any { it in all } -> "Restaurant"
                            else -> "Autres achats"
                        }
                        ready = true
                        scanning = false
                        scanMessage = if (amount.isBlank()) "Ticket lu, mais le total n'a pas été identifié avec certitude. Vérifie et saisis le montant." else "Ticket lu. Vérifie le commerce, le montant et la catégorie avant validation."
                        recognizer.close()
                    }
                    .addOnFailureListener { error ->
                        scanning = false
                        scanMessage = "Lecture impossible : ${error.localizedMessage ?: "réessaie avec une photo plus nette"}"
                        recognizer.close()
                    }
            } catch (e: Exception) {
                scanning = false
                scanMessage = "Impossible d'ouvrir cette image. Essaie une autre photo."
            }
        }
    }

    Header("Scanner un ticket", "Photo → reconnaissance → vérification → dépense")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.fillMaxWidth().height(112.dp).background(Panel, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.DocumentScanner, null, tint = Gold, modifier = Modifier.size(35.dp))
                            Text("Scanner un reçu ou ticket", color = White, fontWeight = FontWeight.SemiBold)
                            Text("Photo nette, ticket entier et bien éclairé", color = Muted, fontSize = 10.sp)
                        }
                    }
                    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Bg), enabled = !scanning) {
                        Icon(Icons.Default.PhotoCamera, null); Text(if (scanning) "  Analyse en cours…" else "  Photographier / choisir une image")
                    }
                    Text(scanMessage, color = Muted, fontSize = 11.sp)
                    if (scanning) LinearProgressIndicator(color = Gold, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (ready) {
            item {
                Text("Vérifier les informations détectées", color = White, fontWeight = FontWeight.Bold)
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(merchant, { merchant = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Commerce") })
                        OutlinedTextField(amount, { amount = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Total payé (DA)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(category, { category = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Rubrique d'achat") })
                        Button(onClick = {
                            val value = amount.replace(" ", "").replace(",", ".").toDoubleOrNull()
                            if (value == null || value <= 0) scanMessage = "Corrige le montant avant d'enregistrer."
                            else {
                                onAdd(Tx("Ticket • ${merchant.ifBlank { "Achat" }}", category, value, false, "Aujourd'hui"))
                            }
                        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Bg)) {
                            Icon(Icons.Default.CheckCircle, null); Text("  Ajouter aux dépenses")
                        }
                    }
                }
            }
            item {
                Text("Texte reconnu (contrôle)", color = White, fontWeight = FontWeight.SemiBold)
                Text(recognizedText, color = Muted, fontSize = 10.sp, lineHeight = 14.sp,
                    modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(12.dp))
            }
        }
        item {
            Text("La reconnaissance automatique peut confondre les chiffres, la TVA ou le total. Vérifie toujours le montant et la catégorie avant d'ajouter la dépense.", color = Muted, fontSize = 11.sp)
        }
    }
}

data class PriceOffer(val seller: String, val price: Double, val source: String, val details: String)

@Composable
fun PriceCompareScreen(context: Context) {
    var product by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var seller by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("Magasin physique") }
    var details by remember { mutableStateOf("") }
    var offers by remember { mutableStateOf(listOf<PriceOffer>()) }
    var message by remember { mutableStateOf("Compare les offres en ligne et les prix relevés en magasin.") }
    val cheapest = offers.minByOrNull { it.price }
    val fmt: (Double) -> String = { "%,.0f DA".format(it).replace(',', ' ') }

    Header("Comparateur de prix", "Tous produits • Internet & magasins")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Quel article veux-tu acheter ?", color = White, fontWeight = FontWeight.Bold)
                    OutlinedTextField(product, { product = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Produit, marque ou référence") }, placeholder = { Text("Ex. Samsung A56 256 Go") })
                    OutlinedTextField(target, { target = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Prix maximum souhaité (DA)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Button(onClick = {
                        if (product.isBlank()) message = "Saisis d'abord le nom de l'article."
                        else {
                            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sahelsearch.com/fr"))) }
                            catch (_: Exception) { message = "Impossible d'ouvrir le navigateur." }
                            message = "Comparateur en ligne ouvert. Vérifie la référence, le stock et les frais de livraison."
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Bg)) {
                        Icon(Icons.Default.Language, null); Text("  Comparer sur Internet")
                    }
                    Text("La recherche en ligne s'ouvre dans le navigateur. Ajoute les prix des magasins physiques ci-dessous.", color = Muted, fontSize = 11.sp)
                }
            }
        }
        item {
            Text("Ajouter un prix relevé", color = White, fontWeight = FontWeight.Bold)
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(seller, { seller = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nom du vendeur / boutique") })
                    OutlinedTextField(price, { price = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Prix en DA") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = source == "Magasin physique", onClick = { source = "Magasin physique" }, label = { Text("Magasin") })
                        FilterChip(selected = source == "Boutique en ligne", onClick = { source = "Boutique en ligne" }, label = { Text("En ligne") })
                    }
                    OutlinedTextField(details, { details = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Modèle, garantie, livraison…") })
                    Button(onClick = {
                        val p = price.replace(" ", "").replace(",", ".").toDoubleOrNull()
                        if (product.isBlank() || seller.isBlank() || p == null || p <= 0) message = "Renseigne le produit, le vendeur et un prix valide."
                        else { offers = offers + PriceOffer(seller, p, source, details); seller = ""; price = ""; details = ""; message = "Offre ajoutée." }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Panel2, contentColor = Gold)) {
                        Icon(Icons.Default.Add, null); Text("  Ajouter cette offre")
                    }
                }
            }
        }
        if (offers.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Comparaison : $product", color = White, fontWeight = FontWeight.Bold)
                        Text("Meilleur prix saisi : ${cheapest?.let { fmt(it.price) } ?: "—"}", color = Green, fontWeight = FontWeight.Bold)
                        val targetValue = target.replace(" ", "").replace(",", ".").toDoubleOrNull()
                        if (targetValue != null && cheapest != null)
                            Text(if (cheapest.price <= targetValue) "L'offre respecte ton prix cible." else "Le meilleur prix dépasse ton prix cible.", color = Muted, fontSize = 11.sp)
                    }
                }
            }
            items(offers.sortedBy { it.price }) { offer ->
                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(offer.seller, color = White, fontWeight = FontWeight.SemiBold)
                        Text("${offer.source} • ${offer.details}", color = Muted, fontSize = 10.sp)
                    }
                    Text(fmt(offer.price), color = if (offer == cheapest) Green else Gold, fontWeight = FontWeight.Bold)
                }
            }
            item { TextButton(onClick = { offers = emptyList() }) { Text("Effacer les offres de cette session", color = Red) } }
        }
        item { Text(message, color = Muted, fontSize = 11.sp) }
        item { Text("Compare la même référence, l'état, la garantie, la disponibilité et les frais de livraison. Les prix physiques sont saisis manuellement.", color = Muted, fontSize = 11.sp) }
    }
}

@Composable
fun MoreScreen(pin:String, salary:()->Unit, ai:()->Unit, home:()->Unit) {
    Header("Plus", "Personnalisez votre espace financier")
    val items=listOf("Salaire et devise" to Icons.Default.AccountBalanceWallet,"Assistant IA et connexion" to Icons.Default.AutoAwesome,"Sécurité PIN et biométrie" to Icons.Default.Fingerprint,"Rapports et export" to Icons.Default.Assessment,"Sauvegarde locale" to Icons.Default.Backup)
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        items(items) { (label,icon) ->
            Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(14.dp)).clickable { if(label.startsWith("Salaire")) salary() else if(label.startsWith("Assistant")) ai() }.padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                Icon(icon,null,tint=Gold); Text(label,color=White,modifier=Modifier.weight(1f).padding(start=12.dp)); Icon(Icons.Default.ChevronRight,null,tint=Muted)
            }
        }
        item { Text("Version 1.0.0 • BUDGET PRO AI",color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=16.dp)) }
    }
}
@Composable
fun AddTransactionDialog(close:()->Unit, save:(Tx)->Unit) {
    var title by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Alimentation") }; var income by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest=close,containerColor=Panel,title={Text("Nouvelle opération",color=White)},text={
        Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
            OutlinedTextField(title,{title=it},label={Text("Libellé")})
            OutlinedTextField(amount,{amount=it},label={Text("Montant en DA")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            OutlinedTextField(category,{category=it},label={Text("Catégorie")})
            Row(verticalAlignment=Alignment.CenterVertically) {
                FilterChip(selected=!income,onClick={income=false},label={Text("Dépense")})
                Spacer(Modifier.width(8.dp)); FilterChip(selected=income,onClick={income=true},label={Text("Revenu")})
            }
        }
    },confirmButton={TextButton(onClick={amount.toDoubleOrNull()?.let{save(Tx(title.ifBlank{"Opération"},category,it,income,"Aujourd'hui"))} ?: close()}){Text("Enregistrer",color=Gold)}},dismissButton={TextButton(onClick=close){Text("Annuler",color=Muted)}})
}
@Composable
fun InputDialog(title:String, initial:String, label:String, close:()->Unit, save:(String)->Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest=close,containerColor=Panel,title={Text(title,color=White)},text={OutlinedTextField(value,{value=it},label={Text(label)},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))},confirmButton={TextButton(onClick={save(value)}){Text("Enregistrer",color=Gold)}},dismissButton={TextButton(onClick=close){Text("Annuler",color=Muted)}})
}
@Composable
fun AiSettingsDialog(endpoint:String, key:String, model:String, pin:String, close:()->Unit, save:(String,String,String,String)->Unit) {
    var e by remember { mutableStateOf(endpoint) }; var k by remember { mutableStateOf(key) }; var m by remember { mutableStateOf(model) }; var p by remember { mutableStateOf(pin) }
    AlertDialog(onDismissRequest=close,containerColor=Panel,title={Text("Configuration sécurisée",color=White)},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("IA connectée – API compatible OpenAI",color=Gold,fontSize=12.sp)
            OutlinedTextField(e,{e=it},label={Text("URL API")})
            OutlinedTextField(k,{k=it},label={Text("Clé API")})
            OutlinedTextField(m,{m=it},label={Text("Modèle IA")})
            Divider(color=Panel2)
            OutlinedTextField(p,{p=it},label={Text("Code PIN (4 à 8 chiffres)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.NumberPassword))
            Text("Ne partagez jamais votre clé API. Pour un usage public, une passerelle serveur sécurisée est préférable.",color=Muted,fontSize=10.sp)
        }
    },confirmButton={TextButton(onClick={save(e,k,m,p)}){Text("Enregistrer",color=Gold)}},dismissButton={TextButton(onClick=close){Text("Annuler",color=Muted)}})
}
