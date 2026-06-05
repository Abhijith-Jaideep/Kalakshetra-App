package com.example.kalakshetra.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.repository.EventRepository
import com.example.kalakshetra.ui.theme.KalakshetraTheme

@Composable
fun HomePage(modifier: Modifier = Modifier){
    val eventList: List<Event> = EventRepository().getEvents()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 24.dp, bottom = 128.dp)
    ) {
        Brander()
        Spacer(Modifier.height(20.dp))
        Badges()
        Spacer(Modifier.height(20.dp))
        NextLiveEvent(eventList[0])
        Spacer(Modifier.height(20.dp))
        FeatureGrid()
        //AboutUsCard()
        Spacer(Modifier.height(20.dp))
        OurMission()


    }
}

@Composable
fun Brander(modifier: Modifier = Modifier){
    val logoImage = painterResource(R.drawable.logo)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 30.dp)
        ,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFD700).copy(alpha = 0.65f),
                                    Color(0xFFD4AF37).copy(alpha = 0.30f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.maxDimension / 2f
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .border(
                            width = 3.dp,
                            color = Color(0xFFFFD700),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = logoImage,
                        contentDescription = "Kalakshetra logo",
                        modifier = Modifier.size(150.dp)
                    )
                }
            }
        }
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = buildAnnotatedString {
                withStyle(
                    style = SpanStyle(
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 50.sp,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append("Kalakshetra\n")
                }

                withStyle(
                    style = SpanStyle(
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Normal
                    )
                ) {
                    append("Events Hub")
                }
            },
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun Badges(modifier: Modifier = Modifier){
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Card(
            Modifier
                .weight(1f)
                .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(10.dp)) ,
            colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                    )
        )
        {
            Text(
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
                ,
                text = buildAnnotatedString {
                    withStyle(SpanStyle(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )){
                        append("500+\n")
                    }
                    withStyle(SpanStyle(

                    )){
                        append("Students")
                    }
                }
            )
        }
        Card(
            Modifier
                .weight(1f)
                .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(10.dp)),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )
        {
            Text(
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
                ,
                text = buildAnnotatedString {
                    withStyle(SpanStyle(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )){
                        append("10+\n")
                    }
                    withStyle(SpanStyle(

                    )){
                        append("Events")
                    }
                }
            )
        }
        Card(
            Modifier
                .weight(1f)
                .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(10.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
            )
        )
        {
            Text(
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
                ,
                text = buildAnnotatedString {
                    withStyle(SpanStyle(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )){
                        append("1+\n")
                    }
                    withStyle(SpanStyle(

                    )){
                        append("Years")
                    }
                }
            )
        }
    }
}

@Composable
fun NextLiveEvent(event: Event,modifier: Modifier = Modifier){
    Card(
        modifier = Modifier
            .border(width = 2.dp,color = MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(10.dp))
        ,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ){
        Column(
            Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2A2A2A), // light gray
                            Color(0xFF111111), // dark gray
                            Color.Black        // black
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Text(
                "Next Live Event",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = event.title,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if(event.isLive) "LIVE" else "",
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "${event.day}, ${event.time}",
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun AboutUsCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2A2A2A), // light gray
                            Color(0xFF111111), // dark gray
                            Color.Black        // black
                        )
                    )
                )
                .border(
                    2.dp,
                    MaterialTheme.colorScheme.outline,
                    RoundedCornerShape(10.dp)
                )
                .padding(16.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        append("About Us\n")
                    }

                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        append(
                            "Welcome to Kalakshetra, a premier center for arts and cultural activities. " +
                                    "We are dedicated to preserving and promoting traditional and contemporary " +
                                    "performing arts through various programs and events."
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun FeatureGrid(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                title = "Music Classes",
                subtitle = "Professional training",
                icon = Icons.Default.MusicNote,
                modifier = Modifier.weight(1f)
            )

            FeatureCard(
                title = "Weekly Events",
                subtitle = "Live performances",
                icon = Icons.Default.CalendarMonth,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                title = "Community",
                subtitle = "Join our family",
                icon = Icons.Default.Groups,
                modifier = Modifier.weight(1f)
            )

            FeatureCard(
                title = "Growth",
                subtitle = "Develop your talent",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun FeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(145.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1A1A),
                            Color(0xFF0A0A0A),
                            Color.Black
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.Black,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun OurMission(){
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 3.dp,color = Color.DarkGray, shape = RoundedCornerShape(10.dp))
            ,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
    ){
        Column(
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFD4AF37),
                            Color(0xFFFFD700),
                            Color(0xFFFFC107),
                            Color(0xFFD4AF37)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        append("Our Mission\n")
                    }

                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontStyle = FontStyle.Italic
                        )
                    ) {
                        append(
                            "To create a vibrant cultural hub that nurtures artistic talent, celebrates diversity, and brings communities together through the transformative power of the performing arts."
                        )
                    }
                }
            )
        }
    }
}

@Preview(showBackground=true,
    showSystemUi = true)
@Composable
fun HomePagePreview()
{
    KalakshetraTheme {
        HomePage()
    }
}
