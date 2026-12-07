package com.arthurbernardo.launcherrav4.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arthurbernardo.launcherrav4.sistema.AppInstalado
import com.arthurbernardo.launcherrav4.sistema.Sistema

/** Todos os apps da central, para não depender do launcher de fábrica. */
@Composable
fun TelaApps(apps: List<AppInstalado>?) {
    val c = LocalCores.current
    val ctx = LocalContext.current
    Cartao(Modifier.fillMaxSize().padding(start = 12.dp, end = 16.dp, bottom = 10.dp)) {
        if (apps == null) {
            Text("Carregando apps…", Modifier.align(Alignment.Center), style = TextStyle(color = c.apagado, fontSize = 18.sp))
            return@Cartao
        }
        LazyVerticalGrid(
            GridCells.Fixed(8), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(apps, key = { it.componente.flattenToString() }) { app ->
                Column(Modifier.toque { Sistema.abrir(ctx, app) }.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(64.dp)) { Image(app.icone, app.rotulo, Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(8.dp))
                    Text(app.rotulo, style = TextStyle(color = c.texto, fontSize = 14.sp, textAlign = TextAlign.Center),
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
