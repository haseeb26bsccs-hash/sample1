package com.sportscoach.board.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import androidx.core.content.FileProvider
import com.sportscoach.board.model.DrawingToolType
import com.sportscoach.board.model.SportType
import com.sportscoach.board.model.TacticalPlay
import com.sportscoach.board.model.TokenType
import java.io.File
import java.io.FileOutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object BoardImageExporter {

    fun shareText(context: Context, subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share with Players"))
    }

    fun exportAndSharePlay(context: Context, play: TacticalPlay) {
        val uri = renderPlayToCacheUri(context, play)
        val summary = buildString {
            appendLine("TACTICAL PLAY: ${play.name} (${play.sport.label})")
            if (play.notes.isNotBlank()) {
                appendLine(play.notes)
            }
            append("Shared via SportsCoach Board")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, play.name)
            putExtra(Intent.EXTRA_TEXT, summary)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Tactical Play"))
    }

    private fun renderPlayToCacheUri(context: Context, play: TacticalPlay): Uri {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawFieldBackground(canvas, width.toFloat(), height.toFloat(), play.sport)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (stroke in play.strokes) {
            if (stroke.points.size < 2) continue
            strokePaint.color = stroke.colorHex.toInt()
            strokePaint.strokeWidth = stroke.strokeWidth * 1.4f
            strokePaint.pathEffect = if (stroke.tool == DrawingToolType.DASHED) {
                DashPathEffect(floatArrayOf(24f, 16f), 0f)
            } else {
                null
            }

            val path = Path()
            val first = stroke.points.first()
            path.moveTo(first.x * width, first.y * height)
            for (i in 1 until stroke.points.size) {
                val pt = stroke.points[i]
                path.lineTo(pt.x * width, pt.y * height)
            }
            canvas.drawPath(path, strokePaint)

            if (stroke.tool == DrawingToolType.ARROW) {
                val start = stroke.points[stroke.points.size - 2]
                val end = stroke.points.last()
                val sx = start.x * width
                val sy = start.y * height
                val ex = end.x * width
                val ey = end.y * height
                val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                val headLen = 28.0
                val spread = Math.toRadians(28.0)

                val x1 = (ex - headLen * cos(angle - spread)).toFloat()
                val y1 = (ey - headLen * sin(angle - spread)).toFloat()
                val x2 = (ex - headLen * cos(angle + spread)).toFloat()
                val y2 = (ey - headLen * sin(angle + spread)).toFloat()

                strokePaint.pathEffect = null
                canvas.drawLine(ex, ey, x1, y1, strokePaint)
                canvas.drawLine(ex, ey, x2, y2, strokePaint)
            }
        }

        val tokenFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val tokenBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.WHITE
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        for (token in play.tokens) {
            val cx = token.x * width
            val cy = token.y * height
            when (token.type) {
                TokenType.HOME_PLAYER -> {
                    tokenFill.color = Color.parseColor("#0284C7")
                    canvas.drawCircle(cx, cy, 30f, tokenFill)
                    canvas.drawCircle(cx, cy, 30f, tokenBorder)
                    canvas.drawText(token.label, cx, cy + 9f, textPaint)
                }
                TokenType.AWAY_PLAYER -> {
                    tokenFill.color = Color.parseColor("#DC2626")
                    canvas.drawCircle(cx, cy, 30f, tokenFill)
                    canvas.drawCircle(cx, cy, 30f, tokenBorder)
                    canvas.drawText(token.label, cx, cy + 9f, textPaint)
                }
                TokenType.BALL -> {
                    tokenFill.color = Color.WHITE
                    canvas.drawCircle(cx, cy, 20f, tokenFill)
                    tokenBorder.color = Color.BLACK
                    canvas.drawCircle(cx, cy, 20f, tokenBorder)
                    tokenBorder.color = Color.WHITE
                }
                TokenType.CONE -> {
                    tokenFill.color = Color.parseColor("#F97316")
                    val path = Path().apply {
                        moveTo(cx, cy - 22f)
                        lineTo(cx - 20f, cy + 18f)
                        lineTo(cx + 20f, cy + 18f)
                        close()
                    }
                    canvas.drawPath(path, tokenFill)
                    canvas.drawPath(path, tokenBorder)
                }
            }
        }

        val dir = File(context.cacheDir, "shared_plays").apply { mkdirs() }
        val outFile = File(dir, "tactical_play_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    private fun drawFieldBackground(canvas: Canvas, w: Float, h: Float, sport: SportType) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val pad = 40f

        when (sport) {
            SportType.SOCCER -> {
                canvas.drawColor(Color.parseColor("#196F3D"))
                val stripePaint = Paint().apply { color = Color.parseColor("#1E8449") }
                val stripeHeight = (h - pad * 2) / 8f
                for (i in 0 until 8 step 2) {
                    canvas.drawRect(
                        pad,
                        pad + i * stripeHeight,
                        w - pad,
                        pad + (i + 1) * stripeHeight,
                        stripePaint
                    )
                }
                canvas.drawRect(pad, pad, w - pad, h - pad, linePaint)
                canvas.drawLine(pad, h / 2f, w - pad, h / 2f, linePaint)
                canvas.drawCircle(w / 2f, h / 2f, w * 0.14f, linePaint)
                val boxW = w * 0.46f
                val boxH = h * 0.14f
                canvas.drawRect((w - boxW) / 2f, pad, (w + boxW) / 2f, pad + boxH, linePaint)
                canvas.drawRect((w - boxW) / 2f, h - pad - boxH, (w + boxW) / 2f, h - pad, linePaint)
            }
            SportType.BASKETBALL -> {
                canvas.drawColor(Color.parseColor("#C88A4B"))
                canvas.drawRect(pad, pad, w - pad, h - pad, linePaint)
                canvas.drawLine(pad, h / 2f, w - pad, h / 2f, linePaint)
                canvas.drawCircle(w / 2f, h / 2f, w * 0.14f, linePaint)
                val keyW = w * 0.28f
                val keyH = h * 0.18f
                canvas.drawRect((w - keyW) / 2f, pad, (w + keyW) / 2f, pad + keyH, linePaint)
                canvas.drawRect((w - keyW) / 2f, h - pad - keyH, (w + keyW) / 2f, h - pad, linePaint)
                val arcRectTop = RectF(w * 0.14f, pad - h * 0.12f, w * 0.86f, pad + h * 0.24f)
                canvas.drawArc(arcRectTop, 0f, 180f, false, linePaint)
                val arcRectBottom = RectF(w * 0.14f, h - pad - h * 0.24f, w * 0.86f, h - pad + h * 0.12f)
                canvas.drawArc(arcRectBottom, 180f, 180f, false, linePaint)
            }
            SportType.CONDITIONING -> {
                canvas.drawColor(Color.parseColor("#1E293B"))
                val gridPaint = Paint().apply {
                    color = Color.argb(55, 255, 255, 255)
                    strokeWidth = 2f
                }
                val cols = 6
                val rows = 8
                for (i in 0..cols) {
                    val x = pad + i * (w - 2 * pad) / cols
                    canvas.drawLine(x, pad, x, h - pad, gridPaint)
                }
                for (j in 0..rows) {
                    val y = pad + j * (h - 2 * pad) / rows
                    canvas.drawLine(pad, y, w - pad, y, gridPaint)
                }
                canvas.drawRect(pad, pad, w - pad, h - pad, linePaint)
            }
        }
    }
}
