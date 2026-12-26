package com.mediseen.app.ui

import android.net.Uri
import android.widget.ImageView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.load
import com.mediseen.app.R

internal val ScanInk = Color(0xFF201635)
internal val ScanInkRaised = Color(0xFF39265A)
internal val ScanOnInk = Color(0xFFE7DAFB)

@Composable
internal fun ScanCapturePane(photo: Uri?, onPreview: (() -> Unit)?, compact: Boolean = false) {
    val shape = RoundedCornerShape(if (compact) 15.dp else 22.dp)
    val height = if (compact) 158.dp else 218.dp
    val pane = Modifier.fillMaxWidth().height(height)
    if (photo != null && onPreview != null) {
        Surface(onClick = onPreview, modifier = pane, shape = shape,
            color = if (compact) Color.White.copy(alpha = .08f) else ScanInk,
        ) {
            Box {
                ScanPhoto(photo, Modifier.fillMaxSize().padding(12.dp), description = if (compact) null else "Preview report photo")
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(9.dp).clip(RoundedCornerShape(12.dp))
                        .background(ScanInk.copy(alpha = .94f)).padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_scan), null, tint = ScanOnInk, modifier = Modifier.size(13.dp))
                    Text("Preview", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    } else {
        Column(
            pane.clip(shape).background(Brush.linearGradient(listOf(ScanInk, ScanInkRaised)))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            ReportCaptureArtwork(Modifier.weight(1f).fillMaxWidth())
            Text("Fit the whole report in the frame", color = ScanOnInk, fontSize = 13.sp, lineHeight = 18.sp,
                fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
internal fun ReportCaptureArtwork(modifier: Modifier) {
    Canvas(modifier) {
        val middle = center
        val unit = minOf(size.width / 260f, size.height / 158f)
        val white = Color(0xFFF7F2FF)
        val lavender = Color(0xFFBC9AF3)
        val faint = lavender.copy(alpha = .17f)

        // The dots, document and focus corners communicate how to frame a full page.
        for (column in -7..7) {
            for (row in -4..4) {
                drawCircle(faint, radius = 1.25f * unit, center = middle + Offset(column * 18f * unit, row * 18f * unit))
            }
        }
        val pageSize = Size(87f * unit, 114f * unit)
        val page = middle - Offset(pageSize.width / 2, pageSize.height / 2)
        rotate(11f, middle) {
            drawRoundRect(lavender.copy(alpha = .32f), page + Offset(11f * unit, -3f * unit), pageSize, CornerRadius(8f * unit))
        }
        rotate(-7f, middle) {
            drawRoundRect(white, page, pageSize, CornerRadius(8f * unit))
            drawRoundRect(Color(0xFFE9D9FC), page + Offset(12f * unit, 13f * unit), Size(15f * unit, 15f * unit), CornerRadius(4f * unit))
            drawRoundRect(Color(0xFF56378D), page + Offset(33f * unit, 17f * unit), Size(40f * unit, 5f * unit), CornerRadius(2f * unit))
            val strokes = listOf(60f, 46f, 57f)
            strokes.forEachIndexed { index, length ->
                drawRoundRect(Color(0xFFD2C1EA), page + Offset(13f * unit, (39f + index * 10f) * unit),
                    Size(length * unit, 3f * unit), CornerRadius(1.5f * unit))
            }
            drawRoundRect(Color(0xFFEDE4F8), page + Offset(12f * unit, 74f * unit), Size(63f * unit, 27f * unit), CornerRadius(4f * unit))
            listOf(8f, 13f, 10f, 17f).forEachIndexed { index, bar ->
                drawRoundRect(Color(0xFF9274C3), page + Offset((20f + 13f * index) * unit, (95f - bar) * unit),
                    Size(7f * unit, bar * unit), CornerRadius(2f * unit))
            }
        }
        for (horizontal in listOf(-1, 1)) {
            for (vertical in listOf(-1, 1)) {
                val corner = middle + Offset(horizontal * 68f * unit, vertical * 68f * unit)
                drawLine(lavender, corner, corner - Offset(horizontal * 15f * unit, 0f), strokeWidth = 2.6f * unit, cap = StrokeCap.Round)
                drawLine(lavender, corner, corner - Offset(0f, vertical * 15f * unit), strokeWidth = 2.6f * unit, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
internal fun ScanPhoto(uri: Uri, modifier: Modifier, description: String? = "Selected report photo") {
    key(uri) {
        AndroidView(
            factory = { context ->
                ImageView(context).apply {
                    contentDescription = description
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    load(uri)
                }
            }, modifier = modifier,
        )
    }
}

@Composable
internal fun ScanPhotoPreview(uri: Uri, filename: String, onClose: () -> Unit) {
    var zoom by remember(uri) { mutableFloatStateOf(1f) }
    var pan by remember(uri) { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val transform = rememberTransformableState { zoomChange, panChange, _ ->
        zoom = (zoom * zoomChange).coerceIn(1f, 4f)
        val edgeX = viewport.width * (zoom - 1f) / 2f
        val edgeY = viewport.height * (zoom - 1f) / 2f
        pan = Offset((pan.x + panChange.x).coerceIn(-edgeX, edgeX), (pan.y + panChange.y).coerceIn(-edgeY, edgeY))
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(ScanInk).safeDrawingPadding().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(filename, Modifier.weight(1f).padding(horizontal = 8.dp), color = Color.White, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_close), "Close photo preview", tint = Color.White)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).onSizeChanged { viewport = it }.transformable(transform)) {
                ScanPhoto(uri, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    val edgeX = size.width * (zoom - 1f) / 2f
                    val edgeY = size.height * (zoom - 1f) / 2f
                    translationX = pan.x.coerceIn(-edgeX, edgeX)
                    translationY = pan.y.coerceIn(-edgeY, edgeY)
                })
            }
        }
    }
}
