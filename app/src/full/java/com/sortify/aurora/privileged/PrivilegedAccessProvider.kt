package com.sortify.aurora.privileged

object PrivilegedAccessProvider {
    fun create(): PrivilegedAccess = RootPrivilegedAccess
}
