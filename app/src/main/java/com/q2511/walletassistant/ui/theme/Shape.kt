package com.q2511.walletassistant.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * 圆角 Token，统一管理所有组件的圆角半径。
 */
object AppRadius {
    /** 小标签、小控件 */
    val XS = 8.dp
    /** 普通按钮、筛选项 */
    val SM = 12.dp
    /** 输入框、列表图标 */
    val MD = 16.dp
    /** 内容卡片 */
    val LG = 22.dp
    /** 底部导航容器 */
    val XL = 26.dp
}

/**
 * Material 3 Shapes，映射我们的圆角 Token。
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppRadius.XS),
    small = RoundedCornerShape(AppRadius.SM),
    medium = RoundedCornerShape(AppRadius.MD),
    large = RoundedCornerShape(AppRadius.LG),
    extraLarge = RoundedCornerShape(AppRadius.XL)
)
