package com.utkuglsvn.eventinspector.internal

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri

internal object InspectorContext {
    @Volatile
    var app: Context? = null
}

/** Captures the application context at startup so `EventInspector.log` needs no Context. */
internal class InspectorInitProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        InspectorContext.app = context?.applicationContext
        return true
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?): Int = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?): Int = 0
}
