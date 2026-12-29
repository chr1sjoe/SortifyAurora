package com.sortify.aurora.notify

object BackgroundJobs {
    @Volatile
    var organize: (() -> Unit)? = null

    @Volatile
    var convert: (() -> Unit)? = null

    fun cancelOrganize() {
        organize?.invoke()
    }

    fun cancelConvert() {
        convert?.invoke()
    }
}
