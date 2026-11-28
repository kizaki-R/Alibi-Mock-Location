package com.kizakiworks.alibimocklocation.xposed

import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Executable
import java.lang.reflect.Method
import java.lang.reflect.Modifier

object HookUtil {

    fun findClassOrNull(name: String, classLoader: ClassLoader?): Class<*>? {
        return runCatching {
            if (classLoader != null) Class.forName(name, false, classLoader) else Class.forName(name)
        }.getOrNull()
    }

    fun hookAllMethods(
        module: XposedInterface,
        clazz: Class<*>,
        methodName: String,
        hooker: XposedInterface.Hooker
    ): Int {
        var count = 0
        for (method in clazz.declaredMethods) {
            if (method.name != methodName) continue
            val modifiers = method.modifiers
            if (Modifier.isAbstract(modifiers) || method.isBridge || method.isSynthetic) continue
            runCatching {
                module.hook(method).intercept(hooker)
                count++
            }.onFailure {
                HookLogger.warn(
                    "Failed hooking ${clazz.simpleName}.$methodName(${method.parameterTypes.joinToString { p -> p.simpleName }})",
                    it
                )
            }
        }
        return count
    }

    fun zeroValueForSettingReturn(executable: Executable): Any? {
        val returnType = (executable as? Method)?.returnType ?: return null
        return when (returnType) {
            String::class.java -> "0"
            Int::class.javaPrimitiveType, Int::class.javaObjectType -> 0
            Long::class.javaPrimitiveType, Long::class.javaObjectType -> 0L
            Float::class.javaPrimitiveType, Float::class.javaObjectType -> 0f
            else -> null
        }
    }
}
