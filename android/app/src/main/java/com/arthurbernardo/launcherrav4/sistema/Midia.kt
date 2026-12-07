package com.arthurbernardo.launcherrav4.sistema

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Serviço vazio: só existe para o Android liberar a lista de players (MediaSession).
 * O Arthur autoriza uma vez em "Acesso às notificações".
 */
class OuvinteNotificacoes : NotificationListenerService()

data class Midia(
    val app: String,
    val titulo: String?,
    val artista: String?,
    val capa: Bitmap?,
    val tocando: Boolean,
    val posicaoMs: Long?,       // no instante [lidoEm]
    val duracaoMs: Long?,
    val lidoEm: Long = SystemClock.elapsedRealtime(),
    val velocidade: Float = 1f,
) {
    /** Posição estimada agora, sem precisar de atualização do player a cada segundo. */
    fun posicaoAgora(): Long? = posicaoMs?.let {
        if (!tocando) it else it + ((SystemClock.elapsedRealtime() - lidoEm) * velocidade).toLong()
    }
}

/** Acompanha o player ativo da central (Spotify, Música da FYT, rádio…) pelo MediaSession. */
class MidiaAtual(contexto: Context) {
    private val ctx = contexto.applicationContext
    private val gerente = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val ouvinte = ComponentName(ctx, OuvinteNotificacoes::class.java)
    private val principal = Handler(Looper.getMainLooper())

    private val _midia = MutableStateFlow<Midia?>(null)
    val midia: StateFlow<Midia?> = _midia
    private val _permitido = MutableStateFlow(false)
    val permitido: StateFlow<Boolean> = _permitido

    private var controle: MediaController? = null
    private var iniciado = false

    private val aoMudar = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publicar()
        override fun onPlaybackStateChanged(state: PlaybackState?) = escolher(sessoesAtivas())
        override fun onSessionDestroyed() = escolher(sessoesAtivas())
    }
    private val aoMudarSessoes = MediaSessionManager.OnActiveSessionsChangedListener { escolher(it ?: emptyList()) }

    /** Chamar ao abrir e ao voltar para o launcher (a permissão pode ter sido dada nesse meio tempo). */
    fun iniciar() {
        val ok = temPermissao()
        _permitido.value = ok
        if (!ok || iniciado) { if (ok) escolher(sessoesAtivas()); return }
        try {
            gerente.addOnActiveSessionsChangedListener(aoMudarSessoes, ouvinte, principal)
            iniciado = true
            escolher(sessoesAtivas())
        } catch (_: SecurityException) {
            _permitido.value = false
        }
    }

    private fun temPermissao(): Boolean {
        val lista = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: return false
        return lista.split(':').any { ComponentName.unflattenFromString(it) == ouvinte }
    }

    private fun sessoesAtivas(): List<MediaController> =
        try { gerente.getActiveSessions(ouvinte) } catch (_: SecurityException) { emptyList() }

    /** Prefere o player que está tocando; se nenhum estiver, o mais recente. */
    private fun escolher(sessoes: List<MediaController>) {
        val melhor = sessoes.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessoes.firstOrNull()
        if (melhor?.sessionToken != controle?.sessionToken) {
            controle?.unregisterCallback(aoMudar)
            controle = melhor
            melhor?.registerCallback(aoMudar, principal)
        }
        publicar()
    }

    private fun publicar() {
        val c = controle ?: run { _midia.value = null; return }
        val m = c.metadata
        val p = c.playbackState
        val duracao = m?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 }
        _midia.value = Midia(
            app = nomeApp(c.packageName),
            titulo = m?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
            artista = m?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
            capa = m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            tocando = p?.state == PlaybackState.STATE_PLAYING,
            posicaoMs = if (duracao != null) p?.position?.takeIf { it >= 0 } else null,
            duracaoMs = duracao,
            lidoEm = p?.lastPositionUpdateTime?.takeIf { it > 0 } ?: SystemClock.elapsedRealtime(),
            velocidade = p?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
        )
    }

    private fun nomeApp(pacote: String) = try {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pacote, 0)).toString()
    } catch (_: Exception) { pacote }

    /** Comandos para o player ativo; sem player conhecido, manda a tecla de mídia (como na v0.1). */
    fun tocarPausar() = controle?.transportControls?.let { t ->
        if (controle?.playbackState?.state == PlaybackState.STATE_PLAYING) t.pause() else t.play()
    } ?: Sistema.teclaMidia(ctx, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)

    fun proxima() = controle?.transportControls?.skipToNext()
        ?: Sistema.teclaMidia(ctx, android.view.KeyEvent.KEYCODE_MEDIA_NEXT)

    fun anterior() = controle?.transportControls?.skipToPrevious()
        ?: Sistema.teclaMidia(ctx, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    /** Abre o app que está tocando; sem player, abre a Música da central. */
    fun abrirApp(ctx: Context) {
        val pacote = controle?.packageName
        if (pacote != null && Sistema.abrir(ctx, listOf(pacote), nomeApp(pacote))) return
        Sistema.abrir(ctx, AppsCentral.musica, "Música")
    }

    fun pedirPermissao(ctx: Context) {
        val i = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(i) } catch (_: Exception) {
            Toast.makeText(ctx, "A central não tem essa tela. Dá para liberar pelo adb.", Toast.LENGTH_LONG).show()
        }
    }
}
