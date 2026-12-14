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
    private val teal = Color.rgb(35, 194, 195)
    private val accentRed = Color.rgb(214, 45, 55)
    private val targetGreen = Color.rgb(0, 253, 0)
    private val bg = Color.rgb(16, 29, 48)
    private val card = Color.rgb(27, 42, 65)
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
            setPadding(dp(14), dp(12), dp(14), dp(18))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(page)
        val header = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(178))
            background = rounded(card, 24)
            clipToOutline = true
        }
        val portrait = ImageView(this).apply {
            setImageBitmap(assets.open("rezk_background.webp").use { BitmapFactory.decodeStream(it) })
            scaleType = ImageView.ScaleType.MATRIX
            post {
                val image = drawable ?: return@post
                val scale = max(
                    width.toFloat() / image.intrinsicWidth,
                    height.toFloat() / image.intrinsicHeight
                )
                imageMatrix = Matrix().apply {
                    setScale(scale, scale)
                    postTranslate((width - image.intrinsicWidth * scale) / 2f, 0f)
                }
            }
        }
        header.addView(portrait, FrameLayout.LayoutParams(-1, -1))
        page.addView(header)

        page.addView(label("REZK", 43f, teal, true).apply {
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(10), 0, dp(2))
        })
        page.addView(label("أداة إعادة نشر ذكية", 20f, Color.WHITE).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(2))
        })
        page.addView(label("الإصدار ${BuildConfig.VERSION_NAME}", 20f, Color.WHITE).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(10))
        })

        page.addView(selector("اختيار التصميم", "اختر قالب التصميم الأساسي") { pickFile(PICK_TEMPLATE) })
        page.addView(selector("اختيار مجلد الصور", "مجلد الصور أو الملصقات") { pickTree(PICK_POSTERS) })
        page.addView(selector("اختيار مجلد النتائج", "مكان حفظ الصور الناتجة") { pickTree(PICK_OUTPUT) })

        val settings = panel()
        settings.setPadding(dp(12), dp(10), dp(12), dp(10))
        settings.addView(label("إعدادات اللون المستهدف", 21f, teal, true))
        val targetColorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(0, dp(10), 0, dp(8))
        }
        val rgbValues = intArrayOf(0, 253, 0)
        val rgbNames = arrayOf("BLUE", "GREEN", "RED")
        for (i in 0 until 3) {
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                    marginStart = if (i == 0) 0 else dp(5)
                    marginEnd = if (i == 2) 0 else dp(5)
                }
            }
            val value = TextView(this).apply {
                text = rgbValues[i].toString()
                textSize = 27f
                setTextColor(Color.WHITE)
                setTypeface(null, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
                background = rounded(accentRed, 7)
                setPadding(0, dp(7), 0, dp(7))
            }
            column.addView(value, LinearLayout.LayoutParams(-1, dp(58)))
            column.addView(label(rgbNames[i], 16f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            })
            targetColorRow.addView(column)
        }
        settings.addView(targetColorRow)

        val toleranceTitle = TextView(this).apply {
            text = "درجة التسامح"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            setPadding(0, dp(4), 0, dp(2))
        }
        settings.addView(toleranceTitle)
        val toleranceRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val toleranceValue = TextView(this).apply {
            text = "30"
            textSize = 22f
            setTextColor(teal)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(8), 0, dp(8), 0)
        }
        val seek = SeekBar(this).apply {
            max = 100
            progress = 30
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, value: Int, fromUser: Boolean) {
                    toleranceValue.text = value.toString()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        toleranceRow.addView(seek, LinearLayout.LayoutParams(0, dp(42), 1f))
        toleranceRow.addView(toleranceValue, LinearLayout.LayoutParams(-2, -2))
        settings.addView(toleranceRow)
        page.addView(settings)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(6)) }
        start = Button(this).apply {
            text = "▶  ابدأ المعالجة"; setTextColor(Color.WHITE); textSize = 16f
            background = rounded(accentRed, 32)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setOnClickListener { beginProcessing() }
        }
        actions.addView(start, LinearLayout.LayoutParams(-1, dp(58)))
        page.addView(actions)

        val statusPanel = panel()
        statusPanel.addView(label("حالة المعالجة", 16f, teal, true))
        status = label("مرحباً! اختر الملفات للبدء", 14f, Color.WHITE)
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
        val box = panel().apply {
            setPadding(dp(14), dp(10), dp(14), dp(10))
            val lp = LinearLayout.LayoutParams(-1, dp(96))
            lp.bottomMargin = dp(8)
            layoutParams = lp
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        texts.addView(label(title, 17f, Color.WHITE, true))
        texts.addView(label(subtitle, 14f, 0xFFB9C2CC.toInt()))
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
