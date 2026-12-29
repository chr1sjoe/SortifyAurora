package com.sortify.aurora.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.sortify.aurora.ui.icons.SortifyIcons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sortify.aurora.BuildConfig
import com.sortify.aurora.R
import androidx.compose.ui.res.stringResource

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val notices = remember {
        runCatching {
            context.assets.open("third_party_notices.txt").bufferedReader().use { it.readText() }
        }.getOrElse { context.getString(R.string.notices_missing) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(SortifyIcons.ArrowBack, label = stringResource(R.string.back), onClick = onBack)
                Heading(stringResource(R.string.about_title))
            }
        }

        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(112.dp)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF4783DA), Color(0xFF9EC0EF))),
                            RoundedCornerShape(26.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = stringResource(R.string.app_icon_desc),
                        modifier = Modifier.size(112.dp)
                    )
                }
                Text(
                    "Sortify Aurora",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Panel {
                Title(stringResource(R.string.license_title))
                MutedText(
                    stringResource(R.string.license_source)
                )
                MutedText(
                    stringResource(R.string.license_deps)
                )
            }
        }

        item {
            Panel {
                Title(stringResource(R.string.asset_attribution))
                MutedText(
                    stringResource(R.string.asset_note)
                )
                MutedText(stringResource(R.string.system_assets))
            }
        }

        item {
            Panel {
                Title(stringResource(R.string.third_party_title))
                Text(notices, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
