package pro.halim.maadan.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import pro.halim.maadan.R
import pro.halim.maadan.data.Kind

data class Metal(
    val ground: Color,
    val ink: Color,
    val onInk: Color,
    val dark: Color,
    val mid: Color,
    val light: Color,
    val spikes: Float = 0f,
    val cube: Float = 0f,
)

val Silver = Metal(Color(0xFFD5DBDD), Color(0xFF171B1E), Color(0xFFF1F4F5), Color(0xFF1A2126), Color(0xFF9AA7B0), Color(0xFFFFFFFF))

val Kind.metal: Metal
    get() = when (this) {
        Kind.Work -> Metal(Color(0xFF93C4B2), Color(0xFF0E2620), Color(0xFFD9EEE6), Color(0xFF3A140A), Color(0xFFC2683C), Color(0xFFFFE3CC))
        Kind.Life -> Metal(Color(0xFFE6E1DA), Color(0xFF2B2114), Color(0xFFF6F1E6), Color(0xFF4A2C05), Color(0xFFD9A233), Color(0xFFFFF6D6))
        Kind.Defence -> Metal(Color(0xFF7E2E1A), Color(0xFFFBEDE4), Color(0xFF5E1F10), Color(0xFF0D0F12), Color(0xFF6B737B), Color(0xFFEEF3F6), spikes = 0.03f)
        Kind.Call -> Metal(Color(0xFFC2331D), Color(0xFFFFFFFF), Color(0xFFA32412), Color(0xFF14181D), Color(0xFFA9B4BD), Color(0xFFFFFFFF))
        Kind.Fool -> Metal(Color(0xFF252A2F), Color(0xFFF0EEE2), Color(0xFF252A2F), Color(0xFF1E1A08), Color(0xFFA89A55), Color(0xFFFBF7D2), cube = 1f)
    }

object Paper {
    val ground = Color(0xFFF3F4F2)
    val ink = Color(0xFF17191A)
    val soft = Color(0xFF4A4F50)
    val rule = Color(0xFFC9CCC8)
    val alarm = Color(0xFFA32A17)
}

val Unbounded = FontFamily(Font(R.font.unbounded_500, FontWeight.Medium))

val Figtree = FontFamily(
    Font(R.font.figtree_400, FontWeight.Normal),
    Font(R.font.figtree_500, FontWeight.Medium),
    Font(R.font.figtree_600, FontWeight.SemiBold),
)

object Type {
    val title = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 23.sp, lineHeight = 29.sp, letterSpacing = (-0.02).em, lineBreak = LineBreak.Heading)
    val closing = title.copy(fontSize = 29.sp, lineHeight = 36.sp)
    val sheet = title.copy(fontSize = 21.sp, lineHeight = 27.sp)
    val brand = title.copy(fontSize = 18.sp, lineHeight = 24.sp)
    val body = TextStyle(fontFamily = Figtree, fontSize = 17.sp, lineHeight = 25.sp, lineBreak = LineBreak.Paragraph)
    val move = body.copy(fontSize = 18.sp, lineHeight = 26.sp)
    val action = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp)
    val choice = action.copy(fontWeight = FontWeight.Medium)
    val label = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp)
    val small = TextStyle(fontFamily = Figtree, fontSize = 15.sp, lineHeight = 22.sp)
}
