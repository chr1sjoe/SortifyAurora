package com.sortify.aurora.engine

object RootScripts {
    fun quote(path: String): String = "'" + path.replace("'", "'\\''") + "'"

    fun copy(src: String, dst: String): String {
        val s = quote(src)
        val d = quote(dst)
        val part = quote(dst.substringBeforeLast('/') + "/.sortify-") + "\$\$.part"
        return "[ -f $s ] && [ ! -e $d ] && [ ! -L $d ] || exit 1; t=$part; trap 'rm -f \"\$t\"' EXIT HUP INT TERM; " +
            "cp $s \"\$t\" && [ \"\$(stat -c %s $s)\" = \"\$(stat -c %s \"\$t\")\" ] && " +
            "mv -n \"\$t\" $d && [ ! -e \"\$t\" ]"
    }

    fun move(src: String, dst: String): String {
        val s = quote(src)
        val d = quote(dst)
        return if (src.substringBeforeLast('/') == dst.substringBeforeLast('/')) {
            "[ -f $s ] || [ -d $s ] || exit 1; [ ! -e $d ] && [ ! -L $d ] && mv -n $s $d && [ ! -e $s ]"
        } else {
            copy(src, dst) + " && rm -f $s"
        }
    }
}
