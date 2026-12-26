package app.freespace.engine

import android.app.Application
import android.content.Context
import android.util.Log
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration
import java.io.File

/**
 * Application host freespace: menginisialisasi engine virtualisasi BlackBox
 * di semua proses (utama, server, dan proses aplikasi virtual).
 */
class FreespaceApp : Application() {

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        if (base == null) return
        DebugLog.init(base)
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            DebugLog.log(
                "crash",
                "Uncaught exception di thread ${thread.name}",
                error
            )
            DebugLog.dumpLogcat()
            previousHandler?.uncaughtException(thread, error)
        }
        try {
            BlackBoxCore.get().closeCodeInit()
        } catch (e: Exception) {
            Log.e(TAG, "closeCodeInit gagal", e)
        }
        try {
            BlackBoxCore.get().onBeforeMainApplicationAttach(this, base)
        } catch (e: Exception) {
            Log.e(TAG, "onBeforeMainApplicationAttach gagal", e)
        }
        try {
            BlackBoxCore.get().doAttachBaseContext(
                base,
                object : ClientConfiguration() {
                    override fun getHostPackageName(): String = base.packageName
                    override fun isHideRoot(): Boolean = false
                    override fun isEnableDaemonService(): Boolean = true

                    // Tanpa splash LauncherActivity: membuka clone yang
                    // sudah berjalan melanjutkan sesi/task sebelumnya,
                    // bukan membuka sesi baru yang stuck di splash.
                    override fun isEnableLauncherActivity(): Boolean = false
                    override fun isUseVpnNetwork(): Boolean = false
                    override fun isDisableFlagSecure(): Boolean = false
                    override fun requestInstallPackage(file: File?, userId: Int): Boolean = false

                    // freespace tidak mengirim log/crash ke pihak ketiga mana pun.
                    override fun getLogSenderChatId(): String = ""
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "doAttachBaseContext gagal", e)
        }
        try {
            BlackBoxCore.get().onAfterMainApplicationAttach(this, base)
        } catch (e: Exception) {
            Log.e(TAG, "onAfterMainApplicationAttach gagal", e)
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            BlackBoxCore.get().doCreate()
        } catch (e: Exception) {
            Log.e(TAG, "doCreate gagal", e)
        }
    }

    private companion object {
        const val TAG = "FreespaceApp"
    }
}
