package com.utkuglsvn.eventinspector.internal

import android.os.Bundle

internal object BundleConverter {

    fun convert(bundle: Bundle?): List<Param> {
        if (bundle == null) return emptyList()
        return bundle.keySet().sorted().map { key ->
            @Suppress("DEPRECATION")
            val value = bundle.get(key)
            Param(key, render(value), typeName(value))
        }
    }

    /** Firebase `items` are arrays or lists of Bundles, so nested Bundles are expanded. */
    private fun render(value: Any?): String = when (value) {
        is Bundle -> renderBundle(value)
        is Array<*> -> value.joinToString(prefix = "[", postfix = "]") { render(it) }
        is Iterable<*> -> value.joinToString(prefix = "[", postfix = "]") { render(it) }
        else -> stringify(value)
    }

    private fun renderBundle(bundle: Bundle): String =
        bundle.keySet().sorted().joinToString(prefix = "{", postfix = "}") { key ->
            @Suppress("DEPRECATION")
            "$key=${render(bundle.get(key))}"
        }
}
