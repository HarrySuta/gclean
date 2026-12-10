package dev.gclean.app.ui.viewmodel

/** 主页分区请求占位（原版用于跳转定位）。 */
data class MainPageRequest(val section: String, val token: Long = 0L)
