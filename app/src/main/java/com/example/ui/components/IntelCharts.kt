package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CountryIntel
import com.example.data.ScoredCountry
import com.example.ui.theme.LocalIntelColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun InteractiveWorldMap(
    countries: List<CountryIntel>,
    selectedCode: String,
    onSelect: (CountryIntel) -> Unit,
    modifier: Modifier = Modifier
) {
    val intel = LocalIntelColors.current
    val gridColor = intel.cardBorder.copy(alpha = 0.45f)
    val landColor = MaterialTheme.colorScheme.surfaceVariant
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val selected = countries.firstOrNull { it.code == selectedCode } ?: countries.first()

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                .border(1.dp, intel.cardBorder, RoundedCornerShape(12.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(countries) {
                        detectTapGestures { tap ->
                            val hit = countries.minByOrNull { c ->
                                hypot(tap.x - c.mapX * size.width, tap.y - c.mapY * size.height)
                            }
                            if (hit != null) {
                                val dist = hypot(tap.x - hit.mapX * size.width, tap.y - hit.mapY * size.height)
                                if (dist < 64f) onSelect(hit)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Latitude/Longitude graticule
                for (i in 1..5) {
                    drawLine(gridColor, Offset(0f, h * i / 6f), Offset(w, h * i / 6f), strokeWidth = 1f)
                }
                for (i in 1..7) {
                    drawLine(gridColor, Offset(w * i / 8f, 0f), Offset(w * i / 8f, h), strokeWidth = 1f)
                }

                // Stylized minimalist continent silhouettes
                val na = Path().apply {
                    moveTo(w * 0.08f, h * 0.16f); lineTo(w * 0.30f, h * 0.18f)
                    lineTo(w * 0.27f, h * 0.45f); lineTo(w * 0.18f, h * 0.50f); lineTo(w * 0.10f, h * 0.32f); close()
                }
                val eu = Path().apply {
                    moveTo(w * 0.44f, h * 0.14f); lineTo(w * 0.62f, h * 0.14f)
                    lineTo(w * 0.60f, h * 0.42f); lineTo(w * 0.45f, h * 0.41f); close()
                }
                val af = Path().apply {
                    moveTo(w * 0.45f, h * 0.45f); lineTo(w * 0.60f, h * 0.45f)
                    lineTo(w * 0.56f, h * 0.82f); lineTo(w * 0.47f, h * 0.72f); close()
                }
                val asia = Path().apply {
                    moveTo(w * 0.62f, h * 0.16f); lineTo(w * 0.90f, h * 0.20f)
                    lineTo(w * 0.86f, h * 0.55f); lineTo(w * 0.63f, h * 0.50f); close()
                }
                val sa = Path().apply {
                    moveTo(w * 0.23f, h * 0.54f); lineTo(w * 0.34f, h * 0.60f)
                    lineTo(w * 0.29f, h * 0.90f); lineTo(w * 0.22f, h * 0.76f); close()
                }
                val au = Path().apply {
                    moveTo(w * 0.78f, h * 0.66f); lineTo(w * 0.89f, h * 0.67f)
                    lineTo(w * 0.88f, h * 0.83f); lineTo(w * 0.79f, h * 0.82f); close()
                }
                listOf(na, eu, af, asia, sa, au).forEach { drawPath(it, landColor) }

                // Country Nodes
                countries.forEach { c ->
                    val cx = c.mapX * w
                    val cy = c.mapY * h
                    val isSel = c.code == selectedCode
                    val nodeColor = if (c.isSalaried) secondary else primary
                    if (isSel) {
                        drawCircle(nodeColor.copy(alpha = 0.28f), radius = 18f, center = Offset(cx, cy))
                        drawCircle(Color.White, radius = 9f, center = Offset(cx, cy))
                    }
                    drawCircle(nodeColor, radius = if (isSel) 6.5f else 5f, center = Offset(cx, cy))
                }
            }

            // Tooltip Overlay
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .border(1.dp, intel.cardBorder, RoundedCornerShape(10.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        "${selected.name} (${selected.code}) • ${selected.fundingType}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Net PhD $${selected.monthlyNetPhdUsd}/mo  |  Cost $${selected.monthlyFamilyCostUsd}/mo  |  PR ~${selected.prYearsRealistic}y",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(secondary, "Salaried PhD")
            LegendDot(primary, "Stipend / Fellowship")
            Text("Tap any node to inspect", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun HorizontalBarChart(
    items: List<ScoredCountry>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceVariant
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { sc ->
            val ratio = (sc.score / 100.0).toFloat().coerceIn(0f, 1f)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    sc.country.code,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(30.dp)
                )
                Canvas(modifier = Modifier.weight(1f).height(14.dp)) {
                    drawRoundRect(track, size = size, cornerRadius = CornerRadius(7f, 7f))
                    drawRoundRect(
                        color = if (sc.country.isSalaried) secondary else primary,
                        size = Size(size.width * ratio, size.height),
                        cornerRadius = CornerRadius(7f, 7f)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    String.format("%.1f", sc.score),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(36.dp)
                )
            }
        }
    }
}

@Composable
fun IncomeVsCostChart(
    countries: List<CountryIntel>,
    modifier: Modifier = Modifier
) {
    val incomeColor = MaterialTheme.colorScheme.secondary
    val costColor = LocalIntelColors.current.danger
    val maxVal = (countries.maxOfOrNull { maxOf(it.monthlyNetPhdUsd, it.monthlyFamilyCostUsd) } ?: 4500).toFloat()
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendDot(incomeColor, "Monthly Net PhD")
            LegendDot(costColor, "Family Cost")
        }
        Spacer(Modifier.height(10.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val count = countries.size.coerceAtLeast(1)
            val groupW = size.width / count
            val barW = groupW * 0.30f
            countries.forEachIndexed { idx, c ->
                val xBase = idx * groupW + groupW * 0.16f
                val ih = (c.monthlyNetPhdUsd / maxVal) * size.height
                val ch = (c.monthlyFamilyCostUsd / maxVal) * size.height
                drawRoundRect(incomeColor, Offset(xBase, size.height - ih), Size(barW, ih), CornerRadius(4f, 4f))
                drawRoundRect(costColor, Offset(xBase + barW + 4f, size.height - ch), Size(barW, ch), CornerRadius(4f, 4f))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            countries.forEach {
                Text(it.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ExecutionFunnelChart(
    stages: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        LocalIntelColors.current.ai,
        LocalIntelColors.current.sample
    )
    val maxV = (stages.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1).toFloat()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        stages.forEachIndexed { idx, (label, count) ->
            val pct = (count / maxV).coerceIn(0.08f, 1f)
            val clr = colors[idx % colors.size]
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("$count", style = MaterialTheme.typography.labelMedium, color = clr)
                }
                Spacer(Modifier.height(3.dp))
                Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                    drawRoundRect(clr.copy(alpha = 0.16f), size = size, cornerRadius = CornerRadius(5f, 5f))
                    drawRoundRect(clr, size = Size(size.width * pct, size.height), cornerRadius = CornerRadius(5f, 5f))
                }
            }
        }
    }
}

@Composable
fun MultiCountryRadarChart(
    countries: List<CountryIntel>,
    modifier: Modifier = Modifier
) {
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        LocalIntelColors.current.ai,
        LocalIntelColors.current.sample
    )
    val axes = listOf("Fund", "Family", "PR", "Afford", "Uni", "Career")
    val grid = LocalIntelColors.current.cardBorder.copy(alpha = 0.6f)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.size(220.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.42f
            // Concentric hexagons
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ring ->
                val p = Path()
                for (i in 0 until 6) {
                    val angle = (-90.0 + i * 60.0) * PI / 180.0
                    val x = center.x + (radius * ring * cos(angle)).toFloat()
                    val y = center.y + (radius * ring * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, grid, style = Stroke(width = 1.2f))
            }
            for (i in 0 until 6) {
                val angle = (-90.0 + i * 60.0) * PI / 180.0
                drawLine(grid, center, Offset(center.x + (radius * cos(angle)).toFloat(), center.y + (radius * sin(angle)).toFloat()), 1f)
            }
            countries.take(4).forEachIndexed { cIdx, c ->
                val vals = listOf(c.fundingScore, c.familyScore, c.prSpeedScore, c.affordabilityScore, c.uniQualityScore, c.careerScore)
                val p = Path()
                vals.forEachIndexed { i, v ->
                    val frac = (v / 100f).coerceIn(0f, 1f)
                    val angle = (-90.0 + i * 60.0) * PI / 180.0
                    val x = center.x + (radius * frac * cos(angle)).toFloat()
                    val y = center.y + (radius * frac * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                val clr = palette[cIdx % palette.size]
                drawPath(p, clr.copy(alpha = 0.16f))
                drawPath(p, clr, style = Stroke(width = 2.5f))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
            axes.forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            countries.take(4).forEachIndexed { idx, c ->
                LegendDot(palette[idx % palette.size], c.code)
            }
        }
    }
}

@Composable
fun ScenarioTimelineBarChart(
    optimistic: Double,
    realistic: Double,
    conservative: Double,
    modifier: Modifier = Modifier
) {
    val maxV = maxOf(optimistic, realistic, conservative, 1.0).toFloat()
    val items = listOf(
        Triple("Optimistic", optimistic, MaterialTheme.colorScheme.secondary),
        Triple("Realistic", realistic, MaterialTheme.colorScheme.primary),
        Triple("Conservative", conservative, LocalIntelColors.current.sample)
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, yrs, clr) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(92.dp))
                Canvas(Modifier.weight(1f).height(16.dp)) {
                    drawRoundRect(clr.copy(alpha = 0.16f), size = size, cornerRadius = CornerRadius(8f, 8f))
                    drawRoundRect(clr, size = Size(size.width * (yrs.toFloat() / maxV).coerceIn(0.06f, 1f), size.height), cornerRadius = CornerRadius(8f, 8f))
                }
                Spacer(Modifier.width(8.dp))
                Text(String.format("%.1f yrs", yrs), style = MaterialTheme.typography.labelMedium, color = clr, modifier = Modifier.width(58.dp))
            }
        }
    }
}

@Composable
fun CumulativeCashflowAreaChart(
    values: List<Double>,
    currencySymbol: String,
    fxRate: Double,
    modifier: Modifier = Modifier
) {
    val converted = values.map { it * fxRate }
    val minV = (converted.minOrNull() ?: 0.0).coerceAtMost(0.0).toFloat()
    val maxV = (converted.maxOrNull() ?: 1000.0).coerceAtLeast(1000.0).toFloat()
    val span = (maxV - minV).coerceAtLeast(1f)
    val lineColor = if ((converted.lastOrNull() ?: 0.0) >= 0) MaterialTheme.colorScheme.secondary else LocalIntelColors.current.danger
    val zeroLineColor = LocalIntelColors.current.cardBorder

    Column(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
            val zeroY = size.height - ((0f - minV) / span) * size.height
            drawLine(zeroLineColor, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1.5f)
            if (converted.size < 2) return@Canvas
            val stepX = size.width / (converted.size - 1)
            val linePath = Path()
            val fillPath = Path()
            converted.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = size.height - ((v.toFloat() - minV) / span) * size.height
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, zeroY)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, zeroY)
            fillPath.close()
            drawPath(
                fillPath,
                Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.35f), lineColor.copy(alpha = 0.02f)))
            )
            drawPath(linePath, lineColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
            converted.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = size.height - ((v.toFloat() - minV) / span) * size.height
                drawCircle(lineColor, radius = 5.5f, center = Offset(x, y))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            converted.forEachIndexed { idx, v ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Y$idx", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "$currencySymbol${(v / 1000.0).let { String.format("%.1fk", it) }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}
