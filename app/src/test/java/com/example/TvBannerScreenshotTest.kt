package com.example

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CulinaryBodyFontFamily
import com.example.ui.theme.CulinaryDisplayFontFamily
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class TvBannerScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun capture_tv_banner() {
    composeTestRule.setContent {
      MyApplicationTheme {
        Image(
          painter = painterResource(id = R.drawable.ic_tv_banner),
          contentDescription = "OpenKitchen TV Banner",
          modifier = Modifier.size(320.dp, 180.dp)
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/tv_banner.png")
  }

  @Test
  @Config(qualifiers = "w320dp-h180dp-mdpi", sdk = [36])
  fun capture_tv_banner_320x180() {
    composeTestRule.setContent {
      MyApplicationTheme {
        Image(
          painter = painterResource(id = R.drawable.ic_tv_banner),
          contentDescription = "OpenKitchen TV Banner 320x180",
          modifier = Modifier.size(320.dp, 180.dp)
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "../public/assets/tv_banner_320x180.png")
  }

  @Test
  @Config(qualifiers = "w1920dp-h1080dp-mdpi", sdk = [36])
  fun capture_tv_banner_1920x1080() {
    composeTestRule.setContent {
      MyApplicationTheme {
        Image(
          painter = painterResource(id = R.drawable.ic_tv_banner),
          contentDescription = "OpenKitchen TV Banner 1920x1080",
          modifier = Modifier.size(1920.dp, 1080.dp)
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "../public/assets/tv_banner_1920x1080.png")
  }

  @Test
  @Config(qualifiers = "w512dp-h512dp-mdpi", sdk = [36])
  fun capture_store_icon_512() {
    composeTestRule.setContent {
      MyApplicationTheme {
        Box(
          modifier = Modifier
            .size(512.dp)
            .background(Color(0xFF220F08)),
          contentAlignment = Alignment.Center
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_launcher_foreground_art),
            contentDescription = "OpenKitchen Play Store Icon 512x512",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
          )
        }
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "../public/assets/icon_512.png")
  }

  @Test
  @Config(qualifiers = "w1024dp-h500dp-mdpi", sdk = [36])
  fun capture_feature_graphic_1024x500() {
    composeTestRule.setContent {
      MyApplicationTheme {
        Box(
          modifier = Modifier
            .size(1024.dp, 500.dp)
            .background(
              Brush.linearGradient(
                colors = listOf(
                  Color(0xFF100704),
                  Color(0xFF1E0D07),
                  Color(0xFF3D160A),
                  Color(0xFF7A240B)
                ),
                start = Offset(0f, 0f),
                end = Offset(1024f, 500f)
              )
            )
        ) {
          // Ambient Glow & Golden Horizon Arc
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  Color(0x55FF7043),
                  Color(0x22FFB300),
                  Color.Transparent
                ),
                center = Offset(230f, 250f),
                radius = 240f
              ),
              radius = 240f,
              center = Offset(230f, 250f)
            )
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  Color(0x30FF7043),
                  Color.Transparent
                ),
                center = Offset(900f, 90f),
                radius = 200f
              ),
              radius = 200f,
              center = Offset(900f, 90f)
            )
            val arcPath = Path().apply {
              moveTo(0f, 480f)
              cubicTo(340f, 450f, 680f, 462f, 1024f, 418f)
            }
            drawPath(
              path = arcPath,
              color = Color(0x28FFD54F),
              style = Stroke(width = 3f)
            )
          }

          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 48.dp, vertical = 32.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Left: Gourmet Medallion with Chef Toque & Cloche Insignia
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.size(300.dp)
            ) {
              // Outer Halo Ring
              Box(
                modifier = Modifier
                  .size(294.dp)
                  .border(
                    width = 3.dp,
                    color = Color(0x40FFA000),
                    shape = CircleShape
                  )
              )
              // Golden Bezel Ring
              Box(
                modifier = Modifier
                  .size(274.dp)
                  .background(
                    brush = Brush.linearGradient(
                      colors = listOf(
                        Color(0xFFFFE082),
                        Color(0xFFFFB300),
                        Color(0xFFE65100)
                      )
                    ),
                    shape = CircleShape
                  )
                  .padding(9.dp)
              ) {
                // Inner Espresso Medallion Disc
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF220F08))
                    .border(
                      width = 2.dp,
                      color = Color(0x66FFD54F),
                      shape = CircleShape
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  Image(
                    painter = painterResource(id = R.drawable.ic_splash_logo),
                    contentDescription = "OpenKitchen Gourmet Medallion",
                    modifier = Modifier
                      .size(268.dp)
                      .offset(y = (-2).dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.width(38.dp))

            // Right: Store Branding, Title & Feature Pills
            Column(
              verticalArrangement = Arrangement.Center,
              modifier = Modifier.weight(1f)
            ) {
              // Top Badge Pill
              Surface(
                color = Color(0x66000000),
                shape = RoundedCornerShape(50),
                modifier = Modifier.border(
                  width = 1.5.dp,
                  color = Color(0x88FFB74D),
                  shape = RoundedCornerShape(50)
                )
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = Color(0xFFFFE082),
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  repeat(3) {
                    Icon(
                      imageVector = Icons.Default.Star,
                      contentDescription = null,
                      tint = Color(0xFFFFD54F),
                      modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "MOBILE • TABLET • ANDROID TV",
                    fontFamily = CulinaryBodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.8.sp,
                    color = Color(0xFFFFF8E7),
                    maxLines = 1
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              // Title: OPEN KITCHEN
              Row(verticalAlignment = Alignment.Bottom) {
                Text(
                  text = "OPEN ",
                  fontFamily = CulinaryDisplayFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 68.sp,
                  letterSpacing = 1.5.sp,
                  color = Color(0xFFFFFDF7),
                  maxLines = 1
                )
                Text(
                  text = "KITCHEN",
                  fontFamily = CulinaryDisplayFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 68.sp,
                  letterSpacing = 1.5.sp,
                  color = Color(0xFFFFB300),
                  maxLines = 1
                )
              }

              Spacer(modifier = Modifier.height(8.dp))

              // Tagline
              Text(
                text = "Guided Cook Mode, Voice Assistant & Offline Cookbook",
                fontFamily = CulinaryBodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 19.sp,
                letterSpacing = 0.3.sp,
                color = Color(0xFFFFE0B2),
                maxLines = 1
              )

              Spacer(modifier = Modifier.height(24.dp))

              // Feature Chips Row
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                FeatureBadgeChip(icon = Icons.Default.RecordVoiceOver, label = "VOICE GUIDE")
                FeatureBadgeChip(icon = Icons.Default.Timer, label = "STEP TIMERS")
                FeatureBadgeChip(icon = Icons.AutoMirrored.Filled.MenuBook, label = "OFFLINE COOKBOOK")
                FeatureBadgeChip(icon = Icons.Default.Tv, label = "TV D-PAD")
              }
            }
          }
        }
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "../public/assets/feature_graphic_1024x500.png")
  }
}

@androidx.compose.runtime.Composable
private fun FeatureBadgeChip(icon: ImageVector, label: String) {
  Surface(
    color = Color(0x66140804),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.border(
      width = 1.2.dp,
      color = Color(0x77FFB74D),
      shape = RoundedCornerShape(12.dp)
    )
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color(0xFFFFD54F),
        modifier = Modifier.size(15.dp)
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        fontFamily = CulinaryBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        letterSpacing = 0.6.sp,
        color = Color(0xFFFFF8E7),
        maxLines = 1,
        softWrap = false
      )
    }
  }
}
