package dev.gclean.app

import android.app.Application

/**
 * 应用壳（原版是内核管理器的初始化流程；我们只保留壳本身，
 * 真正的初始化在 dev.gclean.module.GcleanModule 注入侧）。
 */
class BaseApplication : Application()
