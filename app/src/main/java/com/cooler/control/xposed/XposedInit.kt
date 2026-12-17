package com.cooler.control.xposed

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * LSPosed 入口：伪装“已连接散热背夹”以解锁 ColorOS 游戏空间 X 模式。
 *
 * 审计加固：
 * - 显式排除 abstract / native / synthetic / bridge 以及 Object 基础方法（如 equals），
 *   避免破坏目标进程的集合语义或触发 ART Hook 异常。
 * - 短路已知会因固件裁剪 `wgd` 而抛出 NoClassDefFoundError 的 GameAiToolFeature 入口。
 */
class XposedInit : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != GAME_PACKAGE) return
        try {
            hookBackClip(lpparam.classLoader)
            hookCrashGuards(lpparam.classLoader)
            XposedBridge.log("$TAG: ready")
        } catch (t: Throwable) {
            XposedBridge.log("$TAG: fatal $t")
        }
    }

    private fun hookBackClip(cl: ClassLoader) {
        for (name in CANDIDATES) {
            val c = runCatching { XposedHelpers.findClassIfExists(name, cl) }.getOrNull() ?: continue
            var hooked = 0
            for (m in c.declaredMethods) {
                if (!isSafeBackClipCandidate(m)) continue
                val rt = m.returnType
                val isBool = rt == Boolean::class.javaPrimitiveType || rt == Boolean::class.javaObjectType
                runCatching {
                    XposedBridge.hookMethod(m, object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            if (isBool || param.result is Boolean) {
                                param.result = true
                            }
                        }
                    })
                    hooked++
                }
            }
            XposedBridge.log("$TAG: $name hooked $hooked")
        }
    }

    private fun isSafeBackClipCandidate(m: Method): Boolean {
        val mods = m.modifiers
        if (Modifier.isAbstract(mods) || Modifier.isNative(mods) || m.isSynthetic || m.isBridge) {
            return false
        }
        if (m.name in EXCLUDED_METHOD_NAMES) return false
        if (m.parameterCount > 2) return false
        val rt = m.returnType
        return rt == Boolean::class.javaPrimitiveType ||
            rt == Boolean::class.javaObjectType ||
            rt == Any::class.java
    }

    /** 短路会踩空的分支，避免 NoClassDefFoundError 导致侧边栏闪退 */
    private fun hookCrashGuards(cl: ClassLoader) {
        for (name in GUARDS) {
            val c = runCatching { XposedHelpers.findClassIfExists(name, cl) }.getOrNull()
            if (c == null) {
                XposedBridge.log("$TAG: guard not found $name")
                continue
            }
            var count = 0
            for (m in c.declaredMethods) {
                if (m.name != "gameStart" && m.name != "gameStop") continue
                val mods = m.modifiers
                if (Modifier.isAbstract(mods) || Modifier.isNative(mods) || m.returnType != Void.TYPE) continue
                runCatching {
                    XposedBridge.hookMethod(m, object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            param.result = null
                            XposedBridge.log("$TAG: skipped ${param.method.name}")
                        }
                    })
                    count++
                }
            }
            XposedBridge.log("$TAG: guard $name hooked $count")
        }
    }

    companion object {
        private const val TAG = "CoolerXposed"
        private const val GAME_PACKAGE = "com.oplus.games"
        private val EXCLUDED_METHOD_NAMES = setOf(
            "equals",
            "hashCode",
            "toString",
            "clone",
            "finalize",
        )
        private val CANDIDATES = listOf(
            "business.module.perfmode.backclip.a",
            "business.module.perfmode.backclip.b",
            "business.module.perfmode.backclip.c",
            "business.module.perfmode.backclip.d",
        )
        private val GUARDS = listOf(
            "com.oplus.games.feature.gameaitool.game.GameAiToolFeature",
        )
    }
}
