package kz.automarket.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import java.text.NumberFormat
import java.util.Locale

// Data model, validation, SQLite and UI are all contained in this Kotlin file.
data class Car(val id: Long = 0, val make: String, val model: String, val year: Int,
               val price: Long, val mileage: Int, val city: String, val phone: String,
               val description: String, val favorite: Boolean = false, val sold: Boolean = false)

object CarRules {
    fun valid(make: String, model: String, year: Int?, price: Long?, mileage: Int?, city: String): Boolean =
        make.isNotBlank() && model.isNotBlank() && city.isNotBlank() &&
            year != null && year in 1900..2100 && price != null && price in 1..10_000_000_000L &&
            mileage != null && mileage in 0..10_000_000
    fun money(price: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(price).replace(',', ' ') + " ₸"
}

class MarketDb(context: Context) : SQLiteOpenHelper(context, "automarket.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE cars(id INTEGER PRIMARY KEY AUTOINCREMENT, make TEXT NOT NULL, model TEXT NOT NULL, year INTEGER NOT NULL, price INTEGER NOT NULL, mileage INTEGER NOT NULL, city TEXT NOT NULL, phone TEXT NOT NULL, description TEXT NOT NULL, favorite INTEGER NOT NULL DEFAULT 0, sold INTEGER NOT NULL DEFAULT 0)""")
        db.execSQL("CREATE TABLE feedback(id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT NOT NULL, message TEXT NOT NULL, created INTEGER NOT NULL)")
        listOf(
            Car(make = "Toyota", model = "Camry 50", year = 2014, price = 8500000, mileage = 160000, city = "Алматы", phone = "", description = "Үлгі хабарландыру. 2.5 л, автомат."),
            Car(make = "Hyundai", model = "Solaris", year = 2011, price = 4100000, mileage = 190000, city = "Алматы", phone = "", description = "Үлгі хабарландыру. 1.4 л, автомат."),
            Car(make = "Kia", model = "Sportage", year = 2018, price = 11200000, mileage = 98000, city = "Астана", phone = "", description = "Үлгі хабарландыру. Кроссовер.")
        ).forEach { db.insertOrThrow("cars", null, values(it)) }
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future versions must add explicit, non-destructive migrations.
        check(oldVersion == newVersion) { "Missing database migration" }
    }
    private fun values(c: Car) = ContentValues().apply {
        put("make", c.make); put("model", c.model); put("year", c.year); put("price", c.price)
        put("mileage", c.mileage); put("city", c.city); put("phone", c.phone); put("description", c.description)
        put("favorite", if (c.favorite) 1 else 0); put("sold", if (c.sold) 1 else 0)
    }
    fun save(c: Car) { if (c.id == 0L) writableDatabase.insertOrThrow("cars", null, values(c))
        else writableDatabase.update("cars", values(c), "id=?", arrayOf(c.id.toString())) }
    fun remove(id: Long) { writableDatabase.delete("cars", "id=?", arrayOf(id.toString())) }
    fun all(): List<Car> {
        val result = mutableListOf<Car>()
        readableDatabase.rawQuery("SELECT id,make,model,year,price,mileage,city,phone,description,favorite,sold FROM cars ORDER BY id DESC", null).use { c ->
            while (c.moveToNext()) result.add(Car(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3), c.getLong(4), c.getInt(5), c.getString(6), c.getString(7), c.getString(8), c.getInt(9) == 1, c.getInt(10) == 1))
        }
        return result
    }
    fun feedback(category: String, message: String) {
        writableDatabase.insertOrThrow("feedback", null, ContentValues().apply {
            put("category", category); put("message", message); put("created", System.currentTimeMillis())
        })
    }
    fun feedbackHistory(): String {
        val out = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT id,category,message FROM feedback ORDER BY id DESC", null).use { c ->
            while (c.moveToNext()) out.add("#${c.getLong(0)} · ${c.getString(1)}\n${c.getString(2)}")
        }
        return out.joinToString("\n\n").ifBlank { "Өтініштер жоқ" }
    }
}

