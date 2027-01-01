package com.sortify.aurora.engine

object RootScripts {
    fun quote(path: String): String = "'" + path.replace("'", "'\\''") + "'"

    fun replace(src: String, dst: String): String {
        val s = quote(src)
        val d = quote(dst)
        val part = quote(dst.substringBeforeLast('/') + "/.sortify-") + "\$\$.part"
        return "[ -f $s ] && [ -f $d ] || exit 1; t=$part; trap 'rm -f \"\$t\"' EXIT HUP INT TERM; " +
            "cp $s \"\$t\" && [ \"\$(stat -c %s $s)\" = \"\$(stat -c %s \"\$t\")\" ] && mv -f \"\$t\" $d"
    }

    fun deleteTree(path: String): String {
        val p = quote(path)
        return "[ -d $p ] && [ ! -L $p ] || exit 1; rm -rf $p 2>/dev/null; if [ -e $p ]; then find $p | head -n 50; fi"
    }

    fun copy(src: String, dst: String): String =
        "if [ -d ${quote(src)} ]; then ${copyFolder(src, dst)}; else ${copyOne(src, dst)}; fi"

    private fun listing(path: String) = "\$(cd $path && find . -exec stat -c '%n %F' {} + | sort && " +
        "find . -type f -exec stat -c '%n %s' {} + | sort)"

    private fun copyFolder(src: String, dst: String): String {
        if (dst.startsWith("$src/")) return "exit 1"
        val s = quote(src)
        val d = quote(dst)
        val part = quote(dst.substringBeforeLast('/') + "/.sortify-") + "\$\$.part"
        return "[ ! -e $d ] && [ ! -L $d ] && [ -z \"\$(find $s -type l)\" ] || exit 1; t=$part; " +
            "trap 'rm -rf \"\$t\"' EXIT HUP INT TERM; cp -R $s \"\$t\" && " +
            "[ \"${listing(s)}\" = \"${listing("\"\$t\"")}\" ] && mv -n \"\$t\" $d && [ ! -e \"\$t\" ]"
    }

    private fun copyOne(src: String, dst: String): String {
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
            "if [ -d $s ]; then ${copyFolder(src, dst)} && [ \"${listing(s)}\" = \"${listing(d)}\" ] && rm -rf $s; " +
                "else ${copyOne(src, dst)} && rm -f $s; fi"
        }
    }
}
