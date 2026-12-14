package com.rezk.app

import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.documentfile.provider.DocumentFile
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min

class MainActivity : Activity() {
    private val teal = Color.rgb(37, 201, 199)
    private val accentRed = Color.rgb(220, 38, 38)
    private val targetGreen = Color.rgb(0, 253, 0)
    private val bg = Color.rgb(32, 42, 55)
    private val card = Color.rgb(24, 33, 45)
    private val worker = Executors.newSingleThreadExecutor()
    private var templateUri: Uri? = null
    private var postersUri: Uri? = null
    private var outputUri: Uri? = null
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var start: Button

    companion object {
        private const val PICK_TEMPLATE = 1
        private const val PICK_POSTERS = 2
        private const val PICK_OUTPUT = 3
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 25, 35)
        window.navigationBarColor = Color.rgb(16, 25, 35)
        buildUi()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(12))
        }
        scroll.addView(page)
        val header = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(120))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(20, 31, 47), Color.rgb(35, 52, 66))
            ).apply { cornerRadius = dp(22).toFloat() }
            clipToOutline = true
        }
        val portrait = ImageView(this).apply {
            setImageBitmap(assets.open("rezk_background.webp").use { BitmapFactory.decodeStream(it) })
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.88f
        }
        header.addView(portrait, FrameLayout.LayoutParams(-1, -1))
        val shade = View(this).apply { setBackgroundColor(0x220D1724) }
        header.addView(shade, FrameLayout.LayoutParams(-1, -1))
        val brand = TextView(this).apply {
            text = "REZK\nأداة إعادة نشر ذكية"
            setTextColor(Color.WHITE); textSize = 27f; gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        header.addView(brand, FrameLayout.LayoutParams(-1, -1))
        page.addView(header)
        page.addView(label("REZK", 28f, teal, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(2))
        })
        page.addView(label("الإصدار ${BuildConfig.VERSION_NAME}", 14f, Color.WHITE).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) })

        page.addView(selector("اختيار التصميم", "اختر قالب التصميم الأساسي") { pickFile(PICK_TEMPLATE) })
        page.addView(selector("اختيار مجلد الصور", "مجلد الصور أو الملصقات") { pickTree(PICK_POSTERS) })
        page.addView(selector("اختيار مجلد النتائج", "مكان حفظ الصور الناتجة") { pickTree(PICK_OUTPUT) })

        val settings = panel()
        settings.addView(label("اللون المستهدف (ثابت)", 16f, teal, true))
        val targetColorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(4))
        }
        val colorSwatch = View(this).apply { background = rounded(targetGreen, 8) }
        targetColorRow.addView(colorSwatch, LinearLayout.LayoutParams(dp(40), dp(40)))
        val colorValues = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        colorValues.addView(label("RGB (0, 253, 0)", 14f, Color.WHITE, true))
        colorValues.addView(label("HEX #00FD00", 13f, 0xFFB9C2CC.toInt()))
        targetColorRow.addView(colorValues)
        settings.addView(targetColorRow)
        settings.addView(label("تتم مطابقة اللون الدقيق فقط، دون درجات الظل أو الانعكاس", 12f, 0xFFB9C2CC.toInt()))
        page.addView(settings)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(6)) }
        start = Button(this).apply {
            text = "▶  ابدأ المعالجة"; setTextColor(Color.WHITE); textSize = 16f
            background = rounded(accentRed, 28)
            setOnClickListener { beginProcessing() }
        }
        actions.addView(start, LinearLayout.LayoutParams(0, dp(48), 1f))
        page.addView(actions)

        val statusPanel = panel()
        statusPanel.addView(label("حالة المعالجة", 16f, teal, true))
        status = label("جاهز للبدء", 14f, Color.WHITE)
        statusPanel.addView(status)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0
        }
        statusPanel.addView(progress, LinearLayout.LayoutParams(-1, dp(8)))
        page.addView(statusPanel)
        page.addView(label("Rezk  •  معالجة الصور محلياً على جهازك", 12f, 0xFFB9C2CC.toInt()).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0)
        })
        setContentView(scroll)
    }

    private fun selector(title: String, subtitle: String, action: () -> Unit): View {
        val box = panel()
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        texts.addView(label(title, 16f, Color.WHITE, true))
        texts.addView(label(subtitle, 12f, 0xFFB9C2CC.toInt()))
        row.addView(texts)
        val button = Button(this).apply {
            text = "اختر"; setTextColor(Color.WHITE); textSize = 14f; background = rounded(accentRed, 24)
            setOnClickListener { action() }
        }
        row.addView(button, LinearLayout.LayoutParams(dp(84), dp(40)))
        box.addView(row)
        return box
    }

    private fun panel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(10), dp(8), dp(10), dp(8))
        background = rounded(card, 18)
        val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(6); layoutParams = lp
    }

    private fun pickFile(code: Int) {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(i, code)
    }

    private fun pickTree(code: Int) {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(i, code)
    }

    @Deprecated("Legacy activity result API retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try { contentResolver.takePersistableUriPermission(uri, data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)) } catch (_: Exception) {}
        when (requestCode) {
            PICK_TEMPLATE -> { templateUri = uri; status.text = "تم اختيار قالب التصميم" }
            PICK_POSTERS -> { postersUri = uri; status.text = "تم اختيار مجلد الصور" }
            PICK_OUTPUT -> { outputUri = uri; status.text = "تم اختيار مجلد النتائج" }
        }
    }

    private fun beginProcessing() {
        val t = templateUri; val p = postersUri; val o = outputUri
        if (t == null || p == null || o == null) {
            status.text = "اختر التصميم ومجلد الصور ومجلد النتائج أولاً"
            return
        }
        start.isEnabled = false
        status.text = "جاري تجهيز الصور..."
        progress.progress = 0
        worker.execute {
            try {
                val template = contentResolver.openInputStream(t)?.use { BitmapFactory.decodeStream(it) }
                    ?: throw Exception("تعذر قراءة القالب")
                val greenBounds = findTargetBounds(template)
                    ?: throw Exception("لم يتم العثور على اللون المستهدف في القالب")
                val inputDir = DocumentFile.fromTreeUri(this, p) ?: throw Exception("مجلد الصور غير صالح")
                val outputDir = DocumentFile.fromTreeUri(this, o) ?: throw Exception("مجلد النتائج غير صالح")
                val images = inputDir.listFiles().filter { it.isFile && (it.type?.startsWith("image/") == true) }
                if (images.isEmpty()) throw Exception("مجلد الصور لا يحتوي على صور مدعومة")
                var done = 0
                images.forEach { file ->
                    val poster = contentResolver.openInputStream(file.uri)?.use { BitmapFactory.decodeStream(it) }
                    if (poster != null) {
                        val crop = centerCrop(poster, greenBounds.width(), greenBounds.height())
                        val result = replaceTargetColor(template, crop, greenBounds)
                        val safeName = (file.name ?: "image_$done").substringBeforeLast(".")
                            .replace(Regex("[^A-Za-z0-9_-]"), "_")
                        val out = outputDir.createFile("image/jpeg", "${safeName}_rezk.jpg")
                            ?: throw Exception("تعذر إنشاء ملف النتيجة")
                        contentResolver.openOutputStream(out.uri)?.use { result.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                        result.recycle(); crop.recycle(); poster.recycle()
                    }
                    done++
                    val pct = (done * 100 / images.size)
                    runOnUiThread { progress.progress = pct; status.text = "تمت معالجة $done من ${images.size} صورة" }
                }
                runOnUiThread { status.text = "اكتملت المعالجة: $done صورة"; start.isEnabled = true }
            } catch (e: Exception) {
                runOnUiThread { status.text = "تعذر إكمال المعالجة: ${e.message}"; start.isEnabled = true }
            }
        }
    }

    private fun findTargetBounds(bitmap: Bitmap): Rect? {
        var left = bitmap.width; var top = bitmap.height; var right = -1; var bottom = -1
        for (y in 0 until bitmap.height) for (x in 0 until bitmap.width) {
            val c = bitmap.getPixel(x, y)
            val match = isTargetColor(c)
            if (match) { left=min(left,x); top=min(top,y); right=max(right,x); bottom=max(bottom,y) }
        }
        return if (right >= left && bottom >= top) Rect(left, top, min(bitmap.width,right+1), min(bitmap.height,bottom+1)) else null
    }

    private fun replaceTargetColor(template: Bitmap, poster: Bitmap, bounds: Rect): Bitmap {
        val pixels = IntArray(template.width * template.height)
        val posterPixels = IntArray(poster.width * poster.height)
        template.getPixels(pixels, 0, template.width, 0, 0, template.width, template.height)
        poster.getPixels(posterPixels, 0, poster.width, 0, 0, poster.width, poster.height)

        for (y in bounds.top until bounds.bottom) {
            for (x in bounds.left until bounds.right) {
                val index = y * template.width + x
                if (isTargetColor(pixels[index])) {
                    pixels[index] = posterPixels[(y - bounds.top) * poster.width + (x - bounds.left)]
                }
            }
        }

        return Bitmap.createBitmap(template.width, template.height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, template.width, 0, 0, template.width, template.height)
        }
    }

    private fun isTargetColor(color: Int): Boolean =
        Color.red(color) == 0 && Color.green(color) == 253 && Color.blue(color) == 0

    private fun centerCrop(src: Bitmap, width: Int, height: Int): Bitmap {
        val scale = max(width.toFloat()/src.width, height.toFloat()/src.height)
        val sw = (width/scale).toInt().coerceAtLeast(1)
        val sh = (height/scale).toInt().coerceAtLeast(1)
        val x = (src.width-sw)/2; val y=(src.height-sh)/2
        return Bitmap.createBitmap(src, x, y, sw, sh).let { Bitmap.createScaledBitmap(it,width,height,true) }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply { this.text=text; textSize=size; setTextColor(color); if (bold) setTypeface(null, android.graphics.Typeface.BOLD) }

    private fun rounded(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    override fun onDestroy() { worker.shutdownNow(); super.onDestroy() }
}
