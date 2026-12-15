package com.poulastaa.common.response.logging

import org.springframework.asm.ClassReader
import org.springframework.asm.ClassVisitor
import org.springframework.asm.Label
import org.springframework.asm.MethodVisitor
import org.springframework.asm.Opcodes
import org.springframework.asm.Type
import org.springframework.util.ClassUtils
import org.springframework.web.method.HandlerMethod
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

internal object HandlerLocationResolver {

    private val cache = ConcurrentHashMap<Method, String>()

    fun resolve(handler: Any?): String? {
        val handlerMethod = handler as? HandlerMethod ?: return null
        val targetClass = ClassUtils.getUserClass(handlerMethod.beanType)
        val method = handlerMethod.method
        return cache.computeIfAbsent(method) {
            resolveLocation(targetClass, method)
        }
    }

    private fun resolveLocation(targetClass: Class<*>, method: Method): String {
        val declaringClass = if (method.declaringClass.isInterface) targetClass else method.declaringClass
        val internalName = declaringClass.name.replace('.', '/')
        val descriptor = Type.getMethodDescriptor(method)

        var sourceFile: String? = null
        var firstLine: Int? = null

        val classStream = declaringClass.classLoader?.getResourceAsStream("$internalName.class")
        if (classStream != null) {
            classStream.use { stream ->
                val reader = ClassReader(stream)
                reader.accept(
                    object : ClassVisitor(Opcodes.ASM9) {
                        override fun visitSource(source: String?, debug: String?) {
                            sourceFile = source
                        }

                        override fun visitMethod(
                            access: Int,
                            name: String?,
                            desc: String?,
                            signature: String?,
                            exceptions: Array<out String>?,
                        ): MethodVisitor? {
                            if (name != method.name || desc != descriptor) return null
                            return object : MethodVisitor(Opcodes.ASM9) {
                                override fun visitLineNumber(line: Int, start: Label?) {
                                    if (firstLine == null || line < firstLine!!) {
                                        firstLine = line
                                    }
                                }
                            }
                        }
                    },
                    ClassReader.SKIP_FRAMES,
                )
            }
        }

        val file = sourceFile ?: "${declaringClass.simpleName}.kt"
        val line = firstLine ?: 1
        return "at ${declaringClass.name}.${method.name}($file:$line)"
    }
}
