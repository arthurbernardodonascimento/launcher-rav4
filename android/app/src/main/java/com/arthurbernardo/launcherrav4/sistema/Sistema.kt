package com.arthurbernardo.launcherrav4.sistema

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** Apps de fábrica da central (FYT/SYU), com alternativas caso algum não exista. */
object AppsCentral {
    val mapa = listOf("com.google.android.apps.maps", "com.waze")
    val musica = listOf("com.syu.music", "com.android.music")
    val radio = listOf("com.syu.radio", "com.syu.carradio", "com.android.fmradio")
    val telefone = listOf("com.syu.bt", "com.android.dialer")
    val projecao = listOf("com.syu.carlink")
    val ajustesSistema = listOf("com.syu.settings", "com.android.settings")
    val som = listOf("com.syu.eq")
}

data class AppInstalado(val rotulo: String, val componente: ComponentName, val icone: ImageBitmap)

object Sistema {
    /** Abre o primeiro app da lista que estiver instalado. */
    fun abrir(ctx: Context, pacotes: List<String>, nome: String): Boolean {
        for (p in pacotes) {
            val i = ctx.packageManager.getLaunchIntentForPackage(p) ?: continue
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            try { ctx.startActivity(i); return true } catch (_: Exception) {}
        }
        Toast.makeText(ctx, "$nome não encontrado nesta central", Toast.LENGTH_SHORT).show()
        return false
    }

    fun abrir(ctx: Context, app: AppInstalado) {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.componente)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try { ctx.startActivity(i) } catch (_: Exception) {
            Toast.makeText(ctx, "Não foi possível abrir ${app.rotulo}", Toast.LENGTH_SHORT).show()
        }
    }

    /** Todos os apps com ícone, exceto este launcher. Demora: chamar fora da thread principal. */
    fun listarApps(ctx: Context): List<AppInstalado> {
        val pm = ctx.packageManager
        val tamanho = (64 * ctx.resources.displayMetrics.density).toInt()
        return pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), PackageManager.MATCH_ALL,
        ).filter { it.activityInfo.packageName != ctx.packageName }
            .map {
                val ai = it.activityInfo
                AppInstalado(
                    rotulo = it.loadLabel(pm).toString(),
                    componente = ComponentName(ai.packageName, ai.name),
                    icone = it.loadIcon(pm).toBitmap(tamanho, tamanho, Bitmap.Config.ARGB_8888).asImageBitmap(),
                )
            }
            .sortedBy { it.rotulo.lowercase() }
    }

    /** Este launcher é o que abre no botão HOME? */
    fun eTelaInicialPadrao(ctx: Context): Boolean {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return ctx.packageManager.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName == ctx.packageName
    }

    /** Liga pelo app Bluetooth da central (com.syu.bt atende CALL e DIAL de "tel:"). */
    fun ligar(ctx: Context, numero: String) {
        val uri = android.net.Uri.fromParts("tel", numero, null)
        for (acao in listOf(Intent.ACTION_CALL, Intent.ACTION_DIAL)) {
            try {
                ctx.startActivity(Intent(acao, uri).setPackage("com.syu.bt").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return
            } catch (_: Exception) {}
        }
        Toast.makeText(ctx, "Não foi possível ligar pelo Bluetooth da central", Toast.LENGTH_SHORT).show()
    }

    /** Abre uma tela do app Bluetooth da central pela ação (ex.: "com.syu.bt.act.ActBtContact"). */
    fun abrirTelaBt(ctx: Context, acao: String) {
        try { ctx.startActivity(Intent(acao).setPackage("com.syu.bt").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { abrir(ctx, AppsCentral.telefone, "Telefone") }
    }

    fun ajustesTelaInicial(ctx: Context) {
        val i = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(i) } catch (_: Exception) {
            Toast.makeText(ctx, "A central não tem essa tela. Aperte HOME e escolha o Launcher RAV4.", Toast.LENGTH_LONG).show()
        }
    }

    // ---------- mídia e volume ----------
    private fun audio(ctx: Context) = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /** Manda play/pausa/próxima/anterior para o app que estiver tocando. */
    fun teclaMidia(ctx: Context, codigo: Int) {
        val am = audio(ctx)
        val agora = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(agora, agora, KeyEvent.ACTION_DOWN, codigo, 0))
        am.dispatchMediaKeyEvent(KeyEvent(agora, agora, KeyEvent.ACTION_UP, codigo, 0))
    }

    fun tocando(ctx: Context) = audio(ctx).isMusicActive

    fun volume(ctx: Context) = audio(ctx).getStreamVolume(AudioManager.STREAM_MUSIC)
    fun volumeMax(ctx: Context) = audio(ctx).getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    fun mudarVolume(ctx: Context, delta: Int) {
        audio(ctx).adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (delta > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            0,
        )
    }
}
