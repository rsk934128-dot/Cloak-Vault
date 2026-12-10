package com.example.guard

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import android.os.Parcel
import com.example.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

enum class ShizukuConnectionState {
    NOT_INSTALLED,
    NOT_RUNNING,
    NEEDS_PERMISSION,
    READY
}

object ShizukuBridge {

    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val SHIZUKU_PERMISSION_REQUEST_CODE = 5101

    @Volatile
    private var remoteBinder: IBinder? = null

    @Volatile
    private var pendingBinderDeferred: CompletableDeferred<IBinder?>? = null

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remoteBinder = service
            pendingBinderDeferred?.complete(service)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remoteBinder = null
        }
    }

    fun getConnectionState(context: Context): ShizukuConnectionState {
        val installed = isShizukuInstalled(context)
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) {
            return if (installed) ShizukuConnectionState.NOT_RUNNING else ShizukuConnectionState.NOT_INSTALLED
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        return if (granted) ShizukuConnectionState.READY else ShizukuConnectionState.NEEDS_PERMISSION
    }

    fun isShizukuInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)
    }

    fun requestPermission(): Boolean {
        return runCatching {
            if (Shizuku.pingBinder()) {
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun openShizukuAppOrStore(context: Context) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }
        } else {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$SHIZUKU_PACKAGE")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(marketIntent) }
        }
    }

    suspend fun setPackageHidden(context: Context, packageName: String, hidden: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            if (getConnectionState(context) != ShizukuConnectionState.READY) return@withContext false
            val binder = getOrBindService(context) ?: return@withContext false

            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            try {
                data.writeInterfaceToken(ShizukuPackageHiderService.DESCRIPTOR)
                data.writeString(packageName)
                data.writeInt(if (hidden) 1 else 0)
                binder.transact(ShizukuPackageHiderService.TRANSACTION_SET_HIDDEN, data, reply, 0)
                reply.readException()
                reply.readInt() == 1
            } catch (_: Throwable) {
                remoteBinder = null
                false
            } finally {
                data.recycle()
                reply.recycle()
            }
        }

    suspend fun grantAppPermission(
        context: Context,
        packageName: String,
        opCode: Int,
        extraValue: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        if (getConnectionState(context) != ShizukuConnectionState.READY) return@withContext false
        val binder = getOrBindService(context) ?: return@withContext false

        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(ShizukuPackageHiderService.DESCRIPTOR)
            data.writeString(packageName)
            data.writeInt(opCode)
            data.writeString(extraValue)
            binder.transact(ShizukuPackageHiderService.TRANSACTION_GRANT_APP_OP, data, reply, 0)
            reply.readException()
            reply.readInt() == 1
        } catch (_: Throwable) {
            remoteBinder = null
            false
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    suspend fun queryAppOpAllowed(
        context: Context,
        packageName: String,
        opName: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (getConnectionState(context) != ShizukuConnectionState.READY) return@withContext false
        val binder = getOrBindService(context) ?: return@withContext false

        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(ShizukuPackageHiderService.DESCRIPTOR)
            data.writeString(packageName)
            data.writeString(opName)
            binder.transact(ShizukuPackageHiderService.TRANSACTION_QUERY_APP_OP, data, reply, 0)
            reply.readException()
            reply.readInt() == 1
        } catch (_: Throwable) {
            remoteBinder = null
            false
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    private suspend fun getOrBindService(context: Context): IBinder? {
        val existing = remoteBinder
        if (existing != null && existing.isBinderAlive) return existing

        val deferred = CompletableDeferred<IBinder?>()
        pendingBinderDeferred = deferred

        val args = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuPackageHiderService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_hider")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

        runCatching {
            Shizuku.bindUserService(args, userServiceConnection)
        }.onFailure {
            return null
        }

        return withTimeoutOrNull(4000L) {
            deferred.await()
        }
    }
}
