package com.example.guard

import android.os.Binder
import android.os.Parcel
import androidx.annotation.Keep

@Keep
class ShizukuPackageHiderService : Binder() {

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        return when (code) {
            TRANSACTION_SET_HIDDEN -> {
                data.enforceInterface(DESCRIPTOR)
                val packageName = data.readString() ?: return false
                val hidden = data.readInt() == 1
                val success = executePmHide(packageName, hidden)
                reply?.writeNoException()
                reply?.writeInt(if (success) 1 else 0)
                true
            }
            TRANSACTION_GRANT_APP_OP -> {
                data.enforceInterface(DESCRIPTOR)
                val packageName = data.readString() ?: return false
                val opCode = data.readInt()
                val extraValue = data.readString().orEmpty()
                val success = executeGrantAction(packageName, opCode, extraValue)
                reply?.writeNoException()
                reply?.writeInt(if (success) 1 else 0)
                true
            }
            TRANSACTION_QUERY_APP_OP -> {
                data.enforceInterface(DESCRIPTOR)
                val packageName = data.readString() ?: return false
                val opName = data.readString() ?: return false
                val allowed = queryAppOpAllowed(packageName, opName)
                reply?.writeNoException()
                reply?.writeInt(if (allowed) 1 else 0)
                true
            }
            TRANSACTION_DESTROY -> {
                data.enforceInterface(DESCRIPTOR)
                reply?.writeNoException()
                System.exit(0)
                true
            }
            else -> super.onTransact(code, data, reply, flags)
        }
    }

    private fun isValidPackage(packageName: String): Boolean =
        packageName.matches(Regex("^[a-zA-Z0-9._]+$"))

    private fun executePmHide(packageName: String, hidden: Boolean): Boolean {
        if (!isValidPackage(packageName)) return false
        val cmd = if (hidden) {
            arrayOf("pm", "disable-user", "--user", "0", packageName)
        } else {
            arrayOf("pm", "enable", packageName)
        }
        return runCommandSuccess(cmd)
    }

    private fun executeGrantAction(packageName: String, opCode: Int, extraValue: String): Boolean {
        if (!isValidPackage(packageName)) return false
        return when (opCode) {
            OP_USAGE_ACCESS -> runCommandSuccess(
                arrayOf("appops", "set", packageName, "GET_USAGE_STATS", "allow")
            )
            OP_OVERLAY -> runCommandSuccess(
                arrayOf("appops", "set", packageName, "SYSTEM_ALERT_WINDOW", "allow")
            )
            OP_BATTERY_EXEMPT -> runCommandSuccess(
                arrayOf("dumpsys", "deviceidle", "whitelist", "+$packageName")
            )
            OP_NOTIFICATIONS -> runCommandSuccess(
                arrayOf("pm", "grant", packageName, "android.permission.POST_NOTIFICATIONS")
            )
            OP_ACCESSIBILITY_SERVICE -> {
                if (!extraValue.matches(Regex("^[a-zA-Z0-9._/$:]+$"))) return false
                val putServices = runCommandSuccess(
                    arrayOf("settings", "put", "secure", "enabled_accessibility_services", extraValue)
                )
                val enableMaster = runCommandSuccess(
                    arrayOf("settings", "put", "secure", "accessibility_enabled", "1")
                )
                putServices && enableMaster
            }
            else -> false
        }
    }

    private fun queryAppOpAllowed(packageName: String, opName: String): Boolean {
        if (!isValidPackage(packageName)) return false
        if (opName != "GET_USAGE_STATS" && opName != "SYSTEM_ALERT_WINDOW") return false
        return runCatching {
            val process = ProcessBuilder("appops", "get", packageName, opName)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor() == 0 && output.contains("allow", ignoreCase = true)
        }.getOrDefault(false)
    }

    private fun runCommandSuccess(cmd: Array<String>): Boolean {
        return runCatching {
            val process = ProcessBuilder(*cmd)
                .redirectErrorStream(true)
                .start()
            process.waitFor() == 0
        }.getOrDefault(false)
    }

    companion object {
        const val DESCRIPTOR = "com.example.guard.IShizukuPackageHider"
        const val TRANSACTION_SET_HIDDEN = FIRST_CALL_TRANSACTION + 1
        const val TRANSACTION_DESTROY = FIRST_CALL_TRANSACTION + 2
        const val TRANSACTION_GRANT_APP_OP = FIRST_CALL_TRANSACTION + 3
        const val TRANSACTION_QUERY_APP_OP = FIRST_CALL_TRANSACTION + 4

        const val OP_USAGE_ACCESS = 1
        const val OP_OVERLAY = 2
        const val OP_BATTERY_EXEMPT = 3
        const val OP_NOTIFICATIONS = 4
        const val OP_ACCESSIBILITY_SERVICE = 5
    }
}
