package dev.gclean.app

/**
 * JNI 占位（原版 内核接口）。我们的模块不需要内核能力，
 * 所有查询返回「不适用」的静态值，仅为了让 UI 代码原样编译。
 */
object Natives {
    const val KERNEL_SU_DOMAIN = 0
    const val ROOT_UID = 0
    const val ROOT_GID = 0

    val version: Int = 0
    val kernelUAPIVersion: Int = 0
    val managerUAPIVersion: Int = 0

    fun isManager(): Boolean = false
    fun isFullFeatured(): Boolean = true
    fun isLkmMode(): Boolean = false
    fun isLkmBundled(): Boolean = false
    fun isSafeMode(): Boolean = false
    fun isLateLoadMode(): Boolean = false
    fun isPrBuild(): Boolean = false
    fun isDefaultUmountModules(): Boolean = false
    fun uidShouldUmount(uid: Int): Boolean = false

    fun getFullVersion(): String = "gclean-standalone"
    fun getHookType(): String = "libxposed"
    fun getSuperuserCount(): Int = 0
    fun getUserName(uid: Int): String = uid.toString()

    class Profile {
        var name: String = ""
        var packageName: String = ""
        var uid: Int = 0
        var allowSu: Boolean = false
        var rootUseDefault: Boolean = true
        var suPolicy: Int = 0
        var umountModules: Boolean = false
    }
}
