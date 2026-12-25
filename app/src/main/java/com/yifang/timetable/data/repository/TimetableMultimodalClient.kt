package com.yifang.timetable.data.repository

import android.net.Uri
import com.yifang.timetable.data.model.ImportPreview

/**
 * 多模态课表解析契约。
 *
 * 真实客户端实现本接口并在 RepositoryModule 中替换 @Binds 绑定即可，调用方无需修改。
 * 任何 API Key 都必须来自 BuildConfig、本地安全配置或自有后端，禁止硬编码在源码里。
 */
interface TimetableMultimodalClient {
    suspend fun parseImage(uri: Uri): ImportPreview

    suspend fun parseFile(uri: Uri, mimeType: String?): ImportPreview
}