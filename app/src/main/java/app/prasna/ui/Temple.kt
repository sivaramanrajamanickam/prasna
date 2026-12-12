package app.prasna.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Optional "Temple mode" backdrop: an original drawing of a gopuram with a flickering deepam
 * and slowly turning rings, or the user's own picture. Sits behind the app at low opacity.
 */
@Composable
fun TempleBackground(imageUri: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bmp by remember(imageUri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(imageUri) {
        bmp = imageUri?.let { withContext(Dispatchers.IO) { loadScaled(context, Uri.parse(it), 1080) } }
    }
    val inf = rememberInfiniteTransition(label = "temple")
    val flicker by inf.animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "flicker")
    val turn by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "turn")
    val glow by inf.animateFloat(0.25f, 0.55f, infiniteRepeatable(tween(3000), RepeatMode.Reverse), label = "glow")
    val dark = MaterialTheme.colorScheme.background.red < 0.3f
    val gold = Color(0xFFFFB300)
    val stone = if (dark) Color(0xFFE0C9A6) else Color(0xFF8E2450)

    Box(modifier.fillMaxSize()) {
        bmp?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().alpha(if (dark) 0.22f else 0.16f))
        }
        Canvas(Modifier.fillMaxSize().alpha(if (bmp != null) 0.5f else 1f)) {
            val w = size.width
            val h = size.height
            val cx = w / 2
            val base = h * 0.92f
            // Soft halo.
            drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = glow * 0.35f), Color.Transparent), Offset(cx, base - h * 0.32f), w * 0.7f), w * 0.7f, Offset(cx, base - h * 0.32f))
            // Turning rings of 27 nakshatra dots and 12 rasi ticks.
            val rc = Offset(cx, h * 0.38f)
            val r1 = w * 0.42f
            for (i in 0 until 27) {
                val a = (turn + i * 360f / 27f) * PI.toFloat() / 180f
                drawCircle(gold.copy(alpha = 0.18f), 2.2f * density, rc + Offset(r1 * cos(a), r1 * sin(a)))
            }
            val r2 = w * 0.34f
            drawCircle(stone.copy(alpha = 0.08f), r2, rc, style = Stroke(1.2f * density))
            for (i in 0 until 12) {
                val a = (-turn * 0.5f + i * 30f) * PI.toFloat() / 180f
                drawLine(stone.copy(alpha = 0.10f), rc + Offset(r2 * 0.92f * cos(a), r2 * 0.92f * sin(a)), rc + Offset(r2 * 1.08f * cos(a), r2 * 1.08f * sin(a)), 1.4f * density)
            }
            // Gopuram: stacked, narrowing tiers.
            val tiers = 7
            var y = base
            var half = w * 0.33f
            val tierH = h * 0.045f
            val tower = Path()
            for (t in 0 until tiers) {
                val nextHalf = half * 0.86f
                tower.moveTo(cx - half, y)
                tower.lineTo(cx + half, y)
                tower.lineTo(cx + nextHalf, y - tierH)
                tower.lineTo(cx - nextHalf, y - tierH)
                tower.close()
                y -= tierH
                half = nextHalf
            }
            // Barrel-vault crown and kalasams.
            tower.moveTo(cx - half, y)
            tower.quadraticTo(cx, y - tierH * 2.2f, cx + half, y)
            tower.close()
            drawPath(tower, stone.copy(alpha = 0.09f))
            drawPath(tower, stone.copy(alpha = 0.16f), style = Stroke(1.1f * density))
            for (k in -2..2) drawCircle(gold.copy(alpha = 0.35f), 2.6f * density, Offset(cx + k * half * 0.35f, y - tierH * (1.25f - 0.15f * kotlin.math.abs(k))))
            // Entrance and deepam.
            val doorW = w * 0.12f
            drawRect(stone.copy(alpha = 0.12f), Offset(cx - doorW / 2, base - tierH * 1.6f), androidx.compose.ui.geometry.Size(doorW, tierH * 1.6f))
            val flameBase = Offset(cx, base - tierH * 0.35f)
            drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.55f * flicker), Color.Transparent), flameBase - Offset(0f, 10f * density), 40f * density * flicker), 40f * density * flicker, flameBase - Offset(0f, 10f * density))
            val flame = Path().apply {
                moveTo(flameBase.x, flameBase.y - 22f * density * flicker)
                quadraticTo(flameBase.x + 8f * density, flameBase.y - 6f * density, flameBase.x, flameBase.y)
                quadraticTo(flameBase.x - 8f * density, flameBase.y - 6f * density, flameBase.x, flameBase.y - 22f * density * flicker)
            }
            drawPath(flame, Color(0xFFFF8F00).copy(alpha = 0.75f))
        }
    }
}

private fun loadScaled(context: Context, uri: Uri, maxSide: Int): ImageBitmap? = runCatching {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    var sample = 1
    while (maxOf(opts.outWidth, opts.outHeight) / sample > maxSide) sample *= 2
    val real = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, real) }?.asImageBitmap()
}.getOrNull()

/** Loops the user's chant file softly while the app is on screen. */
@Composable
fun ChantPlayer(uri: String?, enabled: Boolean, volume: Float) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val player = remember(uri, enabled) {
        if (!enabled || uri == null) null else runCatching {
            MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setDataSource(context, Uri.parse(uri))
                isLooping = true
                prepare()
            }
        }.getOrNull()
    }
    LaunchedEffect(player, volume) { player?.setVolume(volume, volume) }
    DisposableEffect(player, lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> runCatching { player?.start() }
                Lifecycle.Event.ON_PAUSE -> runCatching { player?.pause() }
                else -> Unit
            }
        }
        lifecycle.addObserver(obs)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) runCatching { player?.start() }
        onDispose {
            lifecycle.removeObserver(obs)
            runCatching { player?.stop() }
            player?.release()
        }
    }
}