class MainActivity : Activity() {
    private lateinit var db: MarketDb
    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var results: LinearLayout
    private var tab = 0
    private var query = ""
    private var priceSort = false
    private val navy = Color.rgb(16, 32, 56)
    private val blue = Color.rgb(18, 99, 235)
    private val muted = Color.rgb(80, 96, 117)
    private val bg = Color.rgb(241, 245, 249)
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private fun dp(n: Int) = (n * resources.displayMetrics.density + 0.5f).toInt()
    private fun shape(color: Int, radius: Int = 14) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun label(value: String, size: Int = 16, color: Int = navy, bold: Boolean = false) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
        setPadding(0, dp(4), 0, dp(4))
    }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun button(value: String, primary: Boolean = false, action: () -> Unit) = Button(this).apply {
        text = value; isAllCaps = false; setTextColor(if (primary) Color.WHITE else navy)
        background = shape(if (primary) blue else Color.WHITE, 12)
        minHeight = dp(48); minimumHeight = dp(48); setPadding(dp(10), dp(6), dp(10), dp(6))
        setOnClickListener { action() }
    }
    private fun LinearLayout.addButton(value: String, primary: Boolean = false, action: () -> Unit) {
        addView(button(value, primary, action), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun firebaseReady() = BuildConfig.FIREBASE_CONFIGURED && FirebaseApp.getApps(this).isNotEmpty()
    private fun event(name: String) {
        if (firebaseReady() && prefs.getBoolean("telemetry", false)) FirebaseAnalytics.getInstance(this).logEvent(name, null)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = MarketDb(this)
        if (firebaseReady()) {
            val enabled = prefs.getBoolean("telemetry", false)
            FirebaseAnalytics.getInstance(this).setAnalyticsCollectionEnabled(enabled)
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(enabled)
        }
        render()
    }
    override fun onDestroy() { db.close(); super.onDestroy() }
    private fun render() {
        root = column().apply { setBackgroundColor(bg) }
        root.setOnApplyWindowInsetsListener { v, insets ->
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            }
            insets
        }
        // Explicit edge-to-edge handling on API 23+.
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        setContentView(root)
        val head = column().apply { setBackgroundColor(navy); setPadding(dp(20), dp(16), dp(20), dp(12)) }
        head.addView(label("AutoMarket", 29, Color.WHITE, true))
        head.addView(label("Көлік сатып алу және сату", 14, Color.rgb(190, 210, 235)))
        root.addView(head)
        val nav = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(dp(8), dp(8), dp(8), dp(4)) }
        listOf("Каталог", "Таңдаулы", "Сату", "Қолдау").forEachIndexed { i, name ->
            nav.addView(button(name, tab == i) { if (i == 2) editor(null) else { tab = i; render() } }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(3) })
        }
        root.addView(nav)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        body = column().apply { setPadding(dp(16), dp(8), dp(16), dp(20)) }
        scroll.addView(body); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        if (tab == 3) support() else catalog()
        root.requestApplyInsets()
    }
    private fun catalog() {
        body.addView(label(if (tab == 1) "Таңдаулы көліктер" else "Көлік хабарландырулары", 21, navy, true))
        val search = EditText(this).apply {
            hint = "Марка, модель, қала"; setSingleLine(true); setText(query); setTextColor(navy)
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = shape(Color.WHITE)
        }
        body.addView(search)
        if (BuildConfig.PRICE_SORT) body.addButton(if (priceSort) "Сұрыптау: арзаннан қымбатқа" else "Сұрыптау: жаңадан ескіге") { priceSort = !priceSort; render() }
        results = column(); body.addView(results)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { query = s.toString(); refresh() }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        refresh()
    }
    private fun refresh() {
        results.removeAllViews()
        var cars = db.all().filter { (tab != 1 || it.favorite) && "${it.make} ${it.model} ${it.city} ${it.year}".contains(query.trim(), ignoreCase = true) }
        if (priceSort) cars = cars.sortedBy { it.price }
        results.addView(label("${cars.size} хабарландыру", 14, muted))
        if (cars.isEmpty()) results.addView(label("Көлік табылмады"))
        cars.forEach { c ->
            val card = column().apply { background = shape(Color.WHITE); setPadding(dp(14), dp(12), dp(14), dp(12)) }
            val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            val image = android.widget.ImageView(this).apply { setImageResource(R.drawable.ic_car); contentDescription = "Көлік белгішесі" }
            top.addView(image, LinearLayout.LayoutParams(dp(56), dp(56)))
            val info = column().apply { setPadding(dp(12), 0, 0, 0) }
            info.addView(label("${c.make} ${c.model}", 19, navy, true)); info.addView(label(CarRules.money(c.price), 18, blue, true))
            top.addView(info, LinearLayout.LayoutParams(0, -2, 1f)); card.addView(top)
            card.addView(label("${c.year} ж. · ${c.mileage} км · ${c.city}", 14, muted))
            card.addView(label(if (c.sold) "Сатылды" else "Сатылымда", 14, if (c.sold) muted else Color.rgb(8, 127, 91), true))
            card.addView(label(c.description.take(110), 14, muted))
            val actions = LinearLayout(this)
            actions.addView(button("Толығырақ", true) { details(c) }, LinearLayout.LayoutParams(0, -2, 1f))
            actions.addView(button(if (c.favorite) "★ Таңдаулы" else "☆ Сақтау") { db.save(c.copy(favorite = !c.favorite)); refresh(); event("favorite_changed") }, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(actions)
            results.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        }
    }
    private fun details(c: Car) {
        event("listing_view")
        val panel = column().apply { setPadding(dp(20), dp(4), dp(20), dp(16)) }
        panel.addView(label(CarRules.money(c.price), 24, blue, true))
        panel.addView(label("Жылы: ${c.year}\nЖүрісі: ${c.mileage} км\nҚала: ${c.city}\nТелефон: ${c.phone.ifBlank { "Көрсетілмеген" }}\n\n${c.description}"))
        val scroll = ScrollView(this).apply { addView(panel) }
        val dialog = AlertDialog.Builder(this).setTitle("${c.make} ${c.model}").setView(scroll).setNegativeButton("Жабу", null).create()
        if (c.phone.isNotBlank()) panel.addButton("Қоңырау шалу", true) {
            try { startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", c.phone, null))) } catch (_: Exception) { toast("Қоңырау қолданбасы табылмады") }
        }
        panel.addButton("Өңдеу") { dialog.dismiss(); editor(c) }
        panel.addButton(if (c.sold) "Қайта сатылымға шығару" else "Сатылды деп белгілеу") { db.save(c.copy(sold = !c.sold)); dialog.dismiss(); refresh() }
        panel.addButton("Жою") {
            AlertDialog.Builder(this).setMessage("Хабарландыруды жоясыз ба?").setNegativeButton("Жоқ", null).setPositiveButton("Иә") { _, _ -> db.remove(c.id); dialog.dismiss(); refresh(); event("listing_deleted") }.show()
        }
        dialog.show()
    }
    private fun editor(existing: Car?) {
        val form = column().apply { setPadding(dp(20), dp(6), dp(20), dp(16)) }
        fun field(name: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT, multi: Boolean = false): EditText {
            form.addView(label(name, 14, muted, true))
            return EditText(this).apply { hint = name; inputType = if (multi) type or InputType.TYPE_TEXT_FLAG_MULTI_LINE else type; setSingleLine(!multi); setText(value); form.addView(this) }
        }
        val make = field("Марка", existing?.make.orEmpty())
        val model = field("Модель", existing?.model.orEmpty())
        val year = field("Шыққан жылы", existing?.year?.toString().orEmpty(), InputType.TYPE_CLASS_NUMBER)
        val price = field("Бағасы, ₸", existing?.price?.toString().orEmpty(), InputType.TYPE_CLASS_NUMBER)
        val mileage = field("Жүрісі, км", existing?.mileage?.toString().orEmpty(), InputType.TYPE_CLASS_NUMBER)
        val city = field("Қала", existing?.city.orEmpty())
        val phone = field("Телефон (міндетті емес)", existing?.phone.orEmpty(), InputType.TYPE_CLASS_PHONE)
        val desc = field("Сипаттама", existing?.description.orEmpty(), multi = true)
        val scroll = ScrollView(this).apply { addView(form) }
        val dialog = AlertDialog.Builder(this).setTitle(if (existing == null) "Көлік сату" else "Хабарландыруды өңдеу").setView(scroll).setNegativeButton("Бас тарту", null).setPositiveButton("Сақтау", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                fun value(e: EditText) = e.text.toString().trim()
                val y = value(year).toIntOrNull(); val p = value(price).toLongOrNull(); val m = value(mileage).toIntOrNull()
                if (!CarRules.valid(value(make), value(model), y, p, m, value(city))) { toast("Марка, модель, жыл, оң баға, жүріс және қаланы дұрыс енгізіңіз"); return@setOnClickListener }
                val tel = value(phone)
                if (tel.isNotEmpty() && !tel.matches(Regex("[+0-9 ()-]{5,24}"))) { phone.error = "Телефон пішімі қате"; return@setOnClickListener }
                db.save(Car(existing?.id ?: 0, value(make), value(model), y!!, p!!, m!!, value(city), tel, value(desc), existing?.favorite ?: false, existing?.sold ?: false))
                event(if (existing == null) "listing_created" else "listing_edited")
                dialog.dismiss(); tab = 0; query = ""; render(); toast("Сақталды")
            }
        }
        dialog.show()
    }
    private fun support() {
        body.addView(label("Қолдау және ақпарат", 22, navy, true))
        body.addView(label("Нұсқа: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nОрта: ${BuildConfig.BUILD_TYPE}\nSQLite · Android 6.0+", 15, muted))
        body.addView(label("Деректер тек осы телефонда сақталады. Нақты онлайн сауда немесе төлем қарастырылмаған.", 15))
        body.addButton("Өтініш қалдыру", true) { feedback() }
        body.addButton("Өтініштер тарихы") { AlertDialog.Builder(this).setTitle("Өтініштер").setMessage(db.feedbackHistory()).setPositiveButton("Жабу", null).show() }
        if (BuildConfig.EXPORT_ENABLED) body.addButton("Каталогты мәтін ретінде бөлісу") {
            val text = db.all().joinToString("\n") { "${it.make} ${it.model} · ${CarRules.money(it.price)}" }
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, "Каталог"))
        }
        body.addButton("Құпиялық саясаты") { AlertDialog.Builder(this).setTitle("Құпиялық").setMessage("Хабарландырулар мен өтініштер SQLite ішінде сақталады. Аналитика мен ақау деректері Firebase қосылған және рұқсат берілген жағдайда ғана жіберіледі. Деректерді Android баптауларынан тазалауға болады.").setPositiveButton("Жабу", null).show() }
        if (firebaseReady()) {
            val active = prefs.getBoolean("telemetry", false)
            body.addButton(if (active) "Аналитика: қосулы" else "Аналитика: өшірулі") {
                prefs.edit().putBoolean("telemetry", !active).apply()
                FirebaseAnalytics.getInstance(this).setAnalyticsCollectionEnabled(!active)
                val crashlytics = FirebaseCrashlytics.getInstance()
                crashlytics.setCrashlyticsCollectionEnabled(!active)
                if (active) crashlytics.deleteUnsentReports()
                render()
            }
            if (BuildConfig.DEBUG && active) body.addButton("Crashlytics тесті (тест ортасы)") {
                AlertDialog.Builder(this).setMessage("Қосымша әдейі жабылады. Жалғастыру?").setNegativeButton("Жоқ", null).setPositiveButton("Иә") { _, _ -> throw IllegalStateException("AutoMarket test crash") }.show()
            }
        } else body.addView(label("Firebase қосылмаған. Жергілікті режим жұмыс істейді.", 14, muted))
        if (BuildConfig.SIMULATED_BUG && BuildConfig.BUILD_TYPE != "release") body.addButton("1.2.0 ақауын модельдеу") { throw IllegalStateException("Simulated 1.2.0 failure") }
    }
    private fun feedback() {
        val categories = arrayOf("Қате", "Ұсыныс", "Сұрақ")
        AlertDialog.Builder(this).setTitle("Өтініш түрі").setItems(categories) { _, i ->
            val input = EditText(this).apply { hint = "Өтініш мәтіні"; minLines = 3 }
            val dlg = AlertDialog.Builder(this).setTitle(categories[i]).setView(input).setNegativeButton("Бас тарту", null).setPositiveButton("Сақтау", null).create()
            dlg.setOnShowListener { dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val message = input.text.toString().trim()
                if (message.isBlank()) input.error = "Мәтін енгізіңіз" else { db.feedback(categories[i], message); toast("Өтініш жергілікті сақталды"); dlg.dismiss() }
            } }
            dlg.show()
        }.show()
    }
}
